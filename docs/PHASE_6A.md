# Phase 6A — Engine, manifest và public contracts

Phase 6A tạo nền tảng để triển khai coverage theo từng nhóm alias mà không đưa nội
dung ngân hàng đề vào source code hoặc Git.

## Thành phần đã chốt

- Handler khai báo gồm generator, answer comparator và seed mixer xác định.
- Oracle thuần cho số học, text, crypto và graph; có reference/property tests.
- Coverage manifest có checksum, implementation key và tham số generator. Runtime chỉ
  load entry hợp lệ và auditor phát hiện thiếu, thừa hoặc stale checksum.
- Bootstrapper chỉ ghi metadata kỹ thuật; không sao chép statement hay expected answer.
- RMI public contracts: Byte, Data, Character, Object và MIXED.
- SOAP/WSDL public contracts: Data, Character, Object và MIXED.

`CharacterService` và `ObjectService` dùng một endpoint cho cả protocol hiện đại và
protocol WS tương thích. Judge chọn attempt theo tập protocol hợp lệ từ dữ liệu bền
vững trong PostgreSQL; adapter không lưu qCode hoặc protocol trong cache tiến trình.

## Payload profile nội bộ

Các prefix sau chỉ là contract giữa handler và transport adapter, không xuất hiện trong
WSDL phía client:

- Character: `STRING:`, `STRING_ARRAY:`, `CHAR_ARRAY:`.
- Object: `PRODUCT_Y:`, `CUSTOMERS:`.
- RMI typed data: `INT:`, `INT_ARRAY:`, `DOUBLE_ARRAY:`, `STRING:`.
- RMI object: `TICKET_SLA:`, `ORDER_TOTAL:`.

Codec từ chối kiểu không hỗ trợ, số không hữu hạn, phần tử null và separator dành riêng.
XML parser tắt DTD/external entities; mọi request vẫn chịu payload cap của network config.

## Quality gate

Chạy:

```powershell
./mvnw.cmd verify
```

Gate bao gồm unit/property/reference tests, generated WSDL client compatibility, RMI
registry/stub compatibility, application context, database tests khi Docker khả dụng và
kiểm tra artifact contracts. `question/` phải tiếp tục không có entry nào trong Git.
