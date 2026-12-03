# Lộ trình triển khai

Dự án được chia thành 8 phase lớn. Mỗi phase dự kiến 5–10 commit tùy khối lượng; không tách commit chỉ để đạt số lượng.

## Phase 1 — Nền tảng chạy được

- Repository hygiene và Maven Wrapper.
- Spring Boot skeleton, cấu hình môi trường và health API.
- PostgreSQL schema nền tảng, domain enums và migration.
- Docker Compose, image production và CI.
- Quality gate: build/test thành công, ứng dụng khởi động, migration chạy trên PostgreSQL sạch, healthcheck đạt.

## Phase 2 — Identity, catalog và attempt core

Trạng thái: hoàn thành.

- Tài khoản, đăng nhập, RBAC.
- Import ngân hàng đề từ đường dẫn bên ngoài repository.
- Catalog/search/detail.
- Attempt token, state machine, event log và cleanup.
- Quality gate: importer nhận đủ 239 đề từ ngân hàng local; runtime token được claim nguyên tử một lần; expiry cleanup và audit events có kiểm thử.

## Phase 3 — TCP/UDP text và typed adapters

Trạng thái: hoàn thành.

- TCP Byte Raw, Data, Character.
- UDP Data và String.
- Reference clients và negative clients.
- Vertical slice đầu tiên Q1511.
- Quality gate: reference client của năm profile đại diện hoàn tất wire flow; 5.000 deterministic seeds, malformed/replay/duplicate và 50 TCP client song song được kiểm thử; PostgreSQL CI kiểm tra optimistic terminal transition.

## Phase 4 — Java object, GZIP, NIO, RMI và SOAP

Trạng thái: hoàn thành.

- TCP/UDP Object với deserialization allow-list.
- TCP GZIP và framed NIO.
- RMI services, contract JAR và fixed ports.
- SOAP/WS endpoints và generated WSDL clients.
- Quality gate: contract JAR sinh từ source of truth; Object allow-list, GZIP lifecycle,
  fragmented NIO frames, RMI registry/stub và SOAP client tạo từ WSDL đều có compatibility tests.

## Phase 5 — REST, gRPC và MIXED workflows

Trạng thái: hoàn thành.

- REST Data/Character/Object/Method/Header/Path.
- gRPC generic và typed services.
- RMI+UDP, RMI+TCP, SOAP+UDP orchestration.
- Quality gate: method/path/header/message semantics, generated protobuf clients và
  SOAP client tạo từ WSDL, exact-route stateless REST security và multi-protocol
  correlation/replay boundaries được kiểm thử.

## Phase 6 — Coverage đủ 239 đề

Trạng thái: hoàn thành.

Phase này được chia thành ba mốc lớn để mỗi mốc vẫn có quality gate và lịch sử commit
độc lập, nhưng không làm tăng số phase cấp cao của dự án.

### Phase 6A — Engine, manifest và public contracts

Trạng thái: hoàn thành.

- Declarative handler, comparator, seed mixer và các oracle số học/text/crypto/graph.
- Coverage manifest riêng tư, bootstrap, audit và runtime loading theo checksum.
- Mở rộng các handler đại diện cho nhóm TCP/UDP cốt lõi.
- Đủ public service families cho RMI Data/Character/Object và SOAP Character/Object.
- Quality gate: deterministic/property/reference tests; RMI registry/stub và SOAP client
  được tạo trực tiếp từ WSDL; contract artifact không chứa ngân hàng đề.

### Phase 6B — Bộ alias hiện đại `Q*`

Trạng thái: hoàn thành.

- Đủ generator/validator cho 115 alias hiện đại theo từng protocol family.
- Deterministic/reference tests trên 300 seed cho mỗi grouped handler.
- Compatibility tests cho RMI stub, SOAP/WSDL, REST HTTP semantics và gRPC/proto.
- Audit chống alias thiếu/trùng và kiểm tra contract artifact không chứa ngân hàng đề.

### Phase 6C — Bộ alias tương thích `JNP-*`

Trạng thái: hoàn thành.

- Đã hoàn thiện mapping theo 17 protocol family và thêm profile tương thích cho toàn bộ alias.
- Các câu object tái sử dụng public artifact tương đương; model từ ngân hàng riêng không được
  sao chép vào repository hoặc contract artifact.
- DataService dùng chung SOAP/WS hỗ trợ cả danh sách số nguyên và dữ liệu số thực.
- Quality gate cuối Phase 6: mọi alias đạt `SUPPORTED`, đủ
  property/reference/mutant/concurrency tests.

## Phase 7 — Website, admin và thi thử

Trạng thái: hoàn thành.

- UI catalog, progress, history và live result polling.
- Admin preview/version/publish.
- Exam templates, timer, scoring và review policy.
- Quality gate: website shell public nhưng API phiên/admin vẫn có RBAC + CSRF; CSP và
  sanitizer bảo vệ statement HTML; qCode rõ chỉ tồn tại trong phiên trình duyệt ngay sau
  khi tạo; Maven verification thành công.

## Phase 8 — Hardening và AWS production

Trạng thái: đang triển khai.

- Checkpoint access-control đã hoàn thành: toàn bộ catalog nằm sau đăng nhập; tài khoản mới
  chờ admin duyệt; khóa tài khoản làm mất quyền của session cũ; audit review, no-store,
  cookie `HttpOnly`/`SameSite=Strict` và HTTPS-ready config đã được kiểm thử.

- Rate limits, observability, backup/restore và incident behavior.
- Load/soak gate 5–10 người dùng; 50–100 là stress test tùy chọn theo phạm vi vận hành mới.
- Docker production, Caddy, EC2, budget alarms và runbook.
- Quality gate: đạt SLO, restore drill thành công và deploy/rollback có kiểm chứng.

