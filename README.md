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
- `POST http://localhost:8080/api/v1/questions/{alias}/access` (tự cấp/lấy lại qCode luyện tập ổn định)
- `POST http://localhost:8080/api/v1/exams/{templateId}/sessions` (tự cấp qCode riêng cho từng câu thi)

Tài khoản mới có trạng thái `PENDING` và chưa thể đăng nhập. Admin mở mục **Quản trị →
Phê duyệt tài khoản** để duyệt hoặc vô hiệu hóa người dùng. API quản trị tương ứng là
`GET /api/v1/admin/users`, `POST /api/v1/admin/users/{id}/approve` và
`POST /api/v1/admin/users/{id}/disable`. Mọi thay đổi trạng thái đều được ghi vào bảng
audit `account_review_event`; tài khoản vừa bị vô hiệu hóa mất quyền ngay cả khi còn phiên cũ.

Toàn bộ 239 câu được publish trong catalog nội bộ, nhưng danh sách và nội dung câu hỏi đều
yêu cầu session của tài khoản `ACTIVE`; truy cập ẩn danh nhận `401`. Response API không được
cache. File ngân hàng nguồn vẫn nằm ngoài Git và Docker image.

Luồng web dùng session cookie. Lấy CSRF token từ `/api/v1/auth/csrf`, sau đó gửi giá trị qua header `X-XSRF-TOKEN` cho các request thay đổi dữ liệu. qCode luyện tập được lưu ổn định theo tài khoản + version bài; đăng xuất hoặc mở lại vẫn giữ nguyên. Mỗi lượt thi có scope riêng nên cùng một câu trong lượt thi khác sẽ nhận qCode khác. Mỗi lần client kết nối bằng qCode hợp lệ, hệ thống tạo một execution attempt mới để chấm và lưu lịch sử.

Khi triển khai ra Internet, chạy profile Caddy để có HTTPS và đặt
`SESSION_COOKIE_SECURE=true`. Cổng ứng dụng `8080` mặc định chỉ bind vào `127.0.0.1`; người
dùng bên ngoài phải đi qua Caddy trên cổng `443`. Không đặt `HTTP_HOST_BIND=0.0.0.0` khi
không có reverse proxy/TLS. Session cookie dùng `HttpOnly`, `SameSite=Strict`, tồn tại qua
lần đóng trình duyệt và mặc định hết hạn sau 30 ngày không hoạt động. Có thể đổi bằng
`SESSION_TIMEOUT` và `SESSION_COOKIE_MAX_AGE`.

Session được lưu bằng Spring Session JDBC trong PostgreSQL (`spring_session` và
`spring_session_attributes`), nên restart hoặc deploy lại ứng dụng vẫn giữ đăng nhập.
Flyway tự tạo bảng bằng migration V9; không cần chạy SQL thủ công. Phiên hết hạn được
dọn tự động. Khi nâng cấp từ phiên lưu trong RAM, người dùng cần đăng nhập lại một lần
để tạo phiên mới trong database. Giữ `SESSION_TIMEOUT=30d` và
`SESSION_COOKIE_MAX_AGE=30d` trong `.env` production (giá trị cũ trong `.env` sẽ ghi đè mặc định).
Kiểm thử giao diện xử lý phiên bằng `node --test src/test/js/session.test.cjs`;
CI chạy lệnh này cùng `./mvnw verify` (gồm test lưu/khôi phục session trên PostgreSQL).

Các bài `WS_DATA`, `WS_CHARACTER`, `WS_OBJECT` hiển thị trực tiếp WSDL PTIT tại Exam Server `36.50.135.242:2221` (có thể đổi bằng `PTIT_WSDL_HOST`). Lưu ý PTIT chỉ chấp nhận mã sinh viên/qCode do chính PTIT cấp; qCode do NPOJ local cấp chỉ được máy chấm local xác thực. Các bài `SOAP_*` vẫn trỏ về SOAP server local.

Khi khởi động, importer đọc JSON tại `QUESTION_BANK_PATH`, upsert metadata và chỉ tạo version mới nếu checksum nguồn thay đổi. Coverage manifest riêng tư tại `QUESTION_COVERAGE_PATH` chỉ chứa alias, checksum, implementation key và tham số generator; cả hai tệp đều nằm trong volume `question/` bị Git ignore. Đặt `QUESTION_BANK_REQUIRED=true` và `QUESTION_COVERAGE_REQUIRED=true` ở production để fail-fast nếu volume chưa được mount hoặc coverage chưa sẵn sàng.

Để tạo mới hoặc cập nhật coverage manifest từ ngân hàng đã mount, chạy một lần với
`QUESTION_COVERAGE_BOOTSTRAP_ON_STARTUP=true`, sau đó tắt lại cờ này. Writer dùng atomic
replace, giữ metadata của entry có checksum không đổi và không ghi statement/expected answer.

Các adapter mạng Phase 3 mặc định tắt và không publish cổng. Chỉ bật cho môi trường thực hành đã kiểm soát bằng lệnh:

```powershell
docker compose -f compose.yml -f compose.network.yml up --build
```

- TCP Byte Raw tại cổng `2206`, đại diện kiểm thử: Q1511.
- TCP Data tại cổng `2207`, đại diện kiểm thử: Q1521.
- TCP Character tại cổng `2208`, đại diện kiểm thử: Q1532.
- UDP Data tại cổng `2207`, đại diện kiểm thử: Q1612.
- UDP String tại cổng `2208`, đại diện kiểm thử: Q1621.
- TCP/UDP Object tại cổng `2209`, contract `TCP.Product` và `UDP.Employee` có allow-list.
- TCP GZIP tại cổng `2210`, dùng một GZIP member cho mỗi chiều trong cả phiên.
- TCP framed NIO tại cổng `2211`, frame int32 big-endian + UTF-8 có giới hạn kích thước.
- RMI Registry `1099`, remote object `1098`; bindings `RMIByteService`,
  `RMIDataService`, `RMICharacterService`, `RMIObjectService` và hai binding MIXED.
- SOAP tại `http://localhost:2221`: `DataService`, `CharacterService`, `ObjectService`
  và `MixedProductService` (thêm `?wsdl` để lấy contract).
- REST judge tại cổng `2230`: Data, Character, Object, Method, Header và Path.
- gRPC plaintext tại cổng `2240`: `JudgeService` generic và `TypedJudgeService`.
- MIXED secondary UDP `2250`, TCP `2251`; primary qua RMI hoặc SOAP/WSDL endpoint.

Mọi listener áp dụng timeout, payload cap và giới hạn số phiên đồng thời. TCP dùng virtual threads sau semaphore; UDP dùng request ID hai pha và trả lại cùng challenge khi phase-one datagram bị gửi lặp trước deadline. Không listener nào log runtime qCode hoặc expected answer.

Sáu nhóm endpoint REST judge là machine-to-machine, stateless và không dùng session/CSRF.
Security chain chỉ allow-list đúng các route Data/Character/Object/Method/Header/Path;
route `/api/rest/**` khác vẫn cần đăng nhập. Mỗi thao tác chấm được ràng buộc với tuple
dùng một lần `studentCode + SHA-256(qCode) + requestId + protocol`; qCode rõ không được lưu.

Sau `./mvnw.cmd package`, contract dành cho client nằm tại
`target/network-programming-online-judge-0.1.0-SNAPSHOT-contracts.jar`. Artifact này được
sinh từ cùng source of truth với server và chỉ chứa các package công khai
`TCP`, `UDP`, `RMI`, `SOAP`, `GRPC`, `MIXED`.

Phase 6 được chốt theo ba mốc lớn: 6A xây engine/manifest/public contracts; 6B triển
khai bộ alias `Q*`; 6C hoàn thiện tương thích `JNP-*`. Ngân hàng đề và coverage
manifest thực tế vẫn chỉ tồn tại trong volume riêng tư, không nằm trong artifact Git.
Phase 6 đã hoàn thành; registry hiện phủ đủ 115 alias `Q*` và 124 alias `JNP-*` trên
toàn bộ protocol family. Các object legacy dùng public artifact tương đương, không sao
chép model riêng từ ngân hàng. Xem quality gate tại
[`docs/PHASE_6B.md`](docs/PHASE_6B.md) và [`docs/PHASE_6C.md`](docs/PHASE_6C.md).

Phase 7 bổ sung website tại `/`: auth, catalog, chi tiết đề, qCode/live verdict, lịch sử,
admin version/publish và thi thử có deadline/scoring. Website là static SPA do Spring Boot
phục vụ nên không cần Node.js khi build/deploy. Xem [`docs/PHASE_7.md`](docs/PHASE_7.md).

Phase 8 bổ sung rate limit dùng chung, request correlation, Prometheus metrics, production
Compose/Caddy, backup/restore drill, deploy/rollback và CloudFormation AWS cho 5–10 người dùng.
Xem [`docs/PHASE_8.md`](docs/PHASE_8.md).

Chạy đầy đủ kiểm thử:

```powershell
./mvnw.cmd verify
```

## Tài liệu

- [Kế hoạch tổng thể](PLAN.md)
- [Lộ trình phase](docs/PHASES.md)
- [Runbook production Phase 8](docs/PHASE_8.md)

