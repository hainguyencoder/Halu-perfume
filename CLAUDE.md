# HALU Perfume – hướng dẫn cho Claude

- **Đọc `THIET-KE.md` trước khi làm bất cứ việc gì.** File đó có đủ thiết kế (sơ đồ lớp, trạng thái, trình tự bằng Mermaid),
  quy ước code, kế hoạch lát cắt (mục 6–7) và tiến độ (mục 8). Không cần đọc lại toàn bộ code base.
- Mỗi session làm **một lát cắt**. Nếu người dùng không nói lát nào, làm lát đầu tiên chưa đánh dấu ở mục 8.
- Làm xong lát: chạy kiểm tra (`backend`: `mvnw.cmd -q -DskipTests compile` hoặc chạy thử; `frontend`: `npm run build`),
  rồi **cập nhật mục 8 của `THIET-KE.md`** (đánh dấu lát, thêm API vào bảng, ghi quyết định lệch thiết kế).
- Lát giao diện (UI-0 … UI-6): đọc **mục 10 của `THIET-KE.md`** (Figma, ảnh trong `design/figma/`, bộ màu / font, frame ↔ trang); đánh dấu ở "Tiến độ UI" của mục 10.
- Đổi thiết kế khi code (thêm thuộc tính, đổi tên API…) thì sửa luôn sơ đồ trong `THIET-KE.md`.
- Không ghi mật khẩu hay khóa bí mật vào code, tài liệu hay git; chúng nằm trong
  `backend/src/main/resources/application-local.properties` (đã gitignore).
- Người dùng muốn được giải thích theo nghiệp vụ, bằng tiếng Việt, không giải thích dài về cách code khi không được hỏi.
