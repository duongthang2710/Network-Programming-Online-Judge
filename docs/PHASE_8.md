# Phase 8 — Hardening và AWS production

Phase 8 chốt hệ thống cho quy mô hiện tại **5–10 người dùng đồng thời**. Mốc 50–100 người
dùng được giữ làm stress test tùy chọn, không còn là điều kiện phát hành.

## Những gì đã harden

- Mọi API có `X-Request-ID`; lỗi JSON và log cùng mang mã này để truy vết mà không ghi qCode,
  expected answer hay nội dung đề nhạy cảm.
- Rate limit theo nhóm auth/API/judge dùng bảng PostgreSQL và atomic upsert, nên không reset
  khi deploy và dùng chung được giữa nhiều app instance. Health probe không bị giới hạn.
- Metrics JVM/HTTP/Hikari và `npoj.judge.*` xuất qua Prometheus. `/actuator/prometheus` và
  `/actuator/metrics/**` chỉ role `ADMIN`; health probe vẫn public.
- Production Compose chạy app read-only, drop Linux capabilities, bật secure cookie, giới hạn
  CPU/RAM/log và không publish PostgreSQL. Caddy tự cấp TLS, giới hạn request body, thêm security
  headers và quay vòng access log.
- Backup có checksum, retention và tùy chọn upload S3. Restore thật bắt buộc xác nhận, tạo safety
  backup rồi mới dừng app. Restore drill dùng database tạm và không sửa database production.
- Deploy ghi lại image trước đó, health-check sau deploy và tự gọi rollback nếu readiness lỗi.

## SLO và release gate

Với 10 virtual users trong ít nhất 10 phút:

- readiness luôn `UP`, không có pool exhaustion;
- HTTP 5xx dưới 1%, check thành công trên 99%;
- p95 dưới 750 ms, p99 dưới 1,5 giây;
- không có 429 ở nhịp mặc định 5 giây;
- memory ổn định, không tăng liên tục sau khi tải dừng;
- backup tạo được và `restore-drill.sh` khôi phục đủ schema.

Kịch bản nằm tại `deploy/load/k6.js`. Soak gate đề nghị 10 VU trong 2 giờ. Stress 50–100 VU
chỉ dùng để tìm trần; phải tăng rate limit riêng cho bài test thay vì hạ bảo vệ production.

## Chuẩn bị AWS

CloudFormation tạo VPC/subnet public, EC2 Amazon Linux 2023, EIP, encrypted gp3, S3 backup,
SSM, CloudWatch permission và AWS Budget. Security group **không mở 22 hoặc 5432**; quản trị
máy qua SSM Session Manager. EIP phải được gán vào DNS và đặt trong `PUBLIC_HOST` để RMI stub
trả đúng địa chỉ public.

```bash
aws cloudformation deploy \
  --stack-name npoj-production \
  --template-file deploy/aws/cloudformation.yml \
  --capabilities CAPABILITY_IAM \
  --parameter-overrides AlertEmail=owner@example.com MonthlyBudgetUsd=25

aws cloudformation describe-stacks --stack-name npoj-production \
  --query 'Stacks[0].Outputs'
aws ssm start-session --target INSTANCE_ID
```

Tạo bản ghi DNS A trỏ domain vào output `PublicIp`. Không chạy Caddy trước khi DNS đã phân giải
đúng, nếu không ACME sẽ chưa cấp chứng chỉ.

## Cài ứng dụng trên EC2

Trong SSM session:

```bash
sudo -iu ec2-user
cd /opt/npoj
git clone https://github.com/duongthang2710/Network-Programming-Online-Judge.git .
cp .env.example .env
chmod 600 .env
```

Sửa `.env` tối thiểu:

```dotenv
POSTGRES_PASSWORD=<random-32-plus-characters>
PUBLIC_HOST=judge.example.edu.vn
SESSION_COOKIE_SECURE=true
NETWORK_ENABLED=true
NETWORK_MAX_CONNECTIONS=40
DB_POOL_SIZE=8
QUESTION_BANK_REQUIRED=true
QUESTION_COVERAGE_REQUIRED=true
BACKUP_S3_URI=s3://<BackupBucketName>/backups
```

Copy riêng `N.md` và `coverage.json` vào `/opt/npoj/question/`; không đưa hai file vào Git hoặc
Docker image. Sau đó:

```bash
sudo cp deploy/systemd/npoj*.service deploy/systemd/npoj-backup.timer /etc/systemd/system/
sudo systemctl daemon-reload
./deploy/scripts/deploy.sh
sudo systemctl enable --now npoj.service npoj-backup.timer
```

Copy `deploy/aws/cloudwatch-agent.json` tới cấu hình CloudWatch Agent nếu cần dashboard host.
Các alarm tối thiểu nên đặt: status check failed, CPU trên 80% trong 15 phút, memory/disk trên
80%, và absence của readiness. Budget email phải được người nhận xác nhận.

## Backup, restore và rollback

RPO mục tiêu là 24 giờ; timer chạy mỗi ngày và giữ local 14 ngày, S3 45 ngày. RTO mục tiêu là
30 phút. Mỗi tháng chạy drill:

```bash
./deploy/scripts/backup.sh
./deploy/scripts/restore-drill.sh backups/npoj-YYYYMMDDTHHMMSSZ.dump
```

Restore production là thao tác phá hủy dữ liệu hiện tại và chỉ chạy khi đã chọn đúng dump:

```bash
CONFIRM_RESTORE=RESTORE_NPOJ ./deploy/scripts/restore.sh /absolute/path/backup.dump
```

Rollback image gần nhất:

```bash
./deploy/scripts/rollback.sh
```

## Incident behavior

| Sự cố | Phát hiện | Hành động đầu tiên |
| --- | --- | --- |
| Web/app down | readiness, EC2 status | xem `docker compose ps/logs`; rollback image nếu lỗi sau deploy |
| PostgreSQL down | readiness, Hikari errors | giữ app fail-closed; kiểm tra disk/container; restore chỉ từ dump đã drill |
| Disk trên 80% | CloudWatch disk metric | dọn image/log cũ có kiểm soát; không xóa volume DB; tăng gp3 nếu cần |
| Nhiều 429 | metric `npoj_http_rate_limited` | xác định IP/route; chỉ tăng limit khi traffic hợp lệ |
| Rate-limit store lỗi | 503 `RATE_LIMIT_UNAVAILABLE` | sửa PostgreSQL; không bypass limiter trong lúc bị tấn công |
| Lộ secret/qCode | audit/log review | vô hiệu hóa tài khoản, đổi password/secret, xóa session và điều tra request ID |
| Chi phí tăng | Budget 50/80/100% | kiểm tra EC2/EBS/S3/data transfer; dừng tài nguyên ngoài stack cần thiết |

Không log request body cho endpoint auth/judge. Khi gửi log để debug, chỉ dùng request ID,
timestamp, route, status và protocol; không gửi ngân hàng đề hay qCode rõ.
