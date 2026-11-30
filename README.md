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

Các endpoint nền tảng sau khi chạy:

- `GET http://localhost:8080/api/v1/system/info`
- `GET http://localhost:8080/actuator/health`

Chạy đầy đủ kiểm thử:

```powershell
./mvnw.cmd verify
```

## Tài liệu

- [Kế hoạch tổng thể](PLAN.md)
- [Lộ trình phase](docs/PHASES.md)

