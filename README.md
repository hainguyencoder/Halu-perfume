# HALU Perfume – Website bán nước hoa

Dự án cá nhân, chạy trên máy (localhost). Thiết kế UML nằm ở `../sodo/dacn (2).drawio`.

| Phần | Công nghệ | Cổng |
|---|---|---|
| backend | Spring Boot 4.1.2, JDK 21, Maven wrapper | 8080 |
| frontend | ReactJS 19 + Vite | 3000 |
| CSDL | MySQL 8 (`halu_perfume`) | 3306 |

## Mô hình MVC trong dự án

- **M – Model**: `backend/.../model/entity` (lớp thực thể = bảng MySQL), `model/enums`, `repository` (đọc, ghi CSDL).
- **V – View**: toàn bộ `frontend/` (React). Backend không tạo giao diện, chỉ trả JSON.
- **C – Controller**: `backend/.../controller` nhận yêu cầu từ frontend, gọi `service`, trả kết quả.

`service` nằm giữa Controller và Model, chứa toàn bộ quy tắc nghiệp vụ (giữ hàng, tính tiền, đổi trạng thái…).

```
halu-perfume-web/
├── backend/                         Spring Boot
│   ├── pom.xml, mvnw, mvnw.cmd
│   └── src/main/
│       ├── java/com/halu/perfume/
│       │   ├── HaluBackendApplication.java   chạy ứng dụng
│       │   ├── controller/          C  – REST API
│       │   ├── model/entity/        M  – 21 lớp thực thể
│       │   ├── model/enums/         M  – kiểu liệt kê
│       │   ├── repository/          M  – truy cập dữ liệu (JPA)
│       │   ├── service/             nghiệp vụ
│       │   ├── dto/request|response dữ liệu vào / ra API
│       │   ├── config/              cấu hình (bảo mật, CORS…)
│       │   ├── security/            đăng nhập bằng JWT
│       │   ├── integration/         VNPay, MoMo, VietQR, GHN, mail, lưu file
│       │   ├── scheduler/           hủy đơn quá hạn giữ hàng
│       │   └── exception/           xử lý lỗi chung
│       └── resources/
│           ├── application.properties                 cấu hình chung
│           └── application-local.properties.example   mẫu cấu hình bí mật
└── frontend/                        React (View)
    ├── vite.config.js               cổng 3000, chuyển /api sang 8080
    └── src/
        ├── main.jsx, routes/        khởi động, khai báo đường dẫn
        ├── layouts/                 khung trang khách hàng / quản trị
        ├── pages/khach-hang/        các trang của khách
        ├── pages/quan-tri/          các trang quản trị
        ├── components/              thành phần dùng chung
        ├── api/axiosClient.js       gọi backend, tự gắn token
        ├── store/                   trạng thái đăng nhập, giỏ hàng
        ├── utils/, assets/
```

Mỗi package backend có file `package-info.java` ghi rõ vai trò.

## Chạy dự án trên máy

### Cần cài sẵn

| Phần mềm | Phiên bản | Ghi chú |
|---|---|---|
| JDK | 21 | Không cần cài Maven: dự án có sẵn `mvnw.cmd` |
| Node.js | LTS 22 trở lên (kèm npm) | |
| MySQL Server | 8.x, chạy ở `localhost:3306` | Không cần tự tạo CSDL, backend tự tạo `halu_perfume` |

### Lần đầu (làm một lần)

1. **Bật MySQL** (dịch vụ `MySQL80` trong Services của Windows, hoặc mở MySQL Workbench thấy kết nối được là được).
2. **Tạo file cấu hình bí mật** (bỏ qua nếu đã có `application-local.properties`):
   ```
   copy backend\src\main\resources\application-local.properties.example backend\src\main\resources\application-local.properties
   ```
   Mở file vừa tạo, điền **tối thiểu**:

   | Dòng | Điền gì |
   |---|---|
   | `spring.datasource.username` / `password` | tài khoản MySQL (thường là `root` / mật khẩu của bạn) |
   | `app.jwt.secret` | chuỗi bất kỳ **dài ít nhất 32 ký tự** (thiếu thì backend không chạy) |
   | `app.admin.email` / `app.admin.password` | tài khoản **chủ cửa hàng** tự tạo ở lần chạy đầu (mật khẩu ≥ 8 ký tự) |

   Tùy chọn: `app.bank.*` (mã BIN ngân hàng, số tài khoản, tên chủ tài khoản) để đơn chuyển khoản hiện mã QR.
   Để trống thì vẫn đặt được đơn chuyển khoản, chỉ là không có QR. Các dòng Gmail, VNPay, MoMo, GHN chưa cần (làm ở lát sau).
   File này đã nằm trong `.gitignore`, không bị đưa lên GitHub.
3. **Cài thư viện frontend**:
   ```
   cd frontend
   npm install
   ```

### Mỗi lần chạy: mở 2 cửa sổ terminal

**Terminal 1 – backend** (cổng 8080):
```
cd backend
.\mvnw.cmd spring-boot:run
```
Chờ tới dòng `Started HaluBackendApplication`. Lần đầu mất vài phút để tải thư viện.
(Dùng `cmd` thì gõ `mvnw.cmd spring-boot:run`; dùng Git Bash thì `./mvnw spring-boot:run`.)

**Terminal 2 – frontend** (cổng 3000):
```
cd frontend
npm run dev
```

Mở **http://localhost:3000**. Frontend tự chuyển `/api` và `/uploads` sang backend, nên **phải bật backend trước**.

Dừng: bấm `Ctrl + C` ở từng terminal.

### Đăng nhập

| Ai | Cách vào |
|---|---|
| Chủ cửa hàng | `/dang-nhap` bằng `app.admin.email` / `app.admin.password`, rồi vào **http://localhost:3000/quan-tri**. Tài khoản chỉ được tạo khi CSDL chưa có chủ cửa hàng; đổi 2 dòng này sau đó không có tác dụng. |
| Khách hàng | tự đăng ký ở `/dang-ky` |
| Nhân viên bán hàng / kho | chưa có màn hình tạo tài khoản (làm ở lát 11); chủ cửa hàng làm được mọi việc của nhân viên |

### Thử một vòng mua bán

1. Quản trị → **Danh mục**, **Thương hiệu**: tạo ít nhất một cái mỗi loại.
2. Quản trị → **Sản phẩm** → thêm sản phẩm kèm biến thể (dung tích, SKU, giá) và ảnh.
3. Quản trị → **Tồn kho** → phiếu **nhập kho** cho biến thể. Biến thể mới có tồn 0 nên khách thấy "Hết hàng" cho tới khi nhập kho.
4. Đăng xuất, đăng ký tài khoản khách → thêm vào giỏ → **Đặt hàng** (COD hoặc chuyển khoản) → xem đơn ở **Đơn hàng của tôi**.
5. Đăng nhập lại chủ cửa hàng → **Đơn hàng**: xác nhận → bắt đầu đóng gói → nhập vận đơn → đã bàn giao → đã giao.
6. **Đối soát**: đơn chuyển khoản thì nhập số tiền đã nhận để xác nhận đơn; đơn COD đã giao thì đối soát tiền thu hộ.

Lưu ý: đơn chuyển khoản chưa được đối soát sẽ **tự hủy sau 30 phút** (`app.order.hold-minutes`) và nhả hàng.

### Các trang chính

| Khách hàng | Quản trị (`/quan-tri/...`) |
|---|---|
| `/` trang chủ · `/san-pham` tìm, lọc · `/san-pham/:slug` chi tiết | `/quan-tri` tổng quan, cảnh báo |
| `/gio-hang` · `/yeu-thich` · `/dat-hang` | `don-hang` · `don-hang/moi` (đơn tại quầy) · `doi-soat` |
| `/don-hang` đơn của tôi · `/don-hang/:maDon` chi tiết, QR | `san-pham` · `danh-muc` · `thuong-hieu` · `ma-giam-gia` |
| `/tai-khoan` · `/tai-khoan/dia-chi` · `/dang-nhap` · `/dang-ky` | `kho` · `kho/lich-su` |

### Lỗi thường gặp

| Hiện tượng | Cách xử lý |
|---|---|
| Backend báo `Access denied for user 'root'` | sai mật khẩu MySQL trong `application-local.properties` |
| Backend báo `Communications link failure` | MySQL chưa bật |
| Backend báo `app.jwt.secret phải dài ít nhất 32 ký tự` | điền `app.jwt.secret` đủ dài |
| `Port 8080 was already in use` | backend cũ còn chạy: tắt terminal cũ, hoặc `netstat -ano \| findstr :8080` rồi `taskkill /PID <số> /F` |
| `npm.ps1 cannot be loaded because running scripts is disabled` | PowerShell đang chặn script: gõ `npm.cmd run dev`, hoặc chạy một lần `Set-ExecutionPolicy -Scope CurrentUser RemoteSigned` (chọn `Y`) |
| Trang web báo lỗi mạng, không tải được sản phẩm | backend chưa chạy hoặc chưa khởi động xong |
| Log có dòng `Chưa có tài khoản chủ cửa hàng` | điền `app.admin.email` và `app.admin.password` (≥ 8 ký tự) rồi chạy lại |

### Mẹo khi phát triển

- Thử nhanh việc tự hủy đơn quá hạn (hạn 1 phút, quét mỗi 15 giây):
  ```
  .\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--app.order.hold-minutes=1 --app.order.quet-qua-han-ms=15000"
  ```
- Kiểm tra code biên dịch được: `cd backend` → `.\mvnw.cmd -q -DskipTests compile` ; `cd frontend` → `npm run build`.
- Bảng trong MySQL do backend tự tạo / thêm cột (`ddl-auto=update`). Riêng khi thêm giá trị mới vào enum đang lưu thành cột `enum(...)`
  thì phải `ALTER TABLE` bằng tay (xem mục Quyết định trong `THIET-KE.md`).
- Thiết kế, tiến độ từng lát và quy ước code: xem `THIET-KE.md`.

### Nguồn thiết kế giao diện

Giao diện trang khách dựa trên mẫu Figma Community **"Local Face | Perfume store web UI"**
(https://www.figma.com/design/XxfycvLKULAcHYyfYDXcyR), đã đổi tên, logo, chữ sang tiếng Việt. Xem giấy phép trên trang Community
của mẫu trước khi đưa web lên mạng. Font: Be Vietnam Pro, Fraunces, Playfair Display (Google Fonts, giấy phép OFL).
Ảnh trang trí ở trang chủ (`frontend/src/assets/trang-chu/`: hero, lời chào, giá trị, khối gợi ý, ảnh minh họa bộ sưu tập),
ảnh ở trang Giới thiệu, Dịch vụ
và ảnh ghép đầu trang Tin tức (`frontend/src/assets/gioi-thieu/`, `dich-vu/`, `tin-tuc/`)
lấy từ chính mẫu Figma này – cũng cần xem giấy phép trước khi đưa lên mạng (hoặc thay bằng ảnh của cửa hàng).
