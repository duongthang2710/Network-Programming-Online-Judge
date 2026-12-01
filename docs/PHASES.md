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

Trạng thái: đang triển khai.

- Generator, validator, comparator và codec dùng chung.
- Implement toàn bộ question manifests/handlers.
- Decision packets cho mâu thuẫn nội dung câu hỏi.
- Quality gate: mọi alias đạt `SUPPORTED`, đủ property/reference/mutant/concurrency tests.

## Phase 7 — Website, admin và thi thử

- UI catalog, progress, history và live result polling.
- Admin preview/version/publish.
- Exam templates, timer, scoring và review policy.
- Quality gate: luồng người dùng/admin/exam end-to-end, không lộ đáp án.

## Phase 8 — Hardening và AWS production

- Rate limits, observability, backup/restore và incident behavior.
- Load/soak test 50–100 người dùng.
- Docker production, Caddy, EC2, budget alarms và runbook.
- Quality gate: đạt SLO, restore drill thành công và deploy/rollback có kiểm chứng.

