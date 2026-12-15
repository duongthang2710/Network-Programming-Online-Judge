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

### Kiểm soát đăng nhập dành cho admin

Admin mở **Quản trị → Kiểm soát đăng nhập** (`#/login-sessions`), hoặc bấm
**Xem phiên đăng nhập** ở từng tài khoản. Có tìm kiếm, phân trang, làm mới và bộ lọc
tài khoản có nhiều phiên còn hạn. Trang chi tiết hiển thị trình duyệt/HĐH, User-Agent,
IP đầu và gần nhất đã ghi nhận, thời điểm bắt đầu, lần hoạt động gần nhất, hạn phiên và lịch sử kết thúc.

“Phiên còn hạn” lấy trực tiếp từ Spring Session PostgreSQL, không đồng nghĩa đang online.
“Trình duyệt vừa hoạt động” dùng cửa sổ `LOGIN_RECENT_WINDOW` (mặc định 15 phút).
Cookie `NPOJ_DEVICE` ngẫu nhiên, HttpOnly, SameSite=Strict phân biệt hồ sơ trình duyệt;
không fingerprint thiết bị và không phải cookie xác thực. Hai tab cùng phiên không tính là hai máy;
đăng nhập lại cùng trình duyệt xoay session ID và kết thúc bản ghi cũ. IP, User-Agent và cookie
đều không chứng minh chắc chắn số máy: VPN, NAT, nhiều trình duyệt trên một máy, chế độ ẩn danh,
xóa/sao chép cookie hoặc giả User-Agent có thể thay đổi dấu hiệu. Không tự khóa tài khoản hay ép một máy.

Admin có thể thu hồi từng phiên hoặc tất cả phiên còn hạn của một tài khoản; yêu cầu xác nhận
trước thao tác và cảnh báo nếu bao gồm chính phiên admin hiện tại. API DELETE yêu cầu role ADMIN
và CSRF. Thu hồi xóa phiên khỏi Spring Session; bản ghi kết thúc còn được kiểm tra trên mỗi request
để ngăn request đang xử lý khôi phục phiên đã thu hồi. Không trả cookie xác thực hoặc session ID
thật ra API: nút thu hồi dùng UUID quản trị riêng. Admin thực hiện thao tác được lưu trong lịch sử.

Migration V12 bổ sung thông tin quản lý và nhận diện các phiên PostgreSQL hiện có mà không bắt
người dùng đăng nhập lại. Phiên cũ chưa biết trình duyệt/IP sẽ được đánh dấu rõ và bổ sung khi
hoạt động trở lại. Dữ liệu lịch sử kết thúc được giữ mặc định 90 ngày, dọn mỗi giờ; tombstone
thu hồi không bị xóa nếu phiên tương ứng vẫn còn hạn. Metadata IP/UA cập nhật tối đa mỗi phút
hoặc ngay khi thay đổi; thời điểm hoạt động hiển thị lấy từ Spring Session. Lỗi theo dõi tạm thời
trả 503, không hủy phiên. Thời hạn session/cookie vẫn dùng cấu hình 30 ngày hiện tại.

```env
LOGIN_MONITOR_ENABLED=true
LOGIN_RECENT_WINDOW=15m
LOGIN_HISTORY_RETENTION=90d
LOGIN_TRUSTED_PROXY_CIDRS=127.0.0.0/8,::1/128,172.16.0.0/12
```

Caddy ghi đè `X-Real-IP` bằng địa chỉ kết nối và loại `Forwarded` do client gửi.
App chỉ tin `X-Real-IP` từ các proxy thuộc CIDR cấu hình, lấy địa chỉ socket gốc thay vì
request đã được bọc bởi forwarded-header filter. Không mở trực tiếp app:8080 ra Internet.
Nếu dùng proxy khác hoặc CDN, cấu hình chuỗi proxy đáng tin tương ứng; không tin header IP tùy ý từ client.
Không bật tính năng theo dõi ở test dùng database chưa có migration V12.

Các API admin:

```text
GET    /api/v1/admin/login-sessions?keyword=&onlyMultiple=false&page=0&size=25
GET    /api/v1/admin/login-sessions/users/{userId}?page=0&size=25
DELETE /api/v1/admin/login-sessions/{publicSessionId}
DELETE /api/v1/admin/login-sessions/users/{userId}
```

### Bảng xếp hạng dành cho admin

Admin mở **Bảng xếp hạng** trên thanh điều hướng (hoặc từ trang Quản trị).
Sinh viên và khách không được xem cả giao diện lẫn API; toàn bộ endpoint nằm dưới
`/api/v1/admin/leaderboards/**`, trả `401` cho khách và `403` cho tài khoản không phải admin.

- **Luyện tập** (`#/leaderboards/practice`): xếp theo số bài AC khác nhau giảm dần,
  rồi số lượt chấm tăng dần. Mỗi bài chỉ tính một lần qua mọi version; các chỉ số giống nhau
  được đồng hạng. Chỉ xếp tài khoản sinh viên đã duyệt/đã vô hiệu hóa, không xếp admin hoặc
  tài khoản đang chờ duyệt. Không tính attempt đang chạy, lỗi `SERVER_ERROR` hay attempt contest.
  Lịch sử trước khi có qCode ổn định được tính nếu không gắn với một lượt thi.
- Bấm tên/mã sinh viên để xem số bài AC, số bài đã thử, tổng lượt chấm, tỷ lệ lượt AC,
  phân bố bài AC theo giao thức/độ khó và danh sách bài đã AC (kèm lần AC đầu/cuối).
- **Contest** (`#/leaderboards/contests`): chọn contest đang hoạt động hoặc đã lưu trữ.
  Mỗi sinh viên có một dòng, lấy lượt thi có điểm cao nhất; bằng điểm chọn lượt có thời gian
  phạt thấp hơn, rồi lượt bắt đầu sớm hơn. Điểm lấy từ snapshot từng câu của lượt thi.
  Thời gian phạt bằng tổng số giây từ lúc bắt đầu đến lần AC đầu tiên của từng câu đã AC,
  cộng 20 phút cho mỗi lần sai trước AC; câu chưa AC không cộng phạt. Không tính lỗi server,
  lượt nộp trước lúc bắt đầu hoặc sau lúc kết thúc/hết giờ. Hiển thị kết quả từng vị trí câu hỏi
  và alias riêng của người thi, kể cả contest random. Người có cùng điểm và phạt được đồng hạng.

Hai BXH có tìm kiếm tên/mã sinh viên, phân trang và nút làm mới; tìm kiếm không làm đổi
thứ hạng toàn cục. Dữ liệu được tổng hợp từ lịch sử hiện có, không cần chạy chấm lại.
Migration V11 thêm chỉ mục hỗ trợ các truy vấn. Các API GET:

```text
/api/v1/admin/leaderboards/practice?page=0&size=25&keyword=
/api/v1/admin/leaderboards/practice/users/{userId}?page=0&size=25
/api/v1/admin/leaderboards/contests
/api/v1/admin/leaderboards/contests/{contestId}?page=0&size=25&keyword=
```

`size` từ 1 đến 100; API không trả qCode, đáp án chuẩn hoặc nội dung bài nộp của sinh viên.
Kiểm thử giao diện: `node --test src/test/js/session.test.cjs src/test/js/leaderboard.test.cjs`.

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

Các bài `WS_DATA`, `WS_CHARACTER`, `WS_OBJECT` chấm hoàn toàn trên server NPOJ tại
`http://<PUBLIC_HOST>:2221/WS/{DataService|CharacterService|ObjectService}?wsdl`.
Endpoint tương thích namespace `http://soap.server.network.judge.dblab.ptit/`,
tên port `SoapDataServicePort`/`SoapCharacterServicePort`/`SoapObjectServicePort`,
trường `return` và phương thức submit kiểu `void` của thư viện PTIT.
Không có lời gọi từ máy chấm tới PTIT khi sinh dữ liệu hoặc nộp bài.
`PTIT_WSDL_HOST` chỉ còn để tham khảo nguồn tải thư viện; không quyết định máy chấm.
Các endpoint `SOAP_*` tại `/DataService`, `/CharacterService`, `/ObjectService` vẫn được giữ.

Nếu đã có thư viện PTIT, khởi tạo service bằng WSDL local (hoặc WSDL đã tải về),
rồi override địa chỉ trên **port thực sự dùng để gọi**:

```java
((jakarta.xml.ws.BindingProvider) port).getRequestContext().put(
    jakarta.xml.ws.BindingProvider.ENDPOINT_ADDRESS_PROPERTY,
    "http://YOUR_JUDGE_HOST:2221/WS/DataService"
);
```

Nếu thư viện cũ dùng `javax.xml.ws`, đổi import BindingProvider tương ứng.
Các bài WS Object dùng đúng dữ liệu ProductY, Employee, EmployeeY, Student, StudentY,
Order, OrderY, Project, Customer và CustomerY. Các bài dựa trên ngày hiện tại dùng ngày UTC;
workingDays tính cả ngày đầu và cuối, loại thứ Bảy/Chủ Nhật; 6 tháng dùng tháng lịch.

### Chấm qua WebSocket

Migration V10 thêm ba bài gốc NPOJ `Q2901` (tổng số), `Q2902` (đảo chuỗi), `Q2903`
(thành tiền) trong nhóm `WEBSOCKET`. Dữ liệu ngẫu nhiên và kết quả được chấm/lưu qua
cùng NetworkJudge như các giao thức khác. Không cần cookie đăng nhập cho client bài làm;
studentCode/qCode vẫn được kiểm tra trong message đầu tiên. Chỉ website xem đề cần đăng nhập.

Endpoint dev: `ws://localhost:8080/api/judge/websocket`; production qua Caddy:
`wss://<PUBLIC_HOST>/api/judge/websocket` (không cần mở thêm cổng AWS).
Đặt `WEBSOCKET_PUBLIC_URL=wss://your-domain/api/judge/websocket` trong `.env` nếu cần
ghi đè endpoint quảng bá; `WEBSOCKET_ENABLED=false` tắt listener.

```json
{"type":"start","studentCode":"B23DCCN001","qCode":"YOUR_QCODE"}
```

Server trả `{"type":"challenge","data":...,"timeLimitMs":...}`. Giải bài rồi nộp trên
**cùng kết nối** bằng `{"type":"submit","answer":...}`. Server trả
`{"type":"verdict","verdict":"ACCEPTED","status":"AC"}` hoặc verdict lỗi và đóng kết nối.
Giới hạn thời gian dùng `NETWORK_OPERATION_TIMEOUT` (mặc định 5 giây, gồm handshake/start/submit),
kích thước message dùng `NETWORK_MAX_INBOUND_BYTES`, số kết nối dùng `NETWORK_MAX_CONNECTIONS`.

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

