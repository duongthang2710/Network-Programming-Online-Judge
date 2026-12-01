# Phase 6B — Bộ alias hiện đại Q*

Phase 6B hoàn thiện runtime handler cho toàn bộ 115 alias hiện đại mà không đưa statement,
sample hay expected answer của ngân hàng riêng tư vào repository.

## Phạm vi đã hoàn thành

- 52 alias TCP/UDP/RMI, gồm object contracts tương thích `Student` và `PricedProduct`.
- 14 alias SOAP và các operation Data/Character/Object được công bố qua WSDL.
- 33 alias REST Data/Character/Object/Method/Header/Path.
- 16 alias gRPC, gồm generic service và typed oneof cho risk batch, telemetry, text batch,
  shipping quote và enrollment.
- Registry hỗ trợ grouped family handlers để tránh tạo một lớp boilerplate cho mỗi alias.

## Quality gate

- Audit tĩnh chứng minh đúng 115 alias, không trùng và không thiếu.
- Mỗi grouped handler được chạy deterministic/reference test trên 300 seed cho mỗi alias.
- REST contracts được kiểm thử ở cả JSON body, method, header, ETag và path semantics.
- RMI registry/stub, SOAP client sinh từ WSDL và gRPC client sinh từ proto được kiểm thử
  qua listener thật.
- Contract JAR chỉ chứa package công khai; `question/` và coverage manifest không nằm trong
  Git, image hoặc artifact.

Phase tiếp theo là 6C: hoàn thiện bộ alias tương thích `JNP-*` và quality gate cuối cho đủ
239 đề.
