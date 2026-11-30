# Network Programming Online Judge

Hệ thống luyện tập và chấm bài Lập trình mạng. Chương trình của sinh viên chạy ở máy cá nhân và đóng vai trò client; server của hệ thống sinh dữ liệu, kiểm tra đúng giao thức và chấm kết quả gửi về.

## Nguyên tắc repository

- Thư mục `question/` là ngân hàng đề riêng tư và bị loại khỏi Git.
- Java 21 là target runtime; Maven Wrapper là cách build chuẩn.
- Docker Compose dùng cho môi trường tích hợp và production.
- Mỗi phase chỉ hoàn thành khi vượt quality gate và có lịch sử commit rõ ràng.

## Phát triển

Yêu cầu: JDK 21+ và Docker.

```powershell
./mvnw.cmd spring-boot:run
```

Hoặc chạy cả ứng dụng và PostgreSQL:

```powershell
docker compose up --build
```

Sao chép `.env.example` thành `.env` và thay password trước khi dùng ngoài máy cá nhân. Ngân hàng đề được mount/cấu hình bằng `QUESTION_BANK_PATH`; không copy vào image và không commit lên Git.

Maven dùng để build/test/chạy ứng dụng Java trong lúc phát triển. Docker Compose dựng môi trường tích hợp gồm ứng dụng, PostgreSQL và (tùy chọn) Caddy. Hai công cụ bổ trợ nhau, không thay thế nhau.

Các endpoint nền tảng sau khi chạy:

- `GET http://localhost:8080/api/v1/system/info`
- `GET http://localhost:8080/actuator/health`
- `POST http://localhost:8080/api/v1/auth/register`
- `POST http://localhost:8080/api/v1/auth/login`
- `GET http://localhost:8080/api/v1/auth/csrf`
- `GET http://localhost:8080/api/v1/questions`
- `GET http://localhost:8080/api/v1/questions/{alias}`
- `POST http://localhost:8080/api/v1/attempts` (cần session và CSRF token)

Luồng web dùng session cookie. Lấy CSRF token từ `/api/v1/auth/csrf`, sau đó gửi giá trị qua header `X-XSRF-TOKEN` cho các request thay đổi dữ liệu. Runtime qCode chỉ xuất hiện trong response tạo attempt; server chỉ lưu SHA-256 và mỗi qCode chỉ claim được một lần.

Khi khởi động, importer đọc JSON tại `QUESTION_BANK_PATH`, upsert metadata và chỉ tạo version mới nếu checksum nguồn thay đổi. Đặt `QUESTION_BANK_REQUIRED=true` ở production để fail-fast nếu volume ngân hàng chưa được mount.

Chạy đầy đủ kiểm thử:

```powershell
./mvnw.cmd verify
```

## Tài liệu

- [Kế hoạch tổng thể](PLAN.md)
- [Lộ trình phase](docs/PHASES.md)

