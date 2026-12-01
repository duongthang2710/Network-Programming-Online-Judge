# Phase 6C — Legacy JNP compatibility

Phase 6C đưa toàn bộ 124 alias `JNP-*` vào runtime mà không đưa ngân hàng đề riêng tư
vào source tree hoặc artifact phát hành.

## Phạm vi

- 3 handler MIXED đã có từ các phase trước.
- 46 handler TCP/UDP không dùng object.
- 30 handler RMI Byte/Data/Character.
- 20 handler WS Data/Character.
- 25 handler object trên TCP, UDP, RMI và WS.

Tổng cộng: 124 alias trên 17 protocol family.

Các handler được nhóm theo family thay vì tạo một Spring component cho từng alias. Cách này
giữ registry nhỏ, vẫn bảo toàn seed riêng theo alias và cho phép quality gate phát hiện alias
trùng hoặc sai protocol.

## Chính sách artifact

Ngân hàng câu hỏi chỉ được dùng làm đầu vào kiểm tra cục bộ và tiếp tục nằm ngoài Git.
Các câu object tái sử dụng các public artifact tương đương đã phát hành trong contract JAR:

- TCP: `Product`, `Student`.
- UDP: `Employee`, `PricedProduct`.
- RMI: `TicketSla`, `OrderTotal`.
- WS/SOAP: `ProductY`, `Customer`.

Nhờ đó client có thể lấy artifact công khai từ project, còn nội dung/model riêng của ngân hàng
không bị sao chép vào repository.

## Quality gate

`LegacyJnpCoverageTest` khóa các điều kiện sau:

- đúng 124 alias duy nhất;
- mọi alias có định dạng `JNP-<number>`;
- đúng số lượng handler trên từng protocol;
- family catalog từ chối alias trùng;
- mỗi profile sinh challenge xác định và chấp nhận reference answer.

Quality gate local đã chạy toàn bộ Maven verification: 128 test thành công; 2 test
PostgreSQL/Testcontainers được CI thực thi vì môi trường local không có Docker daemon.
