# Phase 7 — Website, admin và thi thử

Phase 7 bổ sung một website responsive phục vụ trực tiếp từ Spring Boot, không thêm
Node.js runtime hoặc frontend build container.

## Student experience

- Đăng ký, đăng nhập và đăng xuất bằng session/CSRF hiện có.
- Catalog có tìm kiếm, lọc protocol/level và phân trang.
- Trang chi tiết hiển thị statement HTML đã lọc thuộc tính nguy hiểm.
- Tạo qCode, sao chép một lần và theo dõi state/verdict bằng polling.
- Lịch sử attempt phân trang, luôn giới hạn theo user hiện tại.

qCode rõ không được ghi vào database, API lịch sử hay local storage. `sessionStorage` chỉ
giữ qCode trong tab đã tạo phiên; khi mất dữ liệu trình duyệt, qCode không thể khôi phục.

## Admin workflow

Namespace `/api/v1/admin/**` tiếp tục yêu cầu role `ADMIN`.

- Liệt kê và preview mọi version của một alias.
- Tạo draft bất biến với checksum SHA-256.
- Publish bằng transaction đổi `current_version_id`; attempt cũ vẫn trỏ tới version cũ.
- Tạo template thi thử từ danh sách alias đang được publish.

## Mock exams

Migration `V3__create_exam_schema.sql` thêm template, question snapshot, session và item.
Session sử dụng deadline phía server, tự chuyển `EXPIRED`, liên kết mỗi câu với tối đa một
attempt và tính điểm từ verdict `ACCEPTED`. Review policy hỗ trợ `AFTER_FINISH`,
`AFTER_DEADLINE` và `NONE`.

## Visual system và accessibility

Giao diện dùng hướng “bàn thực hành mạng”: nền lưới lab sáng, xanh tín hiệu, cam packet,
typography dữ liệu monospace và dải packet route thể hiện đúng lifecycle client → protocol
→ judge. Website có skip link, keyboard focus rõ, responsive navigation và tắt animation
khi hệ điều hành yêu cầu reduced motion.

HTTP layer áp dụng CSP chỉ cho script/style cùng origin, chặn object/frame/base bên ngoài;
statement sanitizer loại script, form, event handler, inline style và URL nguy hiểm.

## Quality gate

- `node --check` thành công cho JavaScript SPA.
- Maven verification: 134 test, 0 failure/error.
- 2 test PostgreSQL/Testcontainers được chạy trên GitHub CI do local không có Docker daemon.
