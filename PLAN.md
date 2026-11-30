# Kế hoạch xây dựng hệ thống chấm bài Lập trình mạng

> Trạng thái tài liệu: kế hoạch kỹ thuật, chưa triển khai mã nguồn.  
> Ngày khảo sát: 30/11/2026 (Asia/Bangkok).  
> Nguồn yêu cầu chính: toàn bộ thư mục `question` trong project hiện tại.

## 0. Kết luận điều hành

Project hiện có đúng hai tệp trong `question`: `N.md` và `index.html`. `N.md` là JSON dài 525.998 byte, chứa **239 đề**, không phải Markdown thông thường. `index.html` là trang tĩnh để tìm kiếm/lọc và xem nội dung từ `N.md`; nó không phải mã nguồn máy chấm.

Ngân hàng đề rộng hơn một Online Judge TCP/UDP cơ bản. Có 29 `protocolType`, thuộc 8 nhóm lớn: TCP, UDP, RMI, SOAP/WS, REST, gRPC và bài MIXED. Nhiều đề phụ thuộc chính xác vào wire format Java (`DataInputStream`, `ObjectInputStream`, RMI interface, `serialVersionUID`), vì vậy lựa chọn phù hợp nhất là:

- **Java 21 LTS + Spring Boot 4.2, Maven**, triển khai dưới dạng **modular monolith một JVM**.
- Các cổng TCP/UDP/RMI/SOAP/REST/gRPC là adapter; mọi adapter dùng chung lõi phiên làm bài, sinh dữ liệu, chấm đáp án và lưu kết quả.
- **PostgreSQL trên cùng EC2** cho lần triển khai đầu; chưa dùng Redis, queue, RDS, Kubernetes hay load balancer.
- Website render phía server bằng Thymeleaf và JavaScript nhỏ để polling trạng thái; không cần một frontend SPA riêng ở giai đoạn đầu.
- Mỗi lần bấm “Bắt đầu”, hệ thống cấp một `qCode` runtime ngẫu nhiên, ngắn hạn và dùng một lần. Client gửi `studentCode;qCode`; server ánh xạ chính xác về người dùng, đề và lần làm.

Kế hoạch **không bị giới hạn bởi mốc 1–2 ngày**. Trình tự triển khai vẫn bắt đầu bằng một vertical slice end-to-end để kiểm chứng kiến trúc, nhưng đó chỉ là quality gate đầu tiên chứ không phải giới hạn phạm vi. Mục tiêu hoàn thành là hỗ trợ có kiểm thử cho toàn bộ 239 đề, 29 `protocolType`, thi thử và vận hành AWS ổn định.

Các giai đoạn được tách theo mức độ rủi ro và phụ thuộc:

1. **Nền tảng và vertical slice:** catalog 239 đề, tài khoản, phiên làm bài, website kết quả, Q1511 qua TCP Byte Raw, deploy môi trường thử nghiệm.
2. **Coverage giao thức:** hoàn thiện TCP/UDP, RMI, SOAP/WS, REST, gRPC và MIXED cùng các contract tải về.
3. **Coverage ngân hàng đề:** generator/oracle/comparator cho đủ 239 đề, xử lý toàn bộ ambiguity và đạt tiêu chí kiểm thử từng đề.
4. **Sản phẩm hoàn chỉnh:** admin authoring, thi thử, hardening, load test 50–100 người và quy trình vận hành/backup.

Ước lượng chỉ dùng để sắp nguồn lực, không phải deadline: khoảng **25–40 ngày kỹ thuật cho một người** nếu tính cả contract, test, review và triển khai; có thể rút ngắn khi các logic lặp lại được tái sử dụng và các điểm mơ hồ được quyết định sớm.

Không thay đổi `question/N.md` hoặc `question/index.html`. Dữ liệu chuẩn hóa sẽ được sinh sang khu vực khác và có checksum truy vết về nguồn.

---

## A. Phân tích tài liệu

### A1. Danh sách tài liệu đã đọc

| Tệp | Kích thước | Nội dung và vai trò |
|---|---:|---|
| `question/N.md` | 525.998 byte | JSON gồm 239 object đề; đã đọc toàn bộ 239 `description` cùng metadata |
| `question/index.html` | 8.668 byte | Trang tra cứu tĩnh; tải `N.md`, lọc theo family/protocol/level, tìm kiếm và mở modal |

Không tìm thấy tệp nào khác trong project; không có README, mã nguồn server, test, WSDL, `.proto`, SQL schema, Dockerfile, RMI interface JAR hoặc class mẫu có thể biên dịch.

### A2. Thống kê ngân hàng đề

- Tổng số đề: **239**.
- `id`, `code`, `alias`: đều **239 giá trị duy nhất**, không có trùng lặp.
- Mức độ: **39 EASY**, **126 MEDIUM**, **74 HARD**.
- Trạng thái: **234 APPROVED**, **5 REVIEW**.
- Công khai: 53 public, 186 non-public; cả 239 đều `isShared=true`.
- `handlerStatus`: 236 `SYNCED`, 3 `NONE`.
- Năm đề `REVIEW`: JNP-1446, JNP-1447, JNP-1448, JNP-1449, JNP-1450.
- Ba đề chưa có handler: JNP-953, JNP-954, JNP-963; cả ba đều là MIXED.

Phân bố theo nhóm lớn:

| Nhóm | Số đề |
|---|---:|
| TCP | 60 |
| RMI | 54 |
| REST | 39 |
| WS (SOAP 1.1, nhãn cũ) | 30 |
| UDP | 29 |
| SOAP (nhãn mới) | 15 |
| gRPC | 9 |
| MIXED | 3 |
| **Tổng** | **239** |

### A3. Ma trận các dạng giao tiếp thực tế

| `protocolType` | Số đề | Cổng/wire format thực tế | Trình tự chính | Adapter dự kiến |
|---|---:|---|---|---|
| TCP_BYTE_RAW | 11 | TCP 2206, byte UTF-8 thô | handshake raw → payload raw → answer raw | `TcpRawAdapter` + parser giới hạn độ dài |
| TCP_DATA | 11 | TCP 2207, Java modified UTF/int/float/double | `writeUTF` → chuỗi giá trị typed → typed hoặc `writeUTF` answer | `TcpDataAdapter` |
| TCP_CHARACTER | 12 | TCP 2208, dòng text qua reader/writer | dòng handshake → một/nhiều dòng → dòng answer | `TcpLineAdapter` |
| TCP_OBJECT | 8 | TCP 2209, Java Object Serialization | object `String` handshake → object domain → object đã sửa | `TcpObjectAdapter` + allow-list filter |
| TCP_GZIP | 9 | TCP 2210, GZIP stream, text UTF-8 kết thúc `\n` | dòng handshake nén → dòng payload nén → dòng answer nén | `TcpGzipAdapter` |
| TCP_NIO | 9 | TCP 2211, frame `int32 big-endian + UTF-8` | 1 frame handshake → đúng 2/3 frame → 1 frame answer | `TcpFramedAdapter` |
| UDP_DATA | 13 | UDP 2207 | `;studentCode;qCode` → `requestId;data` → `requestId;answer` | `UdpTextAdapter` profile DATA |
| UDP_STRING | 9 | UDP 2208 | cùng cơ chế hai pha, payload chuỗi | `UdpTextAdapter` profile STRING |
| UDP_OBJECT | 7 | UDP 2209, 8 byte requestId + Java serialized object | handshake text → datagram object → datagram object đã sửa | `UdpObjectAdapter` |
| RMI_BYTE | 14 | Java RMI, `RMIByteService` | `requestData` → `byte[]` → `submitData` | `RmiByteService` |
| RMI_DATA | 14 | Java RMI, `RMIDataService` | `requestData` trả `Object` → `submitData` | `RmiDataService` |
| RMI_CHARACTER | 14 | Java RMI, `RMICharacterService` | request string → submit string | `RmiCharacterService` |
| RMI_OBJECT | 12 | Java RMI, `RMIObjectService` và object Serializable | request object → sửa → submit object | `RmiObjectService` + special contracts |
| WS_DATA | 11 | SOAP 1.1 HTTP 2221, `DataService?wsdl` | `getData/getDataDouble` → `submitData*` | `SoapDataEndpoint` compatibility v1 |
| WS_CHARACTER | 9 | SOAP 1.1 HTTP 2221, `CharacterService?wsdl` | `requestString/*Array/Character` → `submitCharacter*` | `SoapCharacterEndpoint` compatibility v1 |
| WS_OBJECT | 10 | SOAP 1.1 HTTP 2221, `ObjectService?wsdl` | request object/list → submit object/list | `SoapObjectEndpoint` compatibility v1 |
| SOAP_DATA | 5 | SOAP 1.1 HTTP 2221 | `getData` → `submitData*`, có AC/WA return ở vài đề | dùng chung lõi SOAP, contract v2 |
| SOAP_CHARACTER | 5 | SOAP 1.1 HTTP 2221 | request string/list → submit string/list | dùng chung lõi SOAP, contract v2 |
| SOAP_OBJECT | 5 | SOAP 1.1 HTTP 2221 | request object/list → submit object/list | dùng chung lõi SOAP, contract v2 |
| REST_DATA | 6 | HTTP/JSON 2230 | GET phase 1 → POST submit | `RestDataController` |
| REST_CHARACTER | 6 | HTTP/JSON 2230 | GET phase 1 → POST submit | `RestCharacterController` |
| REST_OBJECT | 6 | HTTP/JSON 2230 | GET phase 1 → POST submit | `RestObjectController` |
| REST_METHOD | 7 | HTTP/JSON 2230 | GET → PUT/PATCH đúng method, đôi khi `If-Match` | `RestMethodController` |
| REST_HEADER | 7 | HTTP/JSON 2230 | GET → replay/tạo header → POST | `RestHeaderController` |
| REST_PATH | 7 | HTTP/JSON 2230 | GET phase 1 → GET path/query hoặc POST submit | `RestPathController` |
| GRPC_DATA | 3 | gRPC plaintext 2240 | `Request/RequestTyped` → `Submit/SubmitTyped` | `GrpcJudgeService` |
| GRPC_CHARACTER | 3 | gRPC plaintext 2240 | generic hoặc typed text batch | `GrpcJudgeService` |
| GRPC_OBJECT | 3 | gRPC plaintext 2240 | JSON string hoặc typed message | `GrpcJudgeService` |
| MIXED | 3 | RMI+UDP, RMI+TCP, SOAP+UDP | phase 1 ở service A → phase 2 ở socket B → submit lại A | `WorkflowOrchestrator` + các adapter có sẵn |

Lưu ý quan trọng: `WS_*` và `SOAP_*` trong dữ liệu đều là SOAP 1.1 ở cổng 2221. Chúng nên dùng chung hạ tầng Apache CXF, nhưng cần versioned contract để không vô tình đổi tên operation/type của nhóm cũ.

### A4. Các nhóm xử lý đáp án có thể tái sử dụng

1. **Số học và thống kê:** sum/min/max/gcd, prime, factorization, average, variance, standard deviation, median, percentile, checksum.
2. **Mảng và chuỗi số:** sort, K-th, window, LIS, đoạn tăng, combination/permutation, knapsack, graph shortest path, bitmask DP, topological sort.
3. **Chuỗi và log:** normalize, sort words, frequency, n-gram, RLE, redaction email/phone/token, slug, query-string, JSON/log parsing.
4. **Encoding/crypto/checksum:** Caesar, Vigenère, XOR, Base64, hex/octal, URL encoding, CRC32, HMAC-SHA256, rolling hash, Merkle root.
5. **Đối tượng:** cập nhật field, chuẩn hóa tên/ngày/mã, tính giá/lương, lọc/sắp xếp list object.
6. **Ràng buộc giao thức:** đúng HTTP method, path/query/header, đúng thứ tự read/write, đúng frame, đúng object class/UID.
7. **Nghiệp vụ ngày giờ:** working days, overdue, inactive 6 months, deadline; phải dùng `referenceTime` được đóng băng trong attempt.
8. **Workflow nhiều giao thức:** dữ liệu/ID tạo ở phase đầu phải được nối đúng sang phase kế tiếp và không lẫn phiên.

Các hàm xử lý phải là pure function bất cứ khi nào có thể. Cùng một logic redaction, percentile hoặc final-price được dùng lại qua TCP, UDP, RMI, SOAP, REST và gRPC; transport adapter không được chứa thuật toán đáp án.

### A5. Trường hợp cần xử lý riêng

- Java Object Serialization: đúng FQCN, tên/kiểu field, `serialVersionUID`; các class `TCP.*`, `UDP.*`, `RMI.*` phải được cung cấp cho sinh viên.
- UDP Object: requestId là đúng 8 byte đầu; giới hạn payload để tránh fragmentation.
- RMI: registry name khác nhau (`RMIByteService`, `RMIDataService`, `RMICharacterService`, `RMIObjectService`, `product953`, `product954`) và cần fixed export port để mở firewall.
- SOAP: phải xuất bản WSDL chính xác; một số operation trả status trực tiếp, nhưng vẫn phải ghi attempt.
- REST METHOD/HEADER/PATH: chấm cả hành vi HTTP, không chỉ `answer`.
- TCP NIO: chủ động chia nhỏ write để bắt buộc client đọc đủ frame như đề.
- TCP GZIP: thống nhất một GZIP stream trên connection, dòng kết thúc `\n`, gọi `flush` đúng chỗ để tránh deadlock.
- MIXED: state machine nhiều adapter, cùng correlation key và timeout tổng.
- Các bài dùng “ngày hiện tại”: generator phải lưu `referenceTime` trong snapshot; không tính lại bằng thời gian lúc submit.

### A6. Điểm thiếu, mâu thuẫn hoặc chưa rõ

Các mục sau phải được giải quyết trước khi đánh dấu đề tương ứng là “SUPPORTED”:

1. **Thiếu artifact giao thức:** không có WSDL, `.proto`, RMI interface/class JAR. Đây không còn là blocker: hệ thống sẽ kế thừa contract của đề cùng `protocolType` gần nhất, ưu tiên đề đứng trước có chữ ký đầy đủ, rồi sinh artifact versioned và reference client để kiểm chứng.
2. **RMI thiếu cổng registry/exported object** và hostname quảng bá. Đây là quyết định hệ thống: dùng registry 1099, object port cố định 1098 và public hostname từ cấu hình; website hiển thị rõ cho client.
3. **MIXED thiếu handler và endpoint nhất quán:** JNP-953/954/963 có `handlerStatus=NONE`; hệ thống sẽ ghép lại từ adapter RMI/SOAP/TCP/UDP đã kiểm thử. IP nội bộ/cổng cũ trong ví dụ được thay bằng endpoint runtime của hệ thống và ghi rõ trên trang đề.
4. **TCP raw không có delimiter/framing rõ:** nhiều đề chỉ nói OutputStream/InputStream. Phải dùng parser nhận diện handshake ngắn + max length + short idle window, rồi kiểm chứng bằng reference client.
5. **Timeout 5 giây** không nói là toàn phiên hay từng operation. Chọn deadline toàn attempt network phase là 5 giây cho TCP legacy, đồng thời log timeout stage.
6. **JNP-961:** bài yêu cầu ghép số lớn nhất nhưng câu c ghi “gửi kết quả tổng”. Chọn theo ví dụ: largest concatenation.
7. **JNP-1317:** “K là phần tử cuối” nhưng “vị trí của K” chưa rõ là vị trí phần tử K hay vị trí kết quả K-th.
8. **JNP-1331/JNP-934:** hướng dịch Caesar, alphabet và wrap chưa đủ rõ; ví dụ diễn đạt encode/decode lẫn nhau.
9. **JNP-1413:** `submitDataStringArray` nhưng ví dụ tần suất là mảng số phẳng; cần contract test/WSDL quyết định phần tử chuỗi.
10. **JNP-1428:** ví dụ xếp `banana` vào nhóm 2 nguyên âm dù từ này có 3; thứ tự các nhóm cũng chưa quy định.
11. **JNP-1434:** “giữ nhóm A, D” cần xác nhận có giữ nguyên thứ tự và có xét biên chính xác như mô tả.
12. **JNP-1435:** không nói có lọc theo status trước khi cộng tổng; mặc định cộng mọi order.
13. **JNP-1339:** JSON ví dụ không chuẩn và yêu cầu bảo toàn thứ tự key; cần xác định parser chấp nhận phạm vi nào.
14. **REST Q2031:** spec nói `answer` là object `{finalPrice}`, ví dụ output chỉ là một số.
15. **REST Q2171:** event không có transition được bỏ qua theo ví dụ, nhưng chưa tuyên bố rõ.
16. **REST Q2172:** LRU duplicate sau khi key đã bị eviction có được nhận lại hay không chưa rõ.
17. **Topo/knapsack/graph:** nhiều đề thiếu tie-break khi có nhiều đáp án đúng. Checker nên chấp nhận mọi đáp án tối ưu hợp lệ nếu đề không khóa thứ tự; nếu server hiện hữu đòi một chuỗi duy nhất thì phải bổ sung tie-break vào đề.
18. **Q2192:** input mẫu yêu cầu lọc type `B` nhưng toàn bộ record là type `A`, trong khi vẫn có output; đây là mâu thuẫn trực tiếp.
19. **Rounding/float:** nhiều đề nói “round2” nhưng không quy định half-up/half-even và locale. Chọn `BigDecimal` + `HALF_UP`, dấu chấm thập phân, trừ khi golden test chứng minh khác.
20. **Encoding:** mặc định UTF-8 cho text; Java `writeUTF/readUTF` dùng modified UTF-8 theo chuẩn JDK. Hai loại không được trộn.

Quy trình xử lý mơ hồ được chia hai loại:

- **Mơ hồ hệ thống/contract:** Codex tự chọn phương án kỹ thuật an toàn, kế thừa contract của đề tương tự, ghi decision record và kiểm chứng bằng generated/reference client. Không yêu cầu người dùng phê duyệt từng port, framework, timeout implementation, security control hay artifact.
- **Mơ hồ nội dung câu hỏi:** khi hai cách hiểu tạo ra đáp án đúng khác nhau, đánh dấu `NEEDS_QUESTION_DECISION`, viết 2–3 test minh họa và yêu cầu người dùng chọn. Sau khi chọn, quy tắc được ghi công khai vào statement chuẩn hóa và test regression.

### A7. Quy tắc kế thừa WSDL, `.proto` và RMI artifact

Khi một đề thiếu contract đầy đủ, áp dụng theo thứ tự:

1. Chọn đề cùng `protocolType`, cùng service family (`DATA`, `CHARACTER`, `OBJECT`) và cùng kiểu request/submit gần nhất.
2. Ưu tiên contract đã xuất hiện sớm hơn trong ngân hàng và có mô tả chữ ký/field đầy đủ.
3. Giữ nguyên tên service, method, package, field type, `serialVersionUID` và registry name đã được nêu; chỉ thêm type/message mới khi đề hiện tại yêu cầu rõ.
4. Nội dung ghi rõ ở đề hiện tại luôn thắng contract kế thừa. Nếu hai nguồn vẫn tạo ra đáp án khác nhau, chuyển sang `NEEDS_QUESTION_DECISION`.
5. Sinh ba artifact từ một source of truth: server contract, client artifact tải về và reference client.
6. Snapshot contract bằng checksum; thay đổi breaking tạo version mới, không sửa artifact của attempt/exam đã bắt đầu.
7. WSDL phải qua `wsimport` client test; `.proto` phải generate/compile Java stub; RMI JAR phải chạy serialization round-trip và remote invocation test trên JVM sạch.

Ánh xạ mặc định:

- `WS_DATA`/`SOAP_DATA` dùng chung DataService contract, khác version operation nếu tên submit khác.
- `WS_CHARACTER`/`SOAP_CHARACTER` dùng chung CharacterService contract.
- `WS_OBJECT`/`SOAP_OBJECT` dùng chung ObjectService contract và model classes.
- `GRPC_*` dùng `JudgeService` cho chuỗi generic, `TypedJudgeService` cho structured payload.
- `RMI_BYTE`, `RMI_DATA`, `RMI_CHARACTER`, `RMI_OBJECT` dùng bốn interface chuẩn đã mô tả lặp lại trong ngân hàng; object class cụ thể được thêm vào contract JAR.

---

## B. Phân tích hệ thống

### B1. Tác nhân

- **Sinh viên:** xem đề, bắt đầu attempt, chạy client riêng, xem kết quả/lịch sử, làm thi thử.
- **Quản trị viên/giảng viên:** nhập/chỉnh/sao chép/publish đề, preview generator, chạy reference client, tạo đề thi, xem lỗi hệ thống.
- **Chương trình Client:** tác nhân kỹ thuật thực hiện wire protocol; không được tin cậy.
- **Protocol gateway:** tiếp nhận TCP/UDP/RMI/SOAP/REST/gRPC, kiểm tra thứ tự và deadline.
- **Judge core:** sinh input, tính expected result/validate property, quyết định verdict.
- **Scheduler/cleanup:** hết hạn attempt/exam, giải phóng resource, backup và dọn event cũ.

### B2. Chức năng bắt buộc

- Đăng ký/đăng nhập bằng `studentCode` duy nhất; role USER/ADMIN.
- Danh sách 239 đề, filter/search/progress và trang chi tiết.
- Bắt đầu attempt, cấp server address/port/runtime `qCode`, deadline và contract tải về.
- Nhận phase 1 từ client, sinh input riêng cho attempt, lưu snapshot trước khi gửi.
- Nhận answer, kiểm tra cả protocol và nội dung, lưu verdict có mã lỗi.
- Website polling trạng thái mỗi 1–2 giây; lịch sử các lần làm.
- Rate limit, timeout, payload limit, chống replay và cách ly phiên.
- Admin preview/publish/disable question; audit version.
- Thi thử: template, session, timer, nhiều question item, tổng điểm và khóa kết quả khi hết giờ.

### B3. Định danh người dùng và lần làm

`alias` trong `N.md` là mã nội dung (ví dụ Q1511); `qCode` gửi qua mạng là **attempt token runtime**, không phải primary key của question.

Khi người dùng bấm bắt đầu:

1. Tạo `attemptId` UUID nội bộ.
2. Sinh `runtimeQCode` base62 dài 8 ký tự bằng CSPRNG, kiểm tra unique, TTL mặc định 10 phút.
3. Lưu mapping `(studentCode, runtimeQCode) → attemptId, questionVersionId`.
4. Chỉ cho phép token bắt đầu phase 1 một lần; retry chỉ theo policy của transport.
5. UDP/SOAP/REST/gRPC sinh thêm `requestId` và bind vào attempt.
6. Sau terminal verdict, mọi submit tiếp theo là `REPLAY_REJECTED` và không đổi kết quả.

Không bind cứng attempt vào source IP vì nhiều sinh viên có thể ở chung NAT và client có thể đổi port; IP chỉ dùng cho rate limit/audit.

### B4. Vòng đời phiên làm bài

```text
CREATED
  -> TOKEN_ISSUED
  -> CLIENT_IDENTIFIED
  -> INPUT_GENERATED
  -> INPUT_SENT
  -> AWAITING_ANSWER
  -> RECEIVED
  -> VALIDATING
  -> ACCEPTED | WRONG_ANSWER | FORMAT_ERROR | TYPE_ERROR
              | PROTOCOL_ERROR | OUT_OF_ORDER | TIMEOUT
              | DISCONNECTED | REPLAY_REJECTED | SERVER_ERROR
  -> CLOSED
```

Quy tắc:

- Transition chạy trong transaction/optimistic lock; mỗi attempt có `version` để hai packet không cùng thắng.
- Input snapshot và expected descriptor được commit **trước** khi gửi input cho client.
- `SERVER_ERROR` không tính là bài sai và cho phép tạo attempt mới; các lỗi client là terminal verdict.
- Event log lưu stage, timestamp, byte count, remote address hash, error code; không log password/token, signingKey, answer bí mật hoặc full object không cần thiết.
- Cleanup đóng socket, hủy task, xóa cache và đánh dấu expired; PostgreSQL là source of truth.

### B5. Luồng theo nhóm giao thức

#### TCP legacy

Một connection tương ứng một attempt. Listener đọc handshake theo profile, resolve token, sinh snapshot, gửi input, đọc đúng kiểu/thứ tự answer, chấm và đóng. Mỗi connection chạy trên virtual thread nhưng đi qua semaphore giới hạn. `SO_TIMEOUT` và deadline tuyệt đối đều được áp dụng.

#### UDP

Datagram phase 1 resolve attempt và tạo requestId 8 ký tự. State được lưu theo requestId; phase 2 phải đến trước TTL, cùng student/question mapping và chưa submit. UDP duplicate phase 1 trong một cửa sổ ngắn có thể trả lại cùng challenge để chịu packet retry; duplicate phase 2 không chấm lần hai.

#### RMI/SOAP

Method request đóng vai phase 1; method submit đóng vai phase 2. Session lookup dựa trên `studentCode + runtimeQCode`, không dựa vào Java thread. RMI contract class được version hóa; SOAP WSDL và namespace được snapshot/publish như artifact.

#### REST/gRPC

Phase 1 trả `requestId + data`; phase 2 bắt buộc đúng method/path/header/message type. Chấm transport semantics trước, answer semantics sau. REST trả HTTP code và response body ổn định; gRPC trả status code phù hợp nhưng verdict vẫn lưu database.

#### MIXED

`WorkflowOrchestrator` nắm state machine, không adapter nào tự giữ state riêng. Output phase RMI/SOAP trở thành credential có TTL cho phase UDP/TCP; kết quả phase socket phải được nối lại đúng object trước khi submit.

### B6. Quy trình sinh dữ liệu và chấm

Mỗi question version tham chiếu bốn thành phần độc lập:

- `Generator<I>`: nhận seed + parameter, tạo input hợp lệ.
- `AnswerFunction<I,O>` hoặc `Validator<I,A>`: tạo canonical answer hoặc kiểm tra property.
- `Codec<I/A>`: encode/decode theo wire format.
- `Comparator<O/A>`: exact, normalized text, numeric tolerance, set/multiset, ordered list, graph-path validity hoặc optimality.

Seed được sinh ngẫu nhiên, lưu cùng input snapshot để tái hiện. Với bài có nhiều đáp án hợp lệ, checker kiểm tra ràng buộc và objective, không so chuỗi cố định. Với date-based question, `referenceTime` nằm trong snapshot.

### B7. Mã lỗi phía người dùng

Website chỉ hiển thị thông tin giúp sửa client nhưng không lộ đáp án:

- `CONNECTION_OK`, `ACCEPTED`, `WRONG_ANSWER`.
- `UNKNOWN_STUDENT`, `INVALID_OR_EXPIRED_QCODE`, `ATTEMPT_ALREADY_USED`.
- `WRONG_PORT_OR_PROTOCOL`, `BAD_HANDSHAKE`, `MALFORMED_PAYLOAD`.
- `TYPE_MISMATCH`, `UNEXPECTED_MESSAGE`, `OUT_OF_ORDER`, `INCOMPLETE_RESPONSE`.
- `TIME_LIMIT_EXCEEDED`, `CLIENT_DISCONNECTED`, `PAYLOAD_TOO_LARGE`.
- `CONTRACT_CLASS_REJECTED`, `SERIAL_VERSION_MISMATCH`.
- `SERVER_ERROR_RETRY_ALLOWED`.

Trong chế độ thi, chỉ hiển thị verdict tổng quát; sau khi thi kết thúc mới mở diagnostic theo policy.

---

## C. Giải pháp kỹ thuật

### C0. Quyền quyết định và cơ chế escalation

Các rủi ro thuộc hệ thống do Codex tự phân tích, quyết định, triển khai và kiểm thử: kiến trúc, công nghệ, schema, concurrency, port binding, timeout, retry, rate limit, bảo mật, logging, backup, AWS, chi phí và khả năng chịu tải. Mỗi quyết định quan trọng được ghi thành Architecture Decision Record cùng lý do, phương án thay thế và cách rollback; không chuyển gánh nặng kỹ thuật này cho người dùng.

Chỉ escalation cho người dùng khi vấn đề thuộc **nghiệp vụ câu hỏi** và làm thay đổi tập đáp án được chấp nhận, ví dụ công thức, tie-break, rounding, thứ tự output hoặc ví dụ mâu thuẫn. Thiếu WSDL/`.proto`/RMI artifact tự nó không phải lý do escalation nếu có thể kế thừa nhất quán theo A7.

### C1. Kiến trúc lựa chọn

**Modular monolith một JVM, một PostgreSQL, một EC2.** Ranh giới module là package/API rõ ràng chứ không phải microservice:

```text
web-ui / web-api
        |
attempt-service --- exam-service --- question-service
        |                  |
judge-core (generator, validator, comparator, codec)
        |
transport adapters
  tcp | udp | rmi | soap | rest | grpc | mixed
        |
repositories -> PostgreSQL
```

Lý do:

- Java là con đường ít rủi ro nhất để tương thích `ObjectInputStream`, modified UTF, RMI và class UID.
- Một process giảm RAM, deploy và chi phí; không có nhu cầu queue/distributed transaction ở 50–100 người.
- Virtual threads phù hợp connection chủ yếu chờ I/O; Oracle mô tả chúng dùng ít resource và phù hợp blocking I/O, nhưng không giúp tác vụ CPU-bound.
- Adapter tách khỏi judge core giúp cùng thuật toán dùng qua nhiều protocol.
- Repository/service layer và transaction tập trung giúp tránh N+1, lẫn state và lỗi partial update.

### C2. Stack đề xuất

| Thành phần | Lựa chọn | Lý do |
|---|---|---|
| Runtime | Eclipse Temurin Java 21 LTS | ổn định, virtual threads, đầy đủ RMI/serialization |
| Web/backend | Spring Boot 4.2 | REST/MVC/security/validation/health; tài liệu hiện tại hỗ trợ Java 17–27 |
| Build | Maven Wrapper | dễ chạy trên Windows/Linux/CI, dependency lock qua version pin |
| TCP/UDP | JDK `ServerSocket`, `DatagramSocket`, NIO, virtual-thread executor | kiểm soát wire format chính xác, ít framework |
| SOAP | Apache CXF JAX-WS | xuất WSDL/SOAP 1.1 trong Java hiện đại |
| gRPC | grpc-java + `grpc-netty-shaded` | `.proto` là contract tải về; giảm rủi ro native ARM |
| Database | PostgreSQL 17 + Flyway + Spring JDBC/Jdbi | JSONB cho snapshot, transaction rõ, ít magic hơn JPA |
| Cache | Caffeine cho active-attempt lookup | một instance; PostgreSQL vẫn là source of truth |
| UI | Thymeleaf + CSS + JavaScript polling | không cần Node build/SPA, đơn giản để phát triển và vận hành |
| Reverse proxy/TLS | Caddy | HTTPS tự động cho website/REST/SOAP; raw protocol giữ port riêng |
| Deploy | Docker Compose + systemd | app, PostgreSQL, Caddy; dễ backup/rollback |
| Test | JUnit 5, Testcontainers, jqwik, custom Java load harness, k6 cho HTTP | unit/property/wire/integration/load |
| Quan sát | structured JSON logs, Spring Actuator, EC2/CloudWatch basic metrics | đủ cho một máy, không dựng observability cluster |

Pin phiên bản cụ thể trong build khi bắt đầu triển khai; không dùng `latest` image/tag.

### C3. Các phương án đã cân nhắc

| Phương án | Quyết định | Lý do |
|---|---|---|
| Node.js/TypeScript hoặc Go làm server chính | Không chọn | Java Serialization/RMI compatibility sẽ khó và rủi ro hơn đáng kể |
| Microservices theo từng protocol | Không chọn | tăng container, RAM, networking, deploy và state coordination mà chưa tạo giá trị |
| Redis/RabbitMQ | Hoãn | single-node và 100 users chưa cần; semaphore/cache/database đủ |
| RDS PostgreSQL | Hoãn | chi phí cố định cao so với $100 credit; local PostgreSQL đủ cho giai đoạn một máy chủ |
| SQLite | Không chọn production | concurrent writes/event history và migration/JSON query kém phù hợp hơn PostgreSQL |
| React/Next.js SPA | Hoãn | build/deploy/auth state phức tạp hơn nhu cầu catalog/results |
| WebSocket cho trạng thái | Hoãn | polling 1–2 giây đơn giản và đủ; có thể đổi sang SSE sau |
| Server compile/run code sinh viên | Không làm | trái nguyên lý hệ thống; client chạy trên máy sinh viên |

### C4. Tổ chức mã nguồn dự kiến

```text
src/main/java/.../
  domain/             # Attempt, verdict, question version, exam
  application/        # services/use cases, transaction boundaries
  persistence/        # repositories, Flyway mapping
  judge/              # generators, validators, codecs, comparators
  transport/
    tcp/ udp/ rmi/ soap/ rest/ grpc/ mixed/
  web/                # MVC, API, security, admin
  contracts/          # exact TCP/UDP/RMI serializable classes
src/main/resources/
  db/migration/
  templates/ static/
  question-bank/      # normalized manifests, generated—not original N.md
  wsdl/ proto/
question/             # giữ nguyên nguồn do người dùng cung cấp
tools/                # importer, manifest validator, reference clients
```

Ban đầu vẫn là một Maven module để đạt tốc độ; chỉ tách artifact `client-contracts.jar`/`.proto`/WSDL ở build output. Không tạo nhiều module Maven trước khi có nhu cầu thật.

### C5. Mô hình dữ liệu

Các bảng tối thiểu:

- `app_user(id, student_code, password_hash, display_name, role, status, created_at)`.
- `question(id, source_id, code, alias, current_version_id, status, public)`.
- `question_version(id, question_id, version, source_checksum, protocol_type, manifest_json, statement_html, published_at)`.
- `attempt(id, user_id, question_version_id, runtime_qcode_hash, state, verdict, seed, reference_time, input_json, expected_json, error_code, started_at, deadline_at, finished_at, version)`.
- `attempt_event(id, attempt_id, stage, event_type, safe_metadata_json, occurred_at)`.
- `exam_template`, `exam_template_item`, `exam_session`, `exam_session_item`.
- `audit_log` cho thao tác admin/publish.

Index bắt buộc: `app_user(student_code) unique`, token hash unique khi active, `attempt(user_id, question_version_id, started_at desc)`, `attempt(state, deadline_at)`, `attempt_event(attempt_id, occurred_at)`.

Snapshot bí mật có retention ngắn; lịch sử lâu dài chỉ giữ seed, verdict và metadata cần thiết. Không trả expected answer qua API người dùng.

### C6. Manifest ngân hàng bài

Mỗi đề có manifest versioned, ví dụ về mặt khái niệm:

```yaml
identity: { alias: Q1511, sourceCode: 1511, version: 1 }
transport: { profile: TCP_BYTE_RAW, port: 2206, timeoutMs: 5000 }
flow: [HANDSHAKE, SEND_INPUT, RECEIVE_ANSWER, CLOSE]
generator: { type: UNSIGNED_BYTE_LIST, count: [8, 32] }
judge: { type: SUM_MOD, modulus: 256 }
codec: { input: CSV_DECIMAL, answer: DECIMAL_STRING }
limits: { maxInboundBytes: 4096, maxAttemptsPerMinute: 6 }
```

Phân mức mở rộng:

- **Chỉ cấu hình:** tái sử dụng profile, generator, judge function và codec đã có.
- **Plugin logic:** cần generator/validator pure Java mới nhưng không đổi transport.
- **Adapter/contract mới:** giao thức mới, class/WSDL/proto mới hoặc workflow MIXED; bắt buộc review bảo mật và wire test.

Importer đọc `N.md`, lưu HTML gốc và metadata, tạo skeleton manifest; không tự suy luận và publish logic từ prose. `source_checksum` phát hiện tài liệu thay đổi.

### C7. Bảo mật

- Website: BCrypt/Argon2 password, secure HttpOnly session cookie, CSRF, validation và RBAC.
- Token attempt: CSPRNG, TTL, one-time, chỉ lưu hash; không coi `studentCode` là bí mật.
- Per-user tối đa 3 active attempts, per-IP connection cap, global semaphore từng listener.
- Max length trước cấp phát; UDP object < 8 KiB mục tiêu; NIO frame có max 64 KiB; JSON/XML có depth/size limit.
- Java deserialization dùng `ObjectInputFilter` allow-list đúng package/class, giới hạn depth/reference/array/bytes. Oracle cảnh báo deserialization dữ liệu không tin cậy là nguy hiểm; tuyệt đối không allow `*`.
- SOAP tắt external entity/DTD; JSON reject field/size bất thường; gRPC giới hạn inbound message.
- Plain TCP/UDP/RMI theo đúng đề không có TLS: chỉ gửi token ngắn hạn, không gửi password/session cookie; ghi rõ rủi ro nghe lén.
- PostgreSQL chỉ bind private Docker network/localhost; không mở 5432 trong Security Group.
- SSH không mở `0.0.0.0/0`; ưu tiên SSM hoặc allow-list IP quản trị.
- Không log signing key, auth token, expected answer, serialized payload raw hay PII không cần thiết.
- Security Group chỉ mở đúng TCP/UDP ports đã publish; port unused phải đóng.

### C8. Độ tin cậy và cách ly

- Mỗi handler bọc exception boundary; lỗi một client không dừng accept loop.
- Deadline và cancel task ở mọi I/O; socket luôn đóng bằng `try-with-resources`.
- Bounded semaphore ngăn connection flood dù virtual thread rẻ.
- Optimistic locking/unique constraint đảm bảo một submit terminal duy nhất.
- Graceful shutdown ngừng nhận mới, chờ tối đa 10 giây, đánh dấu session dở dang `SERVER_ERROR`.
- Health checks riêng cho web, DB và từng listener bind.
- Reference client chạy smoke test sau deploy; deploy chỉ healthy khi ít nhất vertical slice Q1511 đạt AC.

---

## D. Kế hoạch triển khai

### D1. Các quality gate triển khai

**Gate 1 — Nền tảng và một luồng end-to-end:**

- Import/catalog đủ 239 đề và giữ nguyên nội dung nguồn.
- Tài khoản, trang danh sách/chi tiết/lịch sử.
- Attempt token, state machine, persistence, cleanup và polling kết quả.
- Một vertical slice thật: **Q1511/TCP_BYTE_RAW** từ website → client → server → verdict.
- Error codes, rate/size/time limits và unit/integration/negative tests cho slice này.
- Docker Compose, EC2, HTTPS website, backup và budget alarm.

Gate này chỉ xác nhận kiến trúc và quy trình chấm; chưa được quảng bá là hệ thống hoàn chỉnh.

**Gate 2 — Coverage adapter cốt lõi:** TCP_DATA, TCP_CHARACTER, TCP_OBJECT, TCP_GZIP, TCP_NIO, UDP_DATA, UDP_STRING, UDP_OBJECT và ít nhất một câu đại diện cho mỗi profile.

**Gate 3 — Coverage mọi giao thức:** RMI, SOAP/WS, REST, gRPC và MIXED có contract/reference client/negative test đầy đủ.

**Gate 4 — Coverage đủ 239 đề:** mọi alias ở mục I đạt `SUPPORTED`; các mục `NEEDS_QUESTION_DECISION` phải được người dùng quyết định và chuyển thành regression test trước khi qua gate. Contract suy ra theo A7 mang trạng thái `INFERRED_CONTRACT` trong quá trình phát triển nhưng vẫn có thể đạt `SUPPORTED` sau khi vượt contract test.

**Gate 5 — Sản phẩm/vận hành:** admin authoring, thi thử, security hardening, backup/restore và load target 50–100 users đạt Definition of Done.

### D2. Danh sách nhiệm vụ chi tiết

| ID | Phạm vi | Mục tiêu/nội dung | Phụ thuộc | Đầu ra và tiêu chí hoàn thành | Kiểm thử | ETA |
|---|---|---|---|---|---|---:|
| P0 | Đã làm | Khảo sát toàn bộ repo/239 đề, phân loại protocol và rủi ro | — | `PLAN.md` được phê duyệt | đối chiếu count/alias | 4–6h |
| M1 | Nền tảng | Scaffold Java/Spring, package boundary, config profile, migration | P0 | app build/test/start; health endpoint; không viết handler business trong controller | build + context test | 0.5–1d |
| M2 | Nền tảng | Schema PostgreSQL và repository/service transaction | M1 | migration chạy từ DB rỗng; unique/index đúng | Testcontainers + concurrency test | 0.5–1d |
| M3 | Nền tảng | Import `N.md`, catalog/search/detail | M1,M2 | đúng 239 đề, count theo protocol khớp; source checksum; không sửa nguồn | importer golden test | 0.5–1d |
| M4 | Nền tảng | Đăng ký/login/role và trang cơ bản | M1,M2 | unique studentCode, hash password, session/CSRF, route admin protected | auth/authorization tests | 1d |
| M5 | Nền tảng | Attempt state machine, runtime qCode, event log, cleanup | M2,M4 | transition hợp lệ; token hết hạn/one-time; server error phân biệt client error | unit + race test | 1–2d |
| M6 | Nền tảng | Generator/checker/codec Q1511 | M3,M5 | nhiều input khác nhau, checksum mod 256 đúng, tái hiện bằng seed | property test 1.000 seeds | 0.5d |
| M7 | Nền tảng | TCP raw listener 2206 + Q1511 vertical slice | M5,M6 | reference client nhận input/nộp answer; AC/WA/format/timeout/disconnect đúng | wire integration + mutants | 1d |
| M8 | Nền tảng | UI start attempt và polling result/history | M5,M7 | người dùng không thao tác thủ công để refresh; không lộ expected | browser/API integration | 1d |
| M9 | Nền tảng | Hardening slice: caps, structured logs, admin diagnostics | M7,M8 | oversize/replay/flood bị chặn; lỗi khác không hạ listener | negative/fuzz smoke | 1d |
| M10 | Nền tảng | Container/deploy EC2/Caddy/Postgres/backup | M1–M9 | deploy từ máy sạch; HTTPS; raw port reachable; restore backup thử thành công | deploy smoke + restore drill | 1–2d |
| X1 | Adapter cốt lõi | TCP_DATA và TCP_CHARACTER, câu đại diện/profile | M5 | typed order/line terminator chính xác | Java reference clients | 1–2d |
| X2 | Adapter cốt lõi | UDP_DATA/UDP_STRING và requestId state | M5 | duplicate/reorder/expired datagram xử lý đúng | loss/duplicate simulation | 1–2d |
| X3 | Adapter cốt lõi | TCP/UDP Object contract + allow-list | M5 | exact FQCN/UID; malicious class rejected | serialization golden/security tests | 1–2d |
| X4 | Adapter cốt lõi | GZIP và NIO frame adapters | M5 | flush/readFully/fragmentation đúng | forced fragmented writes | 1–2d |
| F1 | Coverage | Hoàn thiện mọi TCP/UDP profile và các oracle liên quan | X1–X4 | toàn bộ 89 TCP/UDP đề đạt tiêu chí coverage | per-question matrix | 5–8d |
| F2 | Coverage | RMI registry/services/contracts | M5 | 54 RMI đề, fixed ports, downloadable JAR | generated/reference clients | 3–5d |
| F3 | Coverage | SOAP/WS endpoints và WSDL v1/v2 | M5 | 45 SOAP/WS đề, wsimport client chạy | contract snapshot + SOAP tests | 3–5d |
| F4 | Coverage | REST semantics | M5 | 39 đề; method/path/header được chấm riêng | HTTP contract/negative tests | 3–4d |
| F5 | Coverage | gRPC generic/typed và `.proto` | M5 | 9 đề; plaintext 2240; artifact tải được | grpc-java generated clients | 2–3d |
| F6 | Coverage | MIXED orchestrator | F2,F3,X2 | 3 workflow; timeout/retry/correlation đúng | multi-adapter E2E | 2–3d |
| F7 | Hoàn thiện | Admin authoring/preview/publish/versioning | M3,F1–F6 | draft không public; publish immutable; rollback version | lifecycle tests | 2–3d |
| F8 | Hoàn thiện | Thi thử | M5,F7 | manual/random template, timer, score, no answer leak | clock/concurrency/security tests | 2–3d |
| F9 | Hoàn thiện | Load test/tune 50–100 users | F1–F8 | đạt SLO đã nêu hoặc có báo cáo bottleneck/cấu hình mới | custom harness + k6 | 1–2d |

ETA là effort estimate, không phải deadline. Các việc có thể chạy song song sau khi nền tảng ổn định và nhiều oracle dùng chung được logic. Contract thiếu được xử lý tự động theo A7; critical path cần người dùng chỉ còn các mâu thuẫn nội dung làm thay đổi đáp án đúng ở A6.

### D3. Thứ tự vertical slices sau Q1511

1. Q1511 TCP raw checksum.
2. Q1521 TCP Data typed int + writeUTF.
3. Q1532 TCP Character text normalization.
4. Q1612 UDP two-phase requestId.
5. Q1541 TCP Object exact class/UID.
6. Q1551 GZIP.
7. Q1561 NIO frame.
8. Q1711 RMI.
9. Q2211 SOAP.
10. Q2011 REST.
11. Q2111 gRPC.
12. JNP-953 MIXED cuối cùng.

Mỗi slice chỉ mở rộng khi slice trước có golden client, negative mutants và persistence/result UI hoàn chỉnh.

### D4. Definition of Done toàn hệ thống

- Trong quá trình phát triển, 239 question version có trạng thái rõ `SUPPORTED`, `INFERRED_CONTRACT`, `NEEDS_QUESTION_DECISION` hoặc `DISABLED`; không có đề “im lặng bị bỏ sót”. Bản phát hành hoàn chỉnh không còn `INFERRED_CONTRACT` chưa test hoặc `NEEDS_QUESTION_DECISION`.
- Tổng count theo protocol trong DB khớp A2/A3.
- Mỗi đề SUPPORTED vượt mọi tiêu chí E6.
- Deploy/restart không mất lịch sử; active session dở dang được kết thúc có lý do.
- Thi thử không lộ expected/input seed và khóa đúng thời gian.
- Tải 100 user đạt SLO hoặc tài liệu ghi rõ cấu hình EC2 cần nâng.
- Backup restore đã diễn tập, không chỉ “có file backup”.

---

## E. Kế hoạch kiểm thử

### E1. Kim tự tháp kiểm thử

1. **Unit/pure function:** generator constraints, oracle, parser, formatter, comparator.
2. **Property-based:** hàng trăm/nghìn seed; invariant như checksum range, generated graph connected, answer validator chấp nhận canonical answer.
3. **Contract/wire:** byte fixtures cho modified UTF, serialized object, GZIP, frame length, UDP prefix, SOAP XML, protobuf.
4. **Integration:** listener thật + PostgreSQL Testcontainers + reference client.
5. **End-to-end:** browser start attempt, chạy client, website hiện verdict.
6. **Negative/fuzz:** malformed/truncated/oversize/out-of-order/replay/wrong class/timeout.
7. **Load/soak:** 50–100 client đồng thời, nhiều profile và lỗi xen kẽ.

### E2. Reference client và mutant client

Mỗi transport profile cần một reference client tối giản, dùng đúng API mà sinh viên được yêu cầu. Không dùng shortcut gọi nội bộ judge. Từ client chuẩn tạo mutant:

- sai answer nhưng đúng format;
- đúng value nhưng sai type/format/order;
- thiếu field/message hoặc đóng sớm;
- gửi muộn hơn deadline;
- dùng token/requestId của attempt khác;
- payload quá lớn hoặc object class không allow-list;
- REST sai method/path/header; NIO length sai; UDP requestId sai.

### E3. Kiểm thử chấm chính xác

- Canonical answer phải được một implementation độc lập hoặc brute-force oracle kiểm tra ở input nhỏ.
- Numeric dùng `BigDecimal` khi đề yêu cầu round; comparator ghi rõ tolerance.
- Collection phân biệt ordered list, set và multiset.
- Multiple valid answer: kiểm tra feasibility + objective; không ép một ordering không được đề quy định.
- Date/time dùng clock injection và timezone cố định UTC trong backend; hiển thị Asia/Bangkok ở UI.
- Random seed được log nội bộ để reproduce mọi WA khi admin điều tra.

### E4. Kiểm thử đồng thời và cách ly

Kịch bản tối thiểu:

- 100 người cùng một đề, 100 input/answer khác nhau.
- Một người 3 attempt, answer tráo chéo bị từ chối.
- Hai UDP packet cùng requestId đến gần đồng thời chỉ có một terminal transition.
- Client độc hại giữ connection không gửi; semaphore được giải phóng sau timeout.
- 20% client gửi malformed; 80% client chuẩn vẫn hoàn thành.
- Restart app giữa attempt: attempt được đánh dấu server error/expired, không gán nhầm answer sau restart.

### E5. SLO kiểm thử tải ban đầu

Trên cấu hình ứng viên t4g.small và t4g.medium, chạy cùng workload để quyết định bằng dữ liệu:

- 100 virtual users, ramp 2 phút, steady 10 phút, gồm 60% TCP/UDP, 25% HTTP/SOAP, 15% RMI/gRPC.
- Không có cross-session leak; error nội bộ < 0,1%; correct client AC ≥ 99,9%.
- p95 phase-1 response < 500 ms cho bài không CPU-heavy; p99 < 1 s trong LAN gần region.
- RSS app + DB < 80% RAM; không swap liên tục; DB connection < pool cap.
- CPU không duy trì vượt baseline burst quá lâu; theo dõi CPU credit balance/surplus.
- Sau test, active connection/session trở về gần 0 trong 30 giây; không tăng heap liên tục qua 3 vòng.

### E6. Khi nào một đề được coi là hỗ trợ hoàn chỉnh

Một đề chỉ được gắn `SUPPORTED` khi:

1. Manifest schema hợp lệ, trỏ đúng protocol profile và source checksum.
2. Nội dung website có address/port, qCode runtime, wire sequence, type/format, timeout, artifact cần tải.
3. Generator vượt ít nhất 1.000 property seeds hoặc bộ biên tương đương.
4. Canonical/reference client đạt AC 20 attempt ngẫu nhiên liên tiếp.
5. Ít nhất 5 mutant categories bị phân loại đúng, không gây server error.
6. Wire/contract snapshot pass trên Linux/Windows Java client khi liên quan.
7. 50 attempt song song không lẫn input/requestId/verdict.
8. Timeout, disconnect, oversize và replay giải phóng resource.
9. Admin preview/reproduce được bằng seed; publish version immutable.
10. Ambiguity/tie-break/rounding đã ghi rõ trong statement chuẩn hóa.

---

## F. Kế hoạch triển khai AWS

### F1. Topology tối giản

```text
Internet
  -> EC2 public IPv4 / domain
       443 Caddy -> Spring web/REST/SOAP
       2206–2211 raw TCP/UDP adapters
       1099 + 1098 RMI registry/object
       2240 gRPC plaintext
       Docker private network -> PostgreSQL (không public)
       gp3 EBS -> DB data + backup ngắn hạn
```

Không dùng NAT Gateway, ALB, RDS, ECS/EKS hoặc Redis trong giai đoạn một máy chủ. Một public IPv4 đủ cho mọi port; website hiển thị domain/IP và port theo đề.

### F2. Cấu hình máy chủ ứng viên

**Pilot tiết kiệm:** `t4g.small` (2 vCPU, 2 GiB), Ubuntu/Amazon Linux ARM64, gp3 30 GiB.

- JVM `-Xms256m -Xmx768m`, Postgres khoảng 384–512 MiB, connection pool 10–15.
- Phù hợp môi trường pilot và load nhẹ; phải kiểm chứng vì SOAP/CXF + gRPC + RMI trong cùng JVM có thể làm 2 GiB chật.
- AWS hiện liệt kê t4g.small là Free Tier eligible; trang T4g còn nêu trial 750 giờ/tháng đến 31/12/2026. Không thiết kế ngân sách dựa dài hạn vào trial sắp hết.

**Mục tiêu 50–100 user an toàn hơn:** `t4g.medium` (2 vCPU, 4 GiB), gp3 30–40 GiB.

- JVM 1.5–2 GiB, Postgres 512–768 MiB.
- Chỉ nâng sau load test chứng minh small thiếu RAM/CPU; thay đổi instance type không đổi kiến trúc.
- Fallback `t3.small/medium` x86_64 nếu dependency/image ARM64 không tương thích, nhưng phải so lại giá.

T4g là burstable. AWS nêu T4g mặc định Unlimited và có thể phát sinh phí surplus CPU khi mức trung bình vượt baseline. Production nên bắt đầu Standard để khóa rủi ro chi phí hoặc đặt alarm cho `CPUSurplusCreditsCharged`; load test quyết định.

### F3. Chi phí và thời gian duy trì credit

Không hard-code một giá EC2 theo region vì giá thay đổi và tài khoản có Free Tier khác nhau. Trước launch, lấy giá tại đúng region bằng AWS Pricing Calculator/console. Công thức tháng:

```text
730 × giá EC2 theo giờ
+ 730 × phí public IPv4 (nếu không được Free Tier bù)
+ gp3 GB-tháng
+ data transfer out
+ CPU surplus credit (nếu Unlimited)
+ backup/S3/CloudWatch vượt free allowance
```

AWS hiện công bố public IPv4 là **$0,005/giờ**, tương đương khoảng **$3,65/tháng** cho một IP trước miễn phí. Tài liệu Free Tier hiện nêu tài khoản mới nhận $100 credit, có thể kiếm thêm tối đa $100, và thời hạn free plan là 6 tháng hoặc hết credit. Tài khoản Free plan có thể đóng khi hết thời hạn/credit, nên phải backup ra ngoài trước mốc đó.

Ngân sách mục tiêu:

- Pilot small: đặt trần **$20–30/tháng** trước credit; $100 thường tương đương khoảng 3–5 tháng tùy region/free allowance/transfer.
- Medium: đặt trần **$40–55/tháng**; $100 khoảng 1,8–2,5 tháng.
- Đây là budget envelope, không phải báo giá. Ghi lại screenshot/calculator estimate tại ngày deploy và cập nhật mục này.

Tạo AWS Budget alerts ở 20%, 50%, 80%, 100% credit; bật anomaly detection/billing notification. Không cấp quyền tạo resource ngoài IaC/deploy role cần thiết.

### F4. Region

Benchmark từ mạng sinh viên tới Singapore và Thailand nếu tài khoản hỗ trợ. Chọn region có latency ổn định, t4g/Free Tier khả dụng và giá tốt; không chọn chỉ vì gần địa lý. Do protocol timeout 5 giây, latency thường không phải bottleneck nhưng packet loss và ISP routing có ảnh hưởng.

### F5. Security Group

| Port | Protocol | Mục đích | Scope |
|---:|---|---|---|
| 443 | TCP | website/HTTPS, REST/SOAP qua reverse proxy nếu map | public |
| 2206 | TCP | raw byte | public khi profile enabled |
| 2207 | TCP+UDP | TCP Data / UDP Data | public khi enabled |
| 2208 | TCP+UDP | TCP Character / UDP String / mixed | public khi enabled |
| 2209 | TCP+UDP | Object streams | public khi enabled |
| 2210 | TCP | GZIP | public khi enabled |
| 2211 | TCP | NIO frame | public khi enabled |
| 2221 | TCP | SOAP direct compatibility nếu client yêu cầu | public |
| 2230 | TCP | REST direct compatibility nếu client yêu cầu | public |
| 2240 | TCP | gRPC plaintext | public |
| 1099,1098 | TCP | RMI registry + fixed object port | public khi enabled |
| 22 | TCP | SSH | không public; SSM hoặc admin IP duy nhất |
| 5432 | TCP | PostgreSQL | **không mở** |

Nếu client bắt buộc URL/cổng đúng như đề, Caddy không thay thế direct port 2221/2230; có thể phục vụ HTTP trực tiếp ở các cổng này và dùng 443 cho website.

### F6. Deploy, backup và rollback

- Docker images multi-stage, pinned digest, build `linux/arm64` cho T4g.
- Compose volumes explicit; secrets trong root-readable env/SSM Parameter Store, không commit.
- systemd tự khởi động Compose; healthcheck và restart policy có backoff.
- Deploy theo version tag; migration forward-compatible; giữ image trước để rollback app.
- Nightly `pg_dump` nén, giữ 7 bản local và tùy budget đẩy S3; hàng tuần tải một backup ra ngoài account.
- Mỗi tháng restore vào temporary DB và kiểm tra counts/user/attempt.
- Trước khi Free plan hết hạn: export DB, question manifests, WSDL/proto/contracts và secrets rotation plan.

### F7. Quan sát vận hành

- Dashboard: active attempts, verdict/error rate theo protocol, open connections, timeout, DB pool, heap/RSS, CPU/credit, disk.
- Alarm: app unhealthy 2 phút, disk > 80%, RAM > 85%, DB backup fail, error rate > 2%, CPU credit thấp/surplus charged.
- Log correlation bằng `attemptId/requestId`, không bằng token plain text.
- Retention event chi tiết 14–30 ngày; aggregate dài hơn. Giới hạn log để tránh hết EBS khi bị flood.

---

## G. Thi thử

### G1. Mô hình

- `exam_template`: tên, duration, visibility, scoring policy.
- Item có thể là question cố định hoặc rule chọn ngẫu nhiên theo protocol/level/tag.
- Khi bắt đầu, snapshot danh sách `questionVersionId`; thay đổi ngân hàng sau đó không ảnh hưởng bài thi đang chạy.
- Mỗi item cấp runtime qCode riêng, nhưng liên kết chung `examSessionId`.
- Timer do server quyết định; UI timer chỉ để hiển thị.
- Khi hết giờ, scheduler chuyển session `FINISHED`, attempt chưa xong thành `EXAM_TIMEOUT`.

### G2. Không lộ đáp án

- API người dùng không trả seed/input snapshot/expected/comparator config.
- Trong thời gian thi chỉ hiển thị trạng thái tối thiểu theo policy.
- Admin route tách role, audit mọi lần xem diagnostic.
- Runtime qCode hết hiệu lực ngay khi item/exam hết giờ.

### G3. Sinh đề

- Thủ công: chọn question version cụ thể.
- Ngẫu nhiên: `n` câu theo protocol family/type/level/tag, không lặp alias.
- Validate đủ pool trước khi publish template; lưu seed chọn đề để tái hiện.
- Điểm theo item hoặc weight; verdict sau deadline không tính.

---

## H. Rủi ro và phương án

| Rủi ro | Mức | Giảm thiểu |
|---|---|---|
| Thiếu WSDL/proto/RMI artifact | Trung bình | kế thừa theo A7, tạo contract versioned và generated client test; không cần chờ artifact gốc |
| Đưa tính năng ra dùng trước khi đủ contract/test | Rất cao | quality gate bắt buộc; report coverage minh bạch theo từng alias |
| Java deserialization từ Internet | Rất cao | allow-list `ObjectInputFilter`, size/depth caps, class artifact chính chủ |
| TCP raw framing không rõ | Cao | compatibility parser + golden client + max/idle rule được ghi trong đề |
| Lẫn phiên khi concurrent | Cao | runtime qCode/requestId one-time, DB transition lock, race tests |
| UDP loss/duplicate/reorder | Cao | idempotent phase 1 window, requestId TTL, duplicate submit guard |
| RMI random export port bị firewall chặn | Cao | fixed registry/object ports, `java.rmi.server.hostname` public host |
| T4g 2 GiB thiếu RAM | Trung bình-cao | memory budget, load test small/medium, one-command resize |
| CPU burst phát sinh phí | Trung bình | Standard mode/alarm/surplus metric, rate limit và benchmark |
| Plain protocols bị nghe lén/abuse | Trung bình-cao | short-lived token, no passwords, rate limit, optional IP allow-list cho lớp thi |
| Câu hỏi mâu thuẫn/tie-break thiếu | Cao | `NEEDS_QUESTION_DECISION`, đưa test minh họa để người dùng chọn, sau đó khóa bằng regression test |
| Free AWS plan hết hạn đóng account | Cao | budget alerts, weekly off-account backup, exit plan |

---

## I. Ma trận truy vết đầy đủ 239 đề

Danh sách này là coverage baseline. Một test tự động sau này phải so alias trong DB/manifest với danh sách nguồn; alias thiếu hoặc dư làm build fail.

- **GRPC_CHARACTER (3):** Q2121, Q2122, Q2123
- **GRPC_DATA (3):** Q2111, Q2112, Q2113
- **GRPC_OBJECT (3):** Q2131, Q2132, Q2133
- **MIXED (3):** JNP-953, JNP-954, JNP-963
- **REST_CHARACTER (6):** Q2021, Q2022, Q2151, Q2152, Q2153, Q2154
- **REST_DATA (6):** Q2011, Q2012, Q2141, Q2142, Q2143, Q2144
- **REST_HEADER (7):** Q2051, Q2081, Q2082, Q2181, Q2182, Q2183, Q2184
- **REST_METHOD (7):** Q2041, Q2071, Q2072, Q2171, Q2172, Q2173, Q2174
- **REST_OBJECT (6):** Q2031, Q2032, Q2161, Q2162, Q2163, Q2164
- **REST_PATH (7):** Q2061, Q2091, Q2092, Q2191, Q2192, Q2193, Q2194
- **RMI_BYTE (14):** JNP-1311, JNP-1312, JNP-1313, JNP-1314, JNP-1315, JNP-1316, JNP-1317, JNP-1318, JNP-1319, JNP-1320, Q1711, Q1712, Q1911, Q1912
- **RMI_CHARACTER (14):** JNP-1331, JNP-1332, JNP-1333, JNP-1334, JNP-1335, JNP-1336, JNP-1337, JNP-1338, JNP-1339, JNP-1340, Q1731, Q1732, Q1931, Q1932
- **RMI_DATA (14):** JNP-1321, JNP-1322, JNP-1323, JNP-1324, JNP-1325, JNP-1326, JNP-1327, JNP-1328, JNP-1329, JNP-1330, Q1721, Q1722, Q1921, Q1922
- **RMI_OBJECT (12):** JNP-1002, JNP-1341, JNP-1342, JNP-1343, JNP-1344, JNP-1345, JNP-1346, JNP-1347, Q1741, Q1742, Q1941, Q1942
- **SOAP_CHARACTER (5):** Q2221, Q2222, Q2223, Q2251, Q2252
- **SOAP_DATA (5):** Q2211, Q2212, Q2213, Q2241, Q2242
- **SOAP_OBJECT (5):** Q2231, Q2232, Q2233, Q2261, Q2262
- **TCP_BYTE_RAW (11):** JNP-700, JNP-701, JNP-702, JNP-704, JNP-705, JNP-982, JNP-994, Q1511, Q1512, Q1811, Q1812
- **TCP_CHARACTER (12):** JNP-600, JNP-721, JNP-915, JNP-916, JNP-989, JNP-990, JNP-1447, JNP-1448, Q1531, Q1532, Q1831, Q1832
- **TCP_DATA (11):** JNP-800, JNP-914, JNP-981, JNP-988, JNP-995, JNP-996, JNP-1446, Q1521, Q1522, Q1821, Q1822
- **TCP_GZIP (9):** JNP-1441, JNP-1442, JNP-1443, JNP-1444, JNP-1445, Q1551, Q1552, Q1851, Q1852
- **TCP_NIO (9):** JNP-1451, JNP-1452, JNP-1453, JNP-1454, JNP-1455, Q1561, Q1562, Q1861, Q1862
- **TCP_OBJECT (8):** JNP-917, JNP-918, JNP-983, JNP-1449, Q1541, Q1542, Q1841, Q1842
- **UDP_DATA (13):** JNP-801, JNP-802, JNP-934, JNP-987, JNP-991, JNP-992, JNP-997, JNP-999, JNP-1450, Q1611, Q1612, Q1871, Q1872
- **UDP_OBJECT (7):** JNP-937, JNP-1000, JNP-1001, Q1631, Q1632, Q1891, Q1892
- **UDP_STRING (9):** JNP-803, JNP-935, JNP-936, JNP-993, JNP-998, Q1621, Q1622, Q1881, Q1882
- **WS_CHARACTER (9):** JNP-1421, JNP-1422, JNP-1423, JNP-1424, JNP-1425, JNP-1426, JNP-1427, JNP-1428, JNP-1429
- **WS_DATA (11):** JNP-961, JNP-1411, JNP-1412, JNP-1413, JNP-1414, JNP-1415, JNP-1416, JNP-1417, JNP-1418, JNP-1419, JNP-1420
- **WS_OBJECT (10):** JNP-1431, JNP-1432, JNP-1433, JNP-1434, JNP-1435, JNP-1436, JNP-1437, JNP-1438, JNP-1439, JNP-1440

Tổng các dòng trên: **239**.

---

## J. Nguồn kỹ thuật và giá đã đối chiếu

Các nguồn này hỗ trợ quyết định nền tảng/chi phí; `question/N.md` vẫn là nguồn nghiệp vụ chính:

- [Spring Boot 4.2 System Requirements](https://docs.spring.io/spring-boot/system-requirements.html): Java 17–27, thông tin build/container hiện hành.
- [Oracle Java 21 Virtual Threads](https://docs.oracle.com/en/java/javase/21/core/virtual-threads.html): phù hợp tác vụ blocking I/O, không phải cách tăng tốc CPU-bound.
- [Oracle ObjectInputFilter](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/io/ObjectInputFilter.html): cảnh báo deserialization không tin cậy và cơ chế allow-list/resource limits.
- [Apache CXF JAX-WS Configuration](https://cxf.apache.org/docs/jax-ws-configuration.html): cấu hình endpoint/client JAX-WS.
- [gRPC Java Quickstart](https://grpc.io/docs/languages/java/quickstart/): service từ `.proto` và generated Java stubs.
- [AWS EC2 Free Tier usage](https://docs.aws.amazon.com/AWSEC2/latest/UserGuide/ec2-free-tier-usage.html): instance eligible, $100 credit và thời hạn hiện hành.
- [AWS Free Tier plans](https://docs.aws.amazon.com/awsaccountbilling/latest/aboutv2/free-tier-plans.html): hành vi Free/Paid plan và rủi ro hết thời hạn/credit.
- [AWS VPC public IPv4 pricing](https://aws.amazon.com/vpc/pricing/): $0,005/IP/giờ tại thời điểm khảo sát.
- [AWS T4g instances](https://aws.amazon.com/ec2/instance-types/t4/): vCPU/RAM/baseline và trial hiện hành.
- [AWS burstable instance concepts](https://docs.aws.amazon.com/AWSEC2/latest/UserGuide/burstable-credits-baseline-concepts.html): CPU credit, Standard/Unlimited và surplus charge.

---

## K. Các quyết định nội dung câu hỏi dành cho người dùng

Không cần người dùng phê duyệt các quyết định hệ thống như framework, schema, port, AWS region, timeout implementation, bảo mật hay cách sinh WSDL/`.proto`/RMI JAR. Codex tự quyết định, kiểm thử và chịu trách nhiệm ghi lại các quyết định đó.

Chỉ những vấn đề làm thay đổi đáp án đúng mới được đưa cho người dùng. Mỗi lần escalation phải là một “decision packet” ngắn gồm: alias, nguyên văn hai dữ kiện mâu thuẫn, 2–3 cách hiểu, input minh họa, output tương ứng và phương án Codex khuyến nghị.

Hàng đợi quyết định nội dung hiện biết:

1. **Q2192:** input mẫu không có record đúng `type` nhưng vẫn đưa ra output.
2. **JNP-1428:** ví dụ đếm nguyên âm của `banana` mâu thuẫn với quy tắc.
3. **JNP-1317:** ý nghĩa “vị trí của K” trong output chưa rõ.
4. **JNP-934/JNP-1331:** hướng dịch Caesar và quy tắc wrap alphabet chưa đồng nhất.
5. **Các đề `round2`:** cần thống nhất `HALF_UP` hay quy tắc khác nếu ví dụ/golden data cho kết quả khác.
6. **Các bài graph/topo/knapsack nhiều nghiệm:** quyết định chấp nhận mọi nghiệm tối ưu hay bắt buộc một tie-break cụ thể khi đề không nói rõ.

Khi kế hoạch được người dùng phê duyệt để bắt đầu triển khai, các câu đang `NEEDS_QUESTION_DECISION` không chặn công việc hệ thống hoặc các câu khác. Codex tiếp tục triển khai phần độc lập và gom các decision packet để người dùng xử lý theo đợt.
