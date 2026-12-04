# HALU Perfume – Thiết kế để code

> **Session mới: đọc file này là đủ để làm tiếp, không cần đọc lại toàn bộ code.**
> Mỗi luồng (lát cắt) làm trong 1 session. Xem **mục 6** để biết lát nào tiếp theo, **mục 8** để biết đã làm tới đâu.
> Làm xong một lát thì **cập nhật mục 8** (đánh dấu, ghi API đã có, quyết định mới) trước khi kết thúc session.

Thiết kế gốc đầy đủ (Use Case, hoạt động, cộng tác, thành phần, triển khai): `../sodo/dacn (2).drawio`.
File này chép lại phần cần cho việc code: **sơ đồ lớp, trạng thái, trình tự** (Mermaid).

## 1. Bối cảnh dự án

- Website bán nước hoa, dự án cá nhân, **chạy trên máy cá nhân** (localhost), không dùng server, Docker hay Kubernetes.
- Đầy đủ chức năng thương mại điện tử: tìm kiếm, gợi ý mùi hương, yêu thích, giỏ hàng, đặt hàng, 4 cách thanh toán
  (COD, chuyển khoản QR, VNPay), theo dõi / hủy đơn, đổi trả, đánh giá, quản trị sản phẩm, khuyến mãi, người dùng,
  nội dung, tồn kho, giao vận, đối soát, báo cáo.

| Phần | Công nghệ (bản thật trong code) | Cổng | Thư mục |
|---|---|---|---|
| Backend | Spring Boot **4.1.2**, JDK 21, Maven wrapper | 8080 | `backend/` |
| Frontend | React 19 + Vite 8, react-router-dom 7, axios | 3000 (proxy `/api` → 8080) | `frontend/` |
| CSDL | MySQL 8.0 trên máy, CSDL `halu_perfume` (utf8mb4) | 3306 | – |

- Kết nối MySQL đã chạy được (user `root`); thông tin đăng nhập nằm trong
  `backend/src/main/resources/application-local.properties` (**đã gitignore**, không chép mật khẩu vào file khác).
- `spring.jpa.hibernate.ddl-auto=update`: tạo entity xong, chạy backend là bảng tự sinh.
- Chạy: `cd backend && mvnw.cmd spring-boot:run` ; `cd frontend && npm run dev` ; mở http://localhost:3000.
- Sơ đồ drawio còn ghi "Spring Boot 3": bản thật là 4.1.2, **lấy code làm chuẩn về phiên bản**.

### Bảng Use Case (mã được nhắc trong sơ đồ trình tự)

| Tác nhân | Use case |
|---|---|
| Khách hàng | UC01 Tìm kiếm, lọc, xem sản phẩm · UC02 Gợi ý mùi hương · UC03 Yêu thích · UC04 Giỏ hàng · UC05 Theo dõi, hủy đơn · UC06 Yêu cầu đổi trả · UC07 Đánh giá · UC08 Tài khoản, sổ địa chỉ · UC09 Đăng ký, đăng nhập, quên mật khẩu · UC10 Đặt hàng (COD, chuyển khoản QR, mã giảm giá) · UC11 Thanh toán online VNPay («extend» UC10) |
| Chủ cửa hàng (toàn quyền) | UC12 Sản phẩm, danh mục, thương hiệu · UC13 Khuyến mãi · UC14 Người dùng, phân quyền · UC15 Nội dung, quản lý đánh giá (trả lời, ẩn khi vi phạm) · UC16 Báo cáo |
| NV bán hàng | UC17 Xử lý đơn · UC18 Tạo đơn tại quầy, Zalo, Facebook · UC19 Đối soát (chuyển khoản, COD) · UC20 Đổi trả, hoàn tiền |
| NV kho | UC21 Tồn kho · UC22 Đóng gói, giao vận chuyển |
| Hệ thống ngoài | VNPay (UC11, hoàn tiền UC20) · Gmail SMTP (UC09, UC10, thông báo). Giao vận (UC22) làm tay: kho nhập mã vận đơn của đơn vị vận chuyển |

## 2. Quy ước code

**Package backend** `com.halu.perfume` (mô hình MVC, mỗi package có `package-info.java` mô tả):

| Package | Vai trò |
|---|---|
| `controller` | **C** – REST API, nhận / trả JSON, không chứa nghiệp vụ |
| `service` | nghiệp vụ: giữ hàng, tính tiền, đổi trạng thái… (Controller → Service → Repository) |
| `model.entity`, `model.enums` | **M** – lớp thực thể và enum đúng như sơ đồ lớp mục 3 |
| `repository` | **M** – Spring Data JPA, mỗi entity một `XxxRepository` |
| `dto.request`, `dto.response` | dữ liệu vào / ra API; **không trả thẳng entity** |
| `config`, `security` | SecurityConfig, CORS, JWT |
| `integration.payment / mail / storage` | VNPay, VietQR, Gmail, lưu ảnh `uploads/` |
| `scheduler` | tác vụ định kỳ: hủy đơn quá hạn giữ hàng, nhả tồn kho |
| `exception` | `GlobalExceptionHandler` trả lỗi thống nhất |

**Frontend** `frontend/src`: `pages/khach-hang`, `pages/quan-tri`, `layouts`, `components`, `routes/AppRoutes.jsx`,
`api/axiosClient.js` (baseURL `/api`; token đăng nhập nằm trong **cookie HttpOnly `halu_token`** trình duyệt tự gửi – lát 1 nâng cấp bảo mật, không gắn header `Authorization`), `store`, `utils`.

**Quy tắc chung**
- Tên lớp, thuộc tính, phương thức: **tiếng Việt không dấu, camelCase**, đúng như sơ đồ lớp (ví dụ `DonHang.tongTien`). Tên bảng / cột để Hibernate tự đổi sang snake_case.
- API khách: `/api/...` ; API quản trị: `/api/quan-tri/...` (cần vai trò nhân viên hoặc chủ cửa hàng). JSON camelCase.
- Tiền: `long` (VNĐ, không có số lẻ). Thời gian: `LocalDateTime`, múi giờ Asia/Ho_Chi_Minh.
- Vai trò `VaiTro`: `KHACH_HANG`, `CHU_CUA_HANG` (làm được mọi việc của nhân viên), `NV_BAN_HANG`, `NV_KHO`.
- Không để mật khẩu, khóa VNPay trong code hay git; đọc từ `application-local.properties`.
- Spring Boot 4: starter web tên là `spring-boot-starter-webmvc`; Jackson 3 có thể đổi tên package (`tools.jackson...`) – gặp lỗi import thì kiểm tra lại.
- Chạy trên localhost nên VNPay không gọi IPN vào được: khi thử thì bật ngrok (IPN URL khai ở trang merchant VNPay); không có ngrok thì đơn không tự cập nhật (bỏ tra cứu cổng 2026-12-02, lỗi do môi trường sandbox).
- **Chỉ làm chức năng chạy trọn vẹn trên máy cá nhân** (chốt 2026-11-19 sau khi gỡ GHN): không thêm tích hợp cần bên ngoài gọi về / tự chuyển
  trạng thái mà môi trường thử không làm được. Ưu tiên luồng đơn giản, người dùng hiểu được.


## 3. Sơ đồ lớp

Ký hiệu: `*--` thành phần (xóa lớp chứa thì xóa lớp con), `o--` kết tập (gom nhóm lỏng), `--` / `-->` liên kết, `..>` phụ thuộc. Số trong ngoặc kép là bội số. Mã R1–R21 khớp với Bảng ý nghĩa đường nối trong drawio; R22 thêm ở lát 8, R23–R25 (MucDoiTra, đơn đổi hàng) thêm ở lát 9, R26 (biến thể chiết → chai nguồn) thêm ở lát 13, R27 (phiếu nhập → dòng nhập kho) thêm khi bổ sung lát 3 ngày 2026-11-17 (chưa có trong drawio).

YeuThich là **lớp liên kết** của quan hệ nhiều – nhiều NguoiDung – SanPham (R20); Mermaid không vẽ được lớp liên kết nên tách thành 2 liên kết và gắn nhãn `<<association>>`. Khi code: bảng `yeu_thich` có khóa chính ghép (nguoi_dung_id, san_pham_id).
MucGioHang cũng không có id riêng: bảng `muc_gio_hang` có khóa chính ghép (gio_hang_id, bien_the_id).

```mermaid
classDiagram
    direction LR
    class DiaChi {
        -id: long
        -nguoiNhan: String
        -soDienThoai: String
        -tinhThanh: String
        -phuongXa: String
        -diaChiChiTiet: String
        -macDinh: boolean
        +datMacDinh() void
        +boMacDinh() void
        +coMaKhuVuc() boolean
        +chuoiDayDu() String
    }
    class YeuThich {
        -ngayThem: DateTime
    }
    class DanhGia {
        -id: long
        -soSao: int
        -noiDung: String
        -ngayTao: DateTime
        -ngaySua: DateTime
        -dangHien: boolean
        -lyDoAn: LyDoAnDanhGia
        -ngayXuLy: DateTime
        -nguoiXuLy: String
        -traLoi: String
        -ngayTraLoi: DateTime
        -nguoiTraLoi: String
        +sua(soSao, noiDung) void
        +an(lyDo, nguoi) void
        +hienLai(nguoi) void
        +traLoi(noiDung, nguoi) void
        +xoaTraLoi() void
        +tinhTrang() TinhTrang
        +duocTinhDiem() boolean
    }
    class HinhAnh {
        -id: long
        -url: String
        -thuTu: int
        -laAnhChinh: boolean
    }
    class NguoiDung {
        -id: long
        -hoTen: String
        -email: String
        -soDienThoai: String
        -matKhauHash: String
        -vaiTro: VaiTro
        -dangHoatDong: boolean
        -ngayTao: DateTime
        -matKhauDoiLuc: DateTime
        +dangKy(email, matKhau) NguoiDung
        +dangNhap(email, matKhau) String
        +quenMatKhau(email) void
        +doiMatKhau(cu, moi) boolean
        +capNhatThongTin(hoTen, sdt) void
        +khoaTaiKhoan() void
        +moKhoaTaiKhoan() void
        +doiVaiTro(vaiTro) void
    }
    class MaDatLaiMatKhau {
        -id: long
        -maBam: String
        -ngayTao: DateTime
        -hetHan: DateTime
        -daDungLuc: DateTime
        +conDung(luc) boolean
        +danhDauDaDung() void
    }
    class GioHang {
        -id: long
        -ngayCapNhat: DateTime
        +themSanPham(bienThe, sl) void
        +capNhatSoLuong(muc, sl) void
        +xoaMuc(muc) void
        +tinhTamTinh() long
        +datHang(diaChi, phuongThuc, ma) DonHang
    }
    class MucGioHang {
        -soLuong: int
        -ngayThem: DateTime
        +thanhTien() long
        +coTheMua() boolean
    }
    class BienThe {
        -id: long
        -sku: String
        -dungTichMl: int
        -gia: long
        -giaKhuyenMai: Long
        -bienTheNguon: BienThe
        -tonThuc: int
        -dangGiu: int
        -dangBan: boolean
        +conLai() int
        +giaHienTai() long
        +dangKhuyenMai() boolean
        +conHang() boolean
        +coTonKho() boolean
        +giuHang(sl) boolean
        +nhaHang(sl) void
        +xuatKho(sl) void
        +nhapKho(sl) void
        +ghiHong(sl) void
        +dieuChinh(soThucTe) int
    }
    class SanPham {
        -id: long
        -ten: String
        -slug: String
        -moTa: String
        -khauHieu: String
        -nongDo: NongDo
        -gioiTinh: GioiTinh
        -nhomHuong: String
        -huongDau: String
        -huongGiua: String
        -huongCuoi: String
        -hoSoMuiHuong: HoSoMuiHuong
        -muiHuongChinh: List~MuiHuongChinh~
        -dangBan: boolean
        -ngayTao: DateTime
        -tongSoSao: long
        -soDanhGia: int
        -diemDanhGia: double
        +giaThapNhat() long
        +conHang() boolean
        +diemTrungBinh() Double
        +themDiem(soSao) void
        +boDiem(soSao) void
        +an() void
        +hien() void
        +coTonKho() boolean
        +datDanhSachAnh(links) List~String~
        +datKhauHieu(khauHieu) void
        +datThapHuong(dau, giua, cuoi) void
        +datHoSoMuiHuong(hoSo, dsMuiChinh) void
    }
    class ThuongHieu {
        -id: long
        -ten: String
        -quocGia: String
        -logo: String
    }
    class MaGiamGia {
        -id: long
        -ma: String
        -loai: LoaiGiam
        -giaTri: long
        -giamToiDa: long
        -donToiThieu: long
        -ngayBatDau: Date
        -ngayHetHan: Date
        -soLuot: int
        -daDung: int
        +conHieuLuc() boolean
        +tinhGiam(tamTinh) long
        +tangLuotDung() void
        +giamLuotDung() void
        -congKhai: boolean
        +lyDoHetHieuLuc(homNay) String
    }
    class DonHang {
        -id: long
        -maDon: String
        -kenh: KenhBan
        -nguoiNhan: String
        -sdtNhan: String
        -diaChiGiao: String
        -ghiChu: String
        -tamTinh: long
        -phiShip: long
        -giamGia: long
        -tongTien: long
        -trangThai: TrangThaiDon
        -ngayDat: DateTime
        +tinhTongTien() long
        +xacNhan(nhanVien, ghiChu) void
        +huy(lyDo) void
        +taoVanDon(donVi, maVanDon, phiShip) VanDon
        +doiTrangThai(moi, nguoiDoi) void
        +coTheHuy() boolean
        +thoiDiemGiao() DateTime
    }
    class MucDonHang {
        -id: long
        -tenSanPham: String
        -dungTichMl: int
        -donGia: long
        -soLuong: int
        -doiTraDuoc: boolean
        +thanhTien() long
    }
    class BienDongKho {
        -id: long
        -loai: LoaiBienDong
        -soLuong: int
        -tonSau: int
        -maPhieu: String
        -ghiChu: String
        -anh: String
        -nguoiThucHien: String
        -thoiGian: DateTime
    }
    class PhieuNhap {
        -id: long
        -maPhieu: String
        -nhaCungCap: String
        -soChungTu: String
        -ngayChungTu: Date
        -ghiChu: String
        -soDong: int
        -tongSoLuong: int
        -nguoiLap: String
        -thoiGian: DateTime
    }
    class DanhMuc {
        -id: long
        -ten: String
        -slug: String
        -thuTu: int
        -choPhepDoiTra: boolean
    }
    class YeuCauDoiTra {
        -id: long
        -lyDo: String
        -anh: String
        -hinhThuc: HinhThucDT
        -trangThai: TrangThaiDT
        -ketQuaKiemTra: KetQuaKT
        -soTienHoan: long
        -ngayTao: DateTime
        -phanHoi: String
        -nguoiDuyet: String
        -ngayDuyet: DateTime
        -ghiChuKiemTra: String
        -nguoiKiemTra: String
        -ngayKiemTra: DateTime
        -phiShipHoanVe: Long
        -ghiChuHoanTat: String
        -nguoiHoanTat: String
        -ngayHoanTat: DateTime
        -nganHangNhan: String
        -soTaiKhoanNhan: String
        -chuTaiKhoanNhan: String
        -anhQrNhan: String
        +ganTaiKhoanNhan(nganHang, soTk, chuTk, anhQr) void
        +duyet(nhanVien, huongDan) void
        +tuChoi(nhanVien, lyDo) void
        +ghiKetQuaKiemTra(nhanVienKho, ghiChu, phiShipHoanVe) void
        +suaKetQuaKiemTra(ghiChuSua, phiShipMoi) void
        +hoanTat(nhanVien, soTienHoan, donDoi, ghiChu) void
        +buoc() BuocDoiTra
        +giaTriHangTra() long
    }
    class MucDoiTra {
        -id: long
        -soLuong: int
        -soHong: Integer
        +ghiSoHong(soHong) void
        +soNguyenVen() int
    }
    class ThanhToan {
        -id: long
        -phuongThuc: PhuongThuc
        -soTien: long
        -noiDungCK: String
        -maGiaoDich: String
        -thoiGianTT: DateTime
        -soTienHoan: long
        -trangThai: TrangThaiTT
        -hanThanhToan: DateTime
        -thoiGianHoan: DateTime
        -ghiChuHoan: String
        -maThamChieu: String
        -ketQuaCong: String
        +quaHan(luc) boolean
        +conHoanDuoc() long
        +batDauThanhToanOnline(maThamChieu) void
        +xacNhanOnline(maThamChieu, maGiaoDich, luc) void
        +ghiKetQuaCong(ketQua) void
        +xacNhanChuyenKhoan(maGiaoDich) void
        +ghiDaThuHo() void
        +doiSoatCOD(soTienNhan, maChungTu) boolean
        +hoanTien(soTien, ghiChu) void
    }
    class VanDon {
        -id: long
        -maVanDon: String
        -donVi: String
        -phiShip: long
        -tienThuHo: long
        -trangThai: TrangThaiVD
        -ngayTao: DateTime
        -ngayGiao: DateTime
        -ghiChu: String
        +capNhatThongTin(donVi, ma, phiShip) void
        +capNhatTrangThai(tt, ghiChu) void
    }
    class LichSuTrangThaiDon {
        -id: long
        -tuTrangThai: TrangThaiDon
        -denTrangThai: TrangThaiDon
        -nguoiDoi: String
        -ghiChu: String
        -thoiGian: DateTime
    }
    class Banner {
        -id: long
        -tieuDe: String
        -anh: String
        -lienKet: String
        -thuTu: int
        -hienThi: boolean
        +capNhat(tieuDe, lienKet, thuTu, hienThi) void
        +doiAnh(anh) void
        +ganMa(ma) void
        +lyDoAn(homNay) String
    }
    class BaiViet {
        -id: long
        -tieuDe: String
        -slug: String
        -noiDung: String
        -loai: LoaiBaiViet
        -ngayDang: DateTime
        -ngayCapNhat: DateTime
        -hienThi: boolean
        -anhBia: String
        +capNhat(tieuDe, slug, noiDung, loai, hienThi) void
        +doiAnhBia(anhBia) void
    }
    <<association>> YeuThich
    NguoiDung "1" *-- "0..*" DiaChi : R1 có
    NguoiDung "1" *-- "0..1" GioHang : R2 sở hữu
    GioHang "1" *-- "0..*" MucGioHang : R3 chứa
    MucGioHang "0..*" --> "1" BienThe : R4 chọn
    SanPham "1" *-- "1..*" BienThe : R5 có
    SanPham "1" *-- "0..*" HinhAnh : R6 có
    SanPham "1" *-- "0..1" HoSoMuiHuong : nhúng (UI-3 nâng cấp)
    SanPham "1" *-- "0..12" MuiHuongChinh : bảng san_pham_mui_huong_chinh
    class HoSoMuiHuong {
        <<Embeddable>>
        -muaDong: Integer
        -muaXuan: Integer
        -muaHe: Integer
        -muaThu: Integer
        -banNgay: Integer
        -banDem: Integer
        -luuHuongGio: Integer
        -toaHuongMet: Double
        +laTrong() boolean
    }
    class MuiHuongChinh {
        <<Embeddable>>
        -ten: String
        -doManh: int
    }
    DanhMuc "1" o-- "0..*" SanPham : R7 gom nhóm
    ThuongHieu "1" o-- "0..*" SanPham : R8 sản xuất
    BienThe "1" -- "0..*" BienDongKho : R9 ghi nhận
    NguoiDung "0..1" -- "0..*" DonHang : R10 đặt
    DonHang "1" *-- "1..*" MucDonHang : R11 gồm
    MucDonHang "0..*" --> "1" BienThe : R12 tham chiếu
    DonHang "0..*" --> "0..1" MaGiamGia : R13 áp dụng
    DonHang "1" *-- "1" ThanhToan : R14 thanh toán bằng
    DonHang "1" -- "0..1" VanDon : R15 giao qua
    DonHang "1" *-- "1..*" LichSuTrangThaiDon : R16 lưu vết
    DonHang "1" -- "0..*" YeuCauDoiTra : R17 phát sinh
    NguoiDung "1" -- "0..*" DanhGia : R18 viết
    SanPham "1" -- "0..*" DanhGia : R19 nhận
    NguoiDung "1" -- "0..*" YeuThich : R20 yêu thích (phía người dùng)
    SanPham "1" -- "0..*" YeuThich : R20 yêu thích (phía sản phẩm)
    GioHang ..> DonHang : R21 tạo ra khi đặt hàng
    NguoiDung "1" *-- "0..*" MaDatLaiMatKhau : R22 yêu cầu đặt lại
    YeuCauDoiTra "1" *-- "1..*" MucDoiTra : R23 gồm
    YeuCauDoiTra "0..1" --> "0..1" DonHang : R24 đơn đổi hàng
    MucDoiTra "0..*" --> "1" MucDonHang : R25 trả dòng
    BienThe "0..*" --> "0..1" BienThe : R26 chiết từ
    PhieuNhap "0..1" -- "1..*" BienDongKho : R27 gồm dòng nhập
    Banner "0..*" --> "0..1" MaGiamGia : R28 quảng cáo mã
```

### Kiểu liệt kê (enum)

```mermaid
classDiagram
    class VaiTro {
        <<enumeration>>
        KHACH_HANG
        CHU_CUA_HANG
        NV_BAN_HANG
        NV_KHO
    }
    class KenhBan {
        <<enumeration>>
        WEBSITE
        CUA_HANG
        ZALO
        FACEBOOK
    }
    class TrangThaiDon {
        <<enumeration>>
        CHO_XAC_NHAN
        DA_XAC_NHAN
        DANG_DONG_GOI
        DANG_GIAO
        DA_GIAO
        HOAN_TAT
        DA_HUY
    }
    class TrangThaiTT {
        <<enumeration>>
        CHUA_THANH_TOAN
        DA_THANH_TOAN
        CHO_THU_HO
        DA_DOI_SOAT
        HOAN_TIEN
    }
    class PhuongThuc {
        <<enumeration>>
        COD
        CHUYEN_KHOAN
        VNPAY
    }
    class TrangThaiVD {
        <<enumeration>>
        CHO_LAY
        DANG_GIAO
        DA_GIAO
        HOAN_VE
    }
    class TrangThaiDT {
        <<enumeration>>
        CHO_DUYET
        DA_DUYET
        TU_CHOI
        HOAN_TAT
    }
    class HinhThucDT {
        <<enumeration>>
        DOI_HANG
        HOAN_TIEN
    }
    class KetQuaKT {
        <<enumeration>>
        NGUYEN_VEN
        HONG
    }
    class BuocDoiTra {
        <<enumeration>>
        CHO_DUYET
        CHO_KIEM_TRA
        CHO_HOAN_TAT
        HOAN_TAT
        TU_CHOI
    }
    class LoaiBienDong {
        <<enumeration>>
        NHAP
        GIU_HANG
        NHA_GIU
        BAN
        NHAP_TRA
        HONG
        DIEU_CHINH
        XUAT_CHIET
        NHAP_CHIET
    }
    class LoaiGiam {
        <<enumeration>>
        PHAN_TRAM
        SO_TIEN
    }
    class NongDo {
        <<enumeration>>
        EDC
        EDT
        EDP
        PARFUM
    }
    class GioiTinh {
        <<enumeration>>
        NAM
        NU
        UNISEX
    }
    class LoaiBaiViet {
        <<enumeration>>
        TIN_TUC
        CHINH_SACH
        FAQ
        GIOI_THIEU
    }
    class TinhTrangDanhGia {
        <<enumeration>>
        DANG_HIEN
        DA_AN
    }
    class LyDoAnDanhGia {
        <<enumeration>>
        XUC_PHAM
        THONG_TIN_CA_NHAN
        QUANG_CAO_SPAM
        KHONG_LIEN_QUAN
    }
```

### Ý nghĩa đường nối (bắt buộc giữ khi code)

| Mã | Hai lớp | Loại | Bội số | Ý nghĩa nghiệp vụ | Khi xóa / thay đổi |
|---|---|---|---|---|---|
| R1 | NguoiDung – DiaChi | Thành phần | 1 – 0..* | Khách lưu nhiều địa chỉ giao hàng, mỗi địa chỉ thuộc đúng 1 khách. Một địa chỉ được đánh dấu mặc định. | Xóa tài khoản thì xóa luôn sổ địa chỉ. |
| R2 | NguoiDung – GioHang | Thành phần | 1 – 0..1 | Mỗi khách có tối đa 1 giỏ hàng; giỏ được tạo khi thêm sản phẩm lần đầu. | Xóa tài khoản thì xóa giỏ. |
| R3 | GioHang – MucGioHang | Thành phần | 1 – 0..* | Giỏ chứa nhiều dòng, mỗi dòng là một biến thể kèm số lượng. Giỏ rỗng là 0 dòng. | Xóa giỏ (hoặc đặt hàng xong) thì xóa các dòng. |
| R4 | MucGioHang – BienThe | Liên kết | 0..* – 1 | Mỗi dòng giỏ chọn đúng 1 biến thể (ví dụ Chanel No.5 100ml); một biến thể có thể nằm trong giỏ của nhiều khách. | Biến thể bị ẩn thì dòng giỏ báo hết hàng. |
| R5 | SanPham – BienThe | Thành phần | 1 – 1..* | Sản phẩm phải có ít nhất 1 biến thể (dung tích). Giá và tồn kho nằm ở biến thể. | Xóa sản phẩm thì xóa biến thể (chỉ khi chưa có đơn, xem 2.4). |
| R6 | SanPham – HinhAnh | Thành phần | 1 – 0..* | Sản phẩm có nhiều ảnh, một ảnh là ảnh chính. | Xóa sản phẩm thì xóa ảnh. |
| R7 | DanhMuc – SanPham | Kết tập | 1 – 0..* | Danh mục (nam, nữ, unisex, nước hoa mini, **chiết**…) gom các sản phẩm; mỗi sản phẩm thuộc 1 danh mục. (Lát 13) Danh mục quyết định sản phẩm có được đổi trả không (`choPhepDoiTra`, danh mục Chiết = không). | Xóa danh mục thì sản phẩm vẫn còn, phải chuyển sang danh mục khác. |
| R8 | ThuongHieu – SanPham | Kết tập | 1 – 0..* | Mỗi sản phẩm của đúng 1 thương hiệu; thương hiệu có nhiều sản phẩm. | Xóa thương hiệu không xóa sản phẩm. |
| R9 | BienThe – BienDongKho | Liên kết | 1 – 0..* | Mỗi lần tồn kho của biến thể thay đổi (nhập, giữ, nhả, bán, trả, hỏng, điều chỉnh) ghi 1 dòng lịch sử. | Lịch sử giữ lại để tra soát, không xóa. |
| R10 | NguoiDung – DonHang | Liên kết | 0..1 – 0..* | Khách đặt nhiều đơn; mỗi đơn của đúng 1 người (đơn tại quầy gắn với tài khoản khách hoặc khách lẻ). | Khóa tài khoản không xóa đơn cũ. |
| R11 | DonHang – MucDonHang | Thành phần | 1 – 1..* | Đơn có ít nhất 1 dòng hàng. Dòng lưu sẵn tên, dung tích, đơn giá lúc mua. | Dòng đơn không tồn tại nếu không có đơn. |
| R12 | MucDonHang – BienThe | Liên kết | 0..* – 1 | Mỗi dòng đơn tham chiếu 1 biến thể để trừ kho; giá đã chép vào dòng nên sau này đổi giá không làm sai đơn cũ. | Biến thể có đơn thì chỉ được ẩn, không được xóa. |
| R13 | DonHang – MaGiamGia | Liên kết | 0..* – 0..1 | Mỗi đơn dùng tối đa 1 mã; một mã dùng cho nhiều đơn đến khi hết lượt hoặc hết hạn. | Mã hết hạn không ảnh hưởng đơn đã đặt. |
| R14 | DonHang – ThanhToan | Thành phần | 1 – 1 | Mỗi đơn có đúng 1 bản ghi thanh toán (COD, chuyển khoản, VNPay) theo dõi tiền. | Thanh toán không tồn tại nếu không có đơn. |
| R15 | DonHang – VanDon | Liên kết | 1 – 0..1 | Đơn giao tận nơi có 1 vận đơn; đơn mua tại quầy không có vận đơn. | Vận đơn hoàn về thì đơn chuyển sang hủy. |
| R16 | DonHang – LichSuTrangThaiDon | Thành phần | 1 – 1..* | Mỗi lần đơn đổi trạng thái ghi 1 dòng (từ, đến, ai đổi, lúc nào) để khách theo dõi và để tra soát. | Đi cùng đơn. |
| R17 | DonHang – YeuCauDoiTra | Liên kết | 1 – 0..* | Một đơn đã giao có thể phát sinh yêu cầu đổi trả; mỗi yêu cầu gắn với đúng 1 đơn. | Yêu cầu giữ lại để thống kê đổi trả. |
| R18 | NguoiDung – DanhGia | Liên kết | 1 – 0..* | Khách viết nhiều đánh giá; mỗi đánh giá của 1 khách. (Lát 10) Mỗi khách tối đa 1 đánh giá cho mỗi sản phẩm (gửi lại = sửa). | Khóa tài khoản thì ẩn đánh giá (và trừ khỏi điểm sản phẩm). |
| R19 | SanPham – DanhGia | Liên kết | 1 – 0..* | Sản phẩm nhận nhiều đánh giá; mỗi đánh giá về 1 sản phẩm. Chỉ khách đã mua và đã nhận mới được viết. | Ẩn sản phẩm thì ẩn đánh giá theo. |
| R20 | NguoiDung – SanPham (lớp liên kết YeuThich) | Liên kết nhiều – nhiều | 0..* – 0..* | Khách thích nhiều sản phẩm, sản phẩm được nhiều khách thích. YeuThich lưu ngày thích của từng cặp. | Bỏ thích là xóa 1 dòng YeuThich. |
| R21 | GioHang → DonHang | Phụ thuộc «create» | – | Khi khách bấm Đặt hàng, giỏ dùng các dòng của mình để tạo ra DonHang mới. Sau đó đơn sống độc lập với giỏ. | Giỏ được làm trống sau khi tạo đơn. |
| R22 | NguoiDung – MaDatLaiMatKhau | Thành phần | 1 – 0..* | (Lát 8) Mỗi lần khách bấm "Quên mật khẩu" tạo 1 mã có hạn dùng, gửi trong link qua email; chỉ mã mới nhất còn dùng được, dùng 1 lần. | Xóa tài khoản thì xóa mã; mã hết hạn được dọn hằng ngày. |
| R23 | YeuCauDoiTra – MucDoiTra | Thành phần | 1 – 1..* | (Lát 9) Yêu cầu ghi rõ trả chai nào, bao nhiêu chai; kho ghi số chai hỏng từng dòng khi kiểm tra. | Đi cùng yêu cầu. |
| R24 | YeuCauDoiTra → DonHang (đơn đổi) | Liên kết | 0..1 – 0..1 | (Lát 9) Yêu cầu đổi hàng hoàn tất thì sinh 1 đơn mới cho hàng đổi; đơn đó đi luồng giao bình thường. | Đơn đổi sống độc lập. |
| R25 | MucDoiTra → MucDonHang | Liên kết | 0..* – 1 | (Lát 9) Dòng trả tham chiếu dòng đơn đã mua: lấy biến thể (nhập lại kho) và giá đã mua (tính tiền hoàn). Tổng số chai trả của một dòng (yêu cầu chưa bị từ chối) không vượt số đã mua. | Dòng đơn không xóa. |
| R26 | BienThe (chiết) → BienThe (chai nguồn) | Liên kết | 0..* – 0..1 | (Lát 13) Biến thể hàng chiết ghi nó được chiết từ chai nào (vd. "Another 13 Chiết 10ml" → "Another 13 100ml"); một chai nguồn có thể có nhiều cỡ chiết. Biến thể thường để trống. Phiếu chiết hàng dựa vào đây để trừ chai nguồn, cộng hàng chiết. | Chai nguồn ngừng bán / bị xóa thì biến thể chiết bỏ liên kết (không chiết thêm được), tồn chiết còn lại vẫn bán. |
| R27 | PhieuNhap – BienDongKho | Liên kết | 0..1 – 1..* | (Lát 3, bổ sung 2026-11-17) Một lần nhà cung cấp giao hàng là một phiếu nhập; mỗi dung tích nhận về là một dòng `BienDongKho` loại NHAP mang `phieuNhap` và cùng `maPhieu`. Dòng nhập cũ (lát 3) và các loại biến động khác không có phiếu. | Phiếu đã lập không sửa / xóa; nhập sai thì sửa bằng phiếu kiểm kê. |
| R28 | Banner → MaGiamGia | Liên kết | 0..* – 0..1 | (Lát 10 nâng cấp 2026-11-20) Banner trang chủ quảng cáo 1 mã giảm giá **công khai** (UI-1 nâng cấp 2026-11-25: chỉ hiện dòng ưu đãi `moTaMa`, không hiện mã / nút sao chép – bước đặt hàng tự gợi ý mã). Mã hết hạn / hết lượt / chưa tới ngày / thôi công khai thì banner tự ẩn ở trang chủ. | Xóa mã (chỉ khi chưa có đơn) thì banner bỏ gắn mã, banner vẫn giữ. |

BaiViet đứng riêng, không nối lớp nào.


## 4. Sơ đồ trạng thái (quy tắc chuyển trạng thái)

Chỉ được chuyển trạng thái theo đúng các mũi tên dưới đây; chuyển sai phải báo lỗi.


### Đơn hàng – `DonHang.trangThai`
```mermaid
stateDiagram-v2
    [*] --> CHO_XAC_NHAN : Khách đặt hàng
    CHO_XAC_NHAN --> DA_XAC_NHAN : NV bán hàng xác nhận
    DA_XAC_NHAN --> DANG_DONG_GOI : Kho bắt đầu đóng gói
    DANG_DONG_GOI --> DANG_GIAO : Bàn giao shipper (trừ kho)
    DANG_GIAO --> DA_GIAO : Khách bấm Đã nhận được hàng / NV ghi khách lẻ báo đã nhận / đối soát COD / tự xác nhận sau 5 ngày
    DA_GIAO --> HOAN_TAT : Hết hạn đổi trả
    CHO_XAC_NHAN --> DA_HUY : Khách / NV hủy, hoặc quá hạn giữ hàng
    DA_XAC_NHAN --> DA_HUY : NV hủy
    DANG_DONG_GOI --> DA_HUY : Hết hàng / chai hỏng
    DANG_GIAO --> DA_HUY : Giao thất bại, hàng hoàn về
    HOAN_TAT --> [*]
    DA_HUY --> [*] : Nhả hàng đang giữ / nhập lại kho
```

### Thanh toán – `ThanhToan.trangThai`
```mermaid
stateDiagram-v2
    [*] --> CHUA_THANH_TOAN : Tạo đơn
    CHUA_THANH_TOAN --> DA_THANH_TOAN : VNPay IPN hợp lệ, hoặc NV xác nhận đã nhận chuyển khoản
    CHUA_THANH_TOAN --> CHO_THU_HO : COD giao thành công, shipper đã thu tiền
    CHUA_THANH_TOAN --> DA_DOI_SOAT : COD đang giao, tiền thu hộ đã về – đối soát luôn (đơn sang DA_GIAO)
    CHO_THU_HO --> DA_DOI_SOAT : NV đối soát, tiền đã về
    DA_THANH_TOAN --> HOAN_TIEN : Hủy đơn / đổi trả chọn hoàn tiền
    DA_DOI_SOAT --> HOAN_TIEN : Đổi trả chọn hoàn tiền
    HOAN_TIEN --> HOAN_TIEN : (lát 9) Hoàn thêm cho yêu cầu khác, cộng dồn soTienHoan ≤ soTien
    CHUA_THANH_TOAN --> [*] : Đơn bị hủy / quá hạn
    DA_THANH_TOAN --> [*]
    DA_DOI_SOAT --> [*]
    HOAN_TIEN --> [*]
```

### Yêu cầu đổi trả – `YeuCauDoiTra.trangThai`
```mermaid
stateDiagram-v2
    [*] --> CHO_DUYET : Khách gửi yêu cầu
    CHO_DUYET --> TU_CHOI : NV từ chối (kèm lý do)
    CHO_DUYET --> DA_DUYET : NV duyệt, khách gửi hàng về
    DA_DUYET --> HOAN_TAT : Kho kiểm tra xong, đã đổi hàng hoặc hoàn tiền
    DA_DUYET --> TU_CHOI : (lát 9) Khách không gửi hàng / gửi sai hàng, kho chưa kiểm tra
    TU_CHOI --> [*]
    HOAN_TAT --> [*]
```

### Vận đơn – `VanDon.trangThai`
```mermaid
stateDiagram-v2
    [*] --> CHO_LAY : Tạo vận đơn
    CHO_LAY --> DANG_GIAO : Shipper lấy hàng
    DANG_GIAO --> DA_GIAO : Khách nhận hàng
    DANG_GIAO --> HOAN_VE : Giao thất bại
    DA_GIAO --> [*]
    HOAN_VE --> [*] : Kho nhận lại hàng
```


## 5. Sơ đồ trình tự theo chức năng

Thành phần: **UI** = frontend React, **Controller** = backend (Controller → Service → Repository gộp lại), **CSDL** = MySQL. Mũi tên liền là gọi, nét đứt là trả về. `alt / else` là rẽ nhánh theo điều kiện.

### S1. Đăng ký, đăng nhập, quên mật khẩu (UC09)

```mermaid
sequenceDiagram
    autonumber
    actor KH as Khách hàng
    participant UI as UI
    participant C as Controller
    participant DB as CSDL
    participant EM as Email (Gmail SMTP)
    KH->>UI: Nhập email, mật khẩu, bấm Đăng nhập
    UI->>C: Gửi yêu cầu đăng nhập
    C->>C: Kiểm tra số lần thử của máy và của email
    alt quá nhanh, hoặc email đã sai quá 5 lần trong 15 phút
        C-->>UI: Báo thử lại sau N phút
        UI-->>KH: Hiện thông báo, giữ nguyên ô đã nhập
    else còn được thử
        C->>DB: Tìm tài khoản theo email
        DB-->>C: Thông tin tài khoản
        C->>C: Kiểm tra mật khẩu
        alt đúng
            C->>C: Xóa số lần sai
            C-->>UI: Đăng nhập thành công, gửi cookie đăng nhập
            UI-->>KH: Vào trang chủ (nhân viên vào trang quản trị), hiện tên
        else sai
            C->>C: Ghi một lần sai (đủ 5 lần thì tạm khóa 15 phút)
            C-->>UI: Báo sai email hoặc mật khẩu
            UI-->>KH: Hiện thông báo lỗi
        end
    end
    KH->>UI: Bấm Quên mật khẩu, nhập email
    UI->>C: Gửi yêu cầu đặt lại mật khẩu
    alt email có tài khoản, chưa đủ 3 thư trong giờ
        C->>DB: Lưu mã đặt lại (có hạn dùng)
        C->>EM: Gửi email kèm link đặt lại
    end
    C-->>UI: Cùng một câu "nếu email đã đăng ký thì đã gửi"
    UI-->>KH: Báo kiểm tra hộp thư
```

> Đăng ký làm tương tự đăng nhập: Controller kiểm tra email chưa có trong CSDL rồi lưu NguoiDung mới (vaiTro = KHACH_HANG).
> Cookie đăng nhập (`halu_token`, HttpOnly) do backend gửi, trình duyệt tự kèm theo mỗi lần gọi API; trang không đọc được nó.
> Đăng xuất = backend xóa cookie. Tạm khóa vì sai nhiều lần tự hết sau 15 phút, khác "khóa tài khoản" của chủ cửa hàng.

### S2. Quản lý tài khoản, sổ địa chỉ (UC08)

```mermaid
sequenceDiagram
    autonumber
    actor KH as Khách hàng
    participant UI as UI
    participant C as Controller
    participant DB as CSDL
    KH->>UI: Sửa thông tin cá nhân / thêm, sửa, xóa địa chỉ (gõ tỉnh / thành, phường / xã, số nhà)
    UI->>C: Gửi dữ liệu
    C->>C: Kiểm tra dữ liệu nhập
    alt hợp lệ
        C->>DB: Lưu NguoiDung / DiaChi
        DB-->>C: Lưu xong
        C-->>UI: Cập nhật thành công
        UI-->>KH: Hiển thị thông tin mới
    else không hợp lệ
        C-->>UI: Báo lỗi
        UI-->>KH: Hiện lỗi
    end
```

> Đổi mật khẩu đi cùng luồng: Controller kiểm tra mật khẩu cũ trước khi lưu mật khẩu mới.

### S3. Tìm kiếm, xem sản phẩm (UC01)

```mermaid
sequenceDiagram
    autonumber
    actor KH as Khách hàng
    participant UI as UI
    participant C as Controller
    participant DB as CSDL
    KH->>UI: Nhập từ khóa, chọn bộ lọc, sắp xếp
    UI->>C: Gửi yêu cầu tìm kiếm
    C->>DB: Truy vấn sản phẩm theo điều kiện
    DB-->>C: Danh sách sản phẩm
    C-->>UI: Trả danh sách (có phân trang)
    UI-->>KH: Hiển thị danh sách sản phẩm
    KH->>UI: Chọn một sản phẩm
    UI->>C: Lấy chi tiết sản phẩm
    C->>DB: Lấy sản phẩm, biến thể, ảnh, đánh giá
    DB-->>C: Thông tin sản phẩm
    C-->>UI: Trả chi tiết
    UI-->>KH: Hiển thị chi tiết, dung tích, giá, còn hàng
```

### S4. Gợi ý mùi hương (UC02)

```mermaid
sequenceDiagram
    autonumber
    actor KH as Khách hàng
    participant UI as UI
    participant C as Controller
    participant DB as CSDL
    KH->>UI: Trả lời bộ câu hỏi (giới tính, dịp dùng, mùi thích)
    UI->>C: Gửi câu trả lời
    C->>C: Đổi câu trả lời thành bộ lọc (nhóm hương, nồng độ)
    C->>DB: Truy vấn sản phẩm phù hợp
    DB-->>C: Danh sách phù hợp
    C-->>UI: Trả danh sách gợi ý
    UI-->>KH: Hiển thị sản phẩm gợi ý
```

### S5. Yêu thích sản phẩm (UC03)

```mermaid
sequenceDiagram
    autonumber
    actor KH as Khách hàng
    participant UI as UI
    participant C as Controller
    participant DB as CSDL
    KH->>UI: Bấm biểu tượng trái tim
    UI->>C: Gửi yêu cầu yêu thích
    C->>DB: Kiểm tra đã có trong danh sách chưa
    DB-->>C: Kết quả
    alt chưa có
        C->>DB: Thêm YeuThich
    else đã có
        C->>DB: Xóa YeuThich
    end
    C-->>UI: Cập nhật xong
    UI-->>KH: Đổi biểu tượng, cập nhật danh sách yêu thích
```

> Khi code (lát 4): UI biết trái tim đang tô hay chưa nên gọi thẳng "thích" (`PUT`) hoặc "bỏ thích" (`DELETE`); Controller vẫn
> kiểm tra đã có chưa trước khi thêm / xóa, nên bấm lặp lại không sinh lỗi hay dòng trùng. Chưa đăng nhập thì chuyển sang trang đăng nhập.

### S6. Quản lý giỏ hàng (UC04)

```mermaid
sequenceDiagram
    autonumber
    actor KH as Khách hàng
    participant UI as UI
    participant C as Controller
    participant DB as CSDL
    KH->>UI: Thêm / sửa số lượng / xóa sản phẩm
    UI->>C: Gửi yêu cầu cập nhật giỏ
    C->>DB: Kiểm tra số lượng còn bán được
    DB-->>C: Số lượng còn lại
    alt đủ hàng
        C->>DB: Lưu giỏ hàng
        C-->>UI: Giỏ hàng mới, tổng tiền
        UI-->>KH: Hiển thị giỏ hàng, tổng tiền
    else không đủ
        C-->>UI: Báo không đủ hàng
        UI-->>KH: Hiện thông báo
    end
```

> Khách vãng lai: giỏ hàng lưu tạm trên trình duyệt, đăng nhập xong thì gộp vào GioHang trong CSDL.

### S7. Đặt hàng (COD, chuyển khoản QR) (UC10)

```mermaid
sequenceDiagram
    autonumber
    actor KH as Khách hàng
    participant UI as UI
    participant C as Controller
    participant DB as CSDL
    participant EM as Email (Gmail SMTP)
    KH->>UI: Chọn địa chỉ, nhập mã giảm giá, chọn cách thanh toán, bấm Đặt hàng
    UI->>C: Gửi đơn đặt hàng
    C->>DB: Kiểm tra giá, mã giảm giá, tồn kho
    DB-->>C: Kết quả kiểm tra
    alt không hợp lệ
        C-->>UI: Báo lỗi
        UI-->>KH: Hiện lỗi cụ thể
    else COD
        C->>DB: Lưu đơn (CHO_XAC_NHAN), giữ hàng
        C->>EM: Gửi email xác nhận đơn
        C-->>UI: Đặt hàng thành công
        UI-->>KH: Hiện mã đơn
    else chuyển khoản QR
        C->>DB: Lưu đơn (CHO_XAC_NHAN), giữ hàng
        C->>C: Tạo mã VietQR: số tài khoản, số tiền, nội dung = mã đơn
        C->>EM: Gửi email kèm thông tin chuyển khoản
        C-->>UI: Trả mã QR, thời hạn chuyển khoản
        UI-->>KH: Hiện QR để quét bằng app ngân hàng
    else VNPay
        C->>DB: Lưu đơn (CHO_XAC_NHAN), giữ hàng
        C-->>UI: Chuyển sang bước thanh toán online (S8)
    end
```

> Chuyển khoản QR không qua cổng nào: khách tự chuyển bằng app ngân hàng, nhân viên đối chiếu sao kê rồi xác nhận ở chức năng Đối soát thanh toán. Quá hạn mà chưa nhận tiền thì đơn tự hủy, nhả hàng.
>
> Phí giao hàng cố định 30.000 ₫ (`app.order.phi-ship`), miễn phí khi tạm tính ≥ 1.000.000 ₫ (`app.order.mien-phi-ship-tu`), không phụ thuộc địa chỉ.

### S8. Thanh toán online VNPay (UC11)

```mermaid
sequenceDiagram
    autonumber
    actor KH as Khách hàng
    participant UI as UI
    participant C as Controller
    participant DB as CSDL
    participant TT as Cổng thanh toán (VNPay)
    participant EM as Email (Gmail SMTP)
    KH->>UI: Bấm Thanh toán bằng VNPay
    UI->>C: Yêu cầu thanh toán cho mã đơn
    C->>TT: Tạo yêu cầu thanh toán (mã đơn, số tiền, chữ ký)
    TT-->>C: Link trang thanh toán
    C-->>UI: Trả link
    UI->>TT: Chuyển khách sang trang thanh toán
    TT->>TT: Khách nhập thẻ / quét QR / xác nhận ví
    TT->>C: Gửi IPN kết quả (máy chủ gọi máy chủ)
    C->>C: Kiểm tra chữ ký, số tiền, mã đơn
    alt hợp lệ, thành công
        C->>DB: ThanhToan = DA_THANH_TOAN, lưu mã giao dịch
        C->>EM: Gửi email xác nhận thanh toán
    else sai chữ ký / thất bại
        C->>DB: Ghi giao dịch lỗi, giữ CHUA_THANH_TOAN
    end
    C-->>TT: Phản hồi đã nhận IPN
    TT-->>UI: Chuyển khách về Return URL
    UI->>C: Hỏi trạng thái thanh toán của đơn
    C->>DB: Đọc ThanhToan
    DB-->>C: Trạng thái
    C-->>UI: Kết quả thanh toán
    UI-->>KH: Hiện thành công, hoặc cho thanh toán lại
```

> IPN là kênh chính thức để cập nhật tiền; Return URL chỉ để hiện kết quả cho khách, không dùng để cập nhật trạng thái. Khi chạy localhost, cổng không gọi IPN vào được: dùng ngrok tạo địa chỉ public tạm để thử.
> Lát 12: chỉ IPN cập nhật tiền. Bước "IPN chưa tới thì backend tự hỏi cổng bằng API tra cứu" đã làm rồi **bỏ 2026-12-02**, **lỗi do môi trường sandbox của VNPay**: API `merchant_webapi` (querydr / refund) luôn lỗi – tra cứu trả 99 "Unexpected error" với mọi yêu cầu, hoàn tiền trả HTTP 500 (nhiều dự án khác gặp y hệt). Chưa nhận IPN thì đơn vẫn chờ; quá hạn tự hủy như chuyển khoản.

### S9. Theo dõi, hủy đơn hàng (UC05)

```mermaid
sequenceDiagram
    autonumber
    actor KH as Khách hàng
    participant UI as UI
    participant C as Controller
    participant DB as CSDL
    KH->>UI: Mở 'Đơn hàng của tôi'
    UI->>C: Lấy danh sách đơn của khách
    C->>DB: Tìm đơn, lịch sử trạng thái, vận đơn
    DB-->>C: Thông tin đơn
    C-->>UI: Trả thông tin đơn
    UI-->>KH: Hiển thị trạng thái từng đơn
    KH->>UI: Bấm Hủy đơn, chọn lý do
    UI->>C: Gửi yêu cầu hủy
    alt đơn còn CHO_XAC_NHAN
        C->>DB: DonHang = DA_HUY, nhả hàng đang giữ
        C-->>UI: Đã hủy đơn
    else đơn đã xác nhận
        C-->>UI: Không thể tự hủy, liên hệ cửa hàng
    end
    UI-->>KH: Hiển thị kết quả
    opt đơn DANG_GIAO, vận đơn chưa hoàn về
        KH->>UI: Bấm Đã nhận được hàng, xác nhận
        UI->>C: Gửi xác nhận đã nhận
        C->>DB: VanDon, DonHang = DA_GIAO (COD: ThanhToan = CHO_THU_HO), lịch sử "Khách xác nhận đã nhận hàng"
        C-->>UI: Đơn đã giao, mở đổi trả
    end
```

> Nếu đơn hủy đã thanh toán trước (chuyển khoản, VNPay) thì hoàn tiền như chức năng Xử lý đổi trả, hoàn tiền.
>
> Khi code (lát 7): danh sách chia thẻ theo nhóm (Chờ xác nhận · Đang chuẩn bị = đã xác nhận + đóng gói · Đang giao · Đã giao = đã giao + hoàn tất · Đã hủy);
> trang đơn có thanh tiến trình 5 bước. Khách bắt buộc chọn lý do; lịch sử ghi "Khách hủy: <lý do>". Đơn chuyển khoản: form hủy nhắc
> "đã chuyển tiền thì đừng hủy".

### S10. Yêu cầu đổi trả (UC06)

```mermaid
sequenceDiagram
    autonumber
    actor KH as Khách hàng
    participant UI as UI
    participant C as Controller
    participant DB as CSDL
    KH->>UI: Chọn đơn, nhập lý do, ảnh, chọn đổi hàng / hoàn tiền
    Note over UI: (Lát 13) Dòng hàng chiết hiện "Không áp dụng đổi trả", không chọn được
    opt (nâng cấp 2026-11-20) hoàn tiền, đơn COD / chuyển khoản
        KH->>UI: Nhập ngân hàng + số tài khoản + chủ tài khoản, hoặc tải ảnh mã QR ngân hàng
    end
    UI->>C: Gửi yêu cầu đổi trả
    C->>DB: Kiểm tra đơn đã giao, còn hạn đổi trả, mọi dòng chọn trả đều doiTraDuoc, có tài khoản nhận tiền khi cần
    DB-->>C: Kết quả kiểm tra
    alt hợp lệ
        C->>DB: Lưu YeuCauDoiTra = CHO_DUYET
        C-->>UI: Đã gửi yêu cầu
        UI-->>KH: Báo đang chờ duyệt
    else không hợp lệ
        C-->>UI: Báo không đủ điều kiện
        UI-->>KH: Hiện lý do
    end
```

### S11. Đánh giá sản phẩm (UC07)

```mermaid
sequenceDiagram
    autonumber
    actor KH as Khách hàng
    participant UI as UI
    participant C as Controller
    participant DB as CSDL
    KH->>UI: Chọn số sao, viết nhận xét
    UI->>C: Gửi đánh giá
    C->>DB: Kiểm tra khách đã mua và đã nhận sản phẩm
    DB-->>C: Kết quả
    alt đã mua
        C->>DB: Lưu DanhGia (hiện ngay), cộng điểm sản phẩm
        C-->>UI: Đã đăng đánh giá
        UI-->>KH: Đánh giá hiện trên trang sản phẩm
    else chưa mua
        C-->>UI: Chỉ đánh giá sản phẩm đã mua
        UI-->>KH: Hiện thông báo
    end
```

> (Lát 10) "Đã mua và đã nhận" = có đơn của khách chứa một biến thể của sản phẩm, đơn ở DA_GIAO hoặc HOAN_TAT. Gửi lại = sửa đánh giá cũ.
> Chưa mua → 403. (2026-11-20) **Kiểm duyệt sau, không duyệt trước**: đánh giá hiện ngay; đánh giá đang bị ẩn mà khách sửa thì hiện lại.

### S12. Quản lý sản phẩm, khuyến mãi (UC12, UC13)

```mermaid
sequenceDiagram
    autonumber
    actor CH as Chủ cửa hàng
    participant UI as UI
    participant C as Controller
    participant DB as CSDL
    CH->>UI: Thêm / Sửa / Xóa sản phẩm, biến thể, mã giảm giá
    UI->>C: Gửi dữ liệu (kèm ảnh nếu có)
    C->>C: Kiểm tra quyền và dữ liệu nhập
    alt hợp lệ
        C->>DB: Lưu thay đổi
        DB-->>C: Lưu xong
        C-->>UI: Thành công
        UI-->>CH: Hiển thị danh sách mới
    else không hợp lệ
        C-->>UI: Báo lỗi
        UI-->>CH: Hiện lỗi
    end
```

> UC12: SanPham, BienThe, HinhAnh, DanhMuc, ThuongHieu (chi tiết ở sơ đồ hoạt động 2.4). UC13: MaGiamGia (loại giảm, giá trị, đơn tối thiểu, hạn dùng, số lượt).

### S13. Quản lý người dùng, phân quyền (UC14)

```mermaid
sequenceDiagram
    autonumber
    actor CH as Chủ cửa hàng
    participant UI as UI
    participant C as Controller
    participant DB as CSDL
    participant EM as Email (Gmail SMTP)
    CH->>UI: Mở danh sách người dùng, tìm theo tên / email
    UI->>C: Lấy danh sách người dùng
    C->>DB: Truy vấn NguoiDung
    DB-->>C: Danh sách
    C-->>UI: Trả danh sách
    UI-->>CH: Hiển thị tên, email, vai trò, trạng thái
    CH->>UI: Tạo tài khoản nhân viên / đổi vai trò / khóa, mở khóa
    UI->>C: Gửi thay đổi
    C->>C: Kiểm tra quyền chủ cửa hàng, email không trùng
    alt hợp lệ
        C->>DB: Lưu NguoiDung (vaiTro, trangThai)
        C->>EM: Gửi email tài khoản cho nhân viên mới
        C-->>UI: Cập nhật xong
        UI-->>CH: Hiển thị danh sách mới
    else không hợp lệ
        C-->>UI: Báo lỗi
        UI-->>CH: Hiện lỗi
    end
```

> Khóa tài khoản thì người đó không đăng nhập được nữa, nhưng đơn hàng và lịch sử cũ vẫn giữ. Chủ cửa hàng không tự khóa hay hạ quyền chính mình.

### S14. Quản lý nội dung, quản lý đánh giá (UC15)

```mermaid
sequenceDiagram
    autonumber
    actor CH as Chủ cửa hàng
    participant UI as UI
    participant C as Controller
    participant DB as CSDL
    CH->>UI: Thêm / sửa banner, bài viết, trang chính sách
    UI->>C: Gửi nội dung
    C->>DB: Lưu Banner / BaiViet
    C-->>UI: Lưu xong
    UI-->>CH: Hiển thị nội dung mới
    CH->>UI: Mở đánh giá (thẻ "Cần trả lời": ≤ 3 sao chưa trả lời)
    alt trả lời
        CH->>UI: Viết câu trả lời công khai
        UI->>C: Gửi câu trả lời
        C->>DB: Lưu DanhGia.traLoi (hiện dưới tên "HALU Perfume")
    else vi phạm quy định nội dung
        CH->>UI: Bấm Ẩn, chọn lý do (bắt buộc)
        UI->>C: Gửi lý do
        C->>DB: DanhGia ẩn + lyDoAn, trừ điểm sản phẩm
    else ẩn nhầm
        CH->>UI: Bấm Hiện lại
        UI->>C: Gửi yêu cầu
        C->>DB: DanhGia hiện lại, cộng điểm sản phẩm
    end
    C-->>UI: Cập nhật xong
    UI-->>CH: Hiển thị danh sách đánh giá
```

> (2026-11-20) Không có bước duyệt trước. Lý do ẩn chỉ gồm: xúc phạm, lộ thông tin cá nhân, quảng cáo / spam, không liên quan sản phẩm –
> **không có lý do "đánh giá xấu"**. Khách bị ẩn thấy lý do; trang sản phẩm ghi số đánh giá đã bị ẩn. Phân quyền giữ nguyên: chỉ chủ cửa hàng.

### S15. Xem báo cáo thống kê (UC16)

```mermaid
sequenceDiagram
    autonumber
    actor CH as Chủ cửa hàng
    participant UI as UI
    participant C as Controller
    participant DB as CSDL
    CH->>UI: Chọn loại báo cáo, khoảng thời gian
    UI->>C: Yêu cầu báo cáo
    C->>DB: Lấy đơn hoàn tất, doanh thu, tồn kho
    DB-->>C: Số liệu
    C->>C: Tính tổng, sản phẩm bán chạy
    C-->>UI: Dữ liệu báo cáo
    UI-->>CH: Hiển thị bảng, biểu đồ
```

> Doanh thu chỉ tính tiền đã về thật: DA_THANH_TOAN và DA_DOI_SOAT.

### S16. Xử lý đơn hàng (UC17, UC18)

```mermaid
sequenceDiagram
    autonumber
    actor NVBH as NV bán hàng
    participant UI as UI
    participant C as Controller
    participant DB as CSDL
    participant EM as Email (Gmail SMTP)
    NVBH->>UI: Mở danh sách đơn chờ xác nhận
    UI->>C: Lấy đơn CHO_XAC_NHAN
    C->>DB: Truy vấn đơn
    DB-->>C: Danh sách đơn
    C-->>UI: Trả danh sách
    UI-->>NVBH: Hiển thị danh sách đơn
    NVBH->>UI: Chọn đơn, bấm Xác nhận hoặc Hủy
    UI->>C: Gửi quyết định
    alt xác nhận
        C->>DB: DonHang = DA_XAC_NHAN
    else hủy
        C->>DB: DonHang = DA_HUY, nhả hàng đang giữ
    end
    C->>EM: Gửi email báo trạng thái đơn
    C-->>UI: Cập nhật xong
    UI-->>NVBH: Hiển thị trạng thái mới
```

> UC18 Tạo đơn tại quầy, Zalo, Facebook: nhân viên nhập đơn thay khách trên trang quản trị, đi như luồng Đặt hàng (kenh = CUA_HANG / ZALO / FACEBOOK).

### S17. Đối soát thanh toán (chuyển khoản, COD) (UC19)

```mermaid
sequenceDiagram
    autonumber
    actor NVBH as NV bán hàng
    participant UI as UI
    participant C as Controller
    participant DB as CSDL
    NVBH->>UI: Mở danh sách đơn chuyển khoản chờ xác nhận và đơn CHO_THU_HO
    UI->>C: Lấy đơn chờ đối soát
    C->>DB: Truy vấn ThanhToan chưa đối soát
    DB-->>C: Danh sách
    C-->>UI: Trả danh sách
    UI-->>NVBH: Hiển thị mã đơn, số tiền cần nhận
    NVBH->>UI: Đối chiếu sao kê ngân hàng / bảng kê COD, nhập số tiền đã nhận
    UI->>C: Gửi dữ liệu đối soát
    C->>C: So khớp số tiền và nội dung (mã đơn)
    alt khớp
        C->>DB: Chuyển khoản: DA_THANH_TOAN, COD: DA_DOI_SOAT
        C-->>UI: Đối soát xong
    else lệch / chưa thấy tiền
        C-->>UI: Danh sách đơn bị lệch
    end
    UI-->>NVBH: Hiển thị kết quả đối soát
```

> VNPay không cần đối soát tay vì đã cập nhật qua IPN; cuối kỳ chỉ cần so tổng với báo cáo của cổng.
>
> Khi code (lát 7): "khớp" = bằng đúng số tiền. Chuyển khoản khớp thì ngoài DA_THANH_TOAN, đơn **tự xác nhận** (CHO_XAC_NHAN → DA_XAC_NHAN,
> lịch sử ghi số tiền + mã GD). COD gồm tiền shipper thu hộ (theo đơn vị vận chuyển) và tiền mặt tại quầy (đơn không có vận đơn).
> Đối soát được cả lượt (trang Đối soát) hoặc từng đơn (nút trên chi tiết đơn quản trị).

### S18. Xử lý đổi trả, hoàn tiền (UC20)

```mermaid
sequenceDiagram
    autonumber
    actor NVBH as NV bán hàng
    participant UI as UI
    participant C as Controller
    participant DB as CSDL
    participant TT as Cổng thanh toán (VNPay)
    NVBH->>UI: Mở yêu cầu đổi trả chờ duyệt
    UI->>C: Lấy yêu cầu CHO_DUYET
    C->>DB: Truy vấn yêu cầu, đơn hàng
    DB-->>C: Thông tin yêu cầu
    C-->>UI: Trả thông tin
    UI-->>NVBH: Hiển thị lý do, ảnh
    NVBH->>UI: Bấm Duyệt hoặc Từ chối
    UI->>C: Gửi quyết định
    alt duyệt
        C->>DB: YeuCauDoiTra = DA_DUYET
    else từ chối
        C->>DB: YeuCauDoiTra = TU_CHOI
    end
    C-->>UI: Cập nhật xong
    NVBH->>UI: Kho đã kiểm tra hàng về, bấm Hoàn tất
    UI->>C: Gửi yêu cầu hoàn tất
    alt hoàn tiền (mọi cách thanh toán, cả VNPay)
        Note over NVBH: Chuyển khoản tay vào tài khoản / mã QR khách nhập lúc gửi yêu cầu (nâng cấp 2026-11-20)
        C->>DB: Ghi số tiền + mã giao dịch, ThanhToan = HOAN_TIEN
    else đổi hàng
        C->>DB: Tạo đơn mới cho biến thể đổi
    end
    C->>DB: YeuCauDoiTra = HOAN_TAT
    C-->>UI: Hoàn tất
    UI-->>NVBH: Hiển thị đã xử lý xong
```

> Mọi đơn (COD, chuyển khoản, VNPay) đều do nhân viên chuyển khoản lại cho khách. (Hoàn qua API VNPay đã làm rồi bỏ 2026-12-02, **lỗi do môi trường sandbox của VNPay**: API `merchant_webapi` (querydr / refund) luôn lỗi – tra cứu trả 99 "Unexpected error" với mọi yêu cầu, hoàn tiền trả HTTP 500.)
> Nhân viên chuyển khoản
> vào tài khoản khách đã nhập khi gửi yêu cầu (nâng cấp 2026-11-20); hệ thống chỉ ghi số tiền đã hoàn.
> Email luồng đổi trả (nâng cấp 2026-11-20): chỉ khi **duyệt** (kèm hướng dẫn đóng gói, gửi hàng về) và khi **đã hoàn tiền**.

### S19. Quản lý tồn kho (UC21)

```mermaid
sequenceDiagram
    autonumber
    actor NVK as NV kho
    participant UI as UI
    participant C as Controller
    participant DB as CSDL
    NVK->>UI: Chọn biến thể, nhập số lượng, lý do (nhập kho / hàng trả / hỏng / điều chỉnh)
    UI->>C: Gửi phiếu kho
    C->>C: Kiểm tra số lượng hợp lệ
    C->>DB: Cập nhật tonThuc, ghi BienDongKho
    DB-->>C: Tồn kho mới
    C-->>UI: Trả tồn kho mới
    UI-->>NVK: Hiển thị tồn kho, cảnh báo sắp hết
```

**S19b. Phiếu chiết hàng (lát 13)** – chiết chai gốc của cửa hàng thành ống nhỏ, không nhập chiết từ bên ngoài.

```mermaid
sequenceDiagram
    autonumber
    actor NVK as NV kho
    participant UI as UI
    participant C as Controller
    participant DB as CSDL
    NVK->>UI: Chọn chai nguồn, số chai mở (thường 1)
    UI->>C: Lấy các biến thể chiết gắn với chai nguồn
    C->>DB: Đọc BienThe có bienTheNguon = chai nguồn
    DB-->>C: Danh sách cỡ chiết
    C-->>UI: Cỡ chiết + số ống gợi ý (100 ml → 9 ống 10 ml)
    NVK->>UI: Sửa số ống theo thực tế, ghi chú hao hụt
    UI->>C: Gửi phiếu chiết
    C->>DB: Khóa chai nguồn và các biến thể chiết
    C->>C: Kiểm tra số chai ≤ còn lại, tổng ml chiết ≤ ml chai mở
    alt hợp lệ
        C->>DB: Chai nguồn tonThuc − số chai, ghi BienDongKho XUAT_CHIET
        C->>DB: Mỗi cỡ chiết tonThuc + số ống, ghi BienDongKho NHAP_CHIET (cùng maPhieu)
        C-->>UI: Tồn mới của chai nguồn và hàng chiết
    else không hợp lệ
        C-->>UI: Báo lỗi (không đủ chai, vượt dung tích)
    end
```

**S19c. Phiếu nhập kho theo chứng từ nhà cung cấp (lát 3, bổ sung 2026-11-17)** – một lần giao hàng = một phiếu nhiều dòng, chỉ quản lý **số lượng**.

```mermaid
sequenceDiagram
    autonumber
    actor NVK as NV kho
    participant UI as UI
    participant C as Controller
    participant DB as CSDL
    NVK->>UI: Nhập NCC, số + ngày chứng từ (không có chứng từ thì ghi nguồn hàng)
    NVK->>UI: Tìm sản phẩm, thêm từng dung tích hoặc cả sản phẩm
    NVK->>UI: Gõ số lượng thực nhận từng dòng (đã đếm, đối chiếu với chứng từ)
    UI->>C: Gửi phiếu nhập
    C->>C: Kiểm tra đầu phiếu, từng dòng (tồn tại, không trùng, không phải hàng chiết)
    C->>DB: Có phiếu nào cùng NCC + số chứng từ chưa?
    alt đã có
        C-->>UI: Báo "Chứng từ này đã nhập ở phiếu PN…"
    else chưa có
        C->>DB: Khóa các biến thể, tonThuc + số lượng
        C->>DB: Ghi PhieuNhap (mã PN…) + mỗi dòng 1 BienDongKho NHAP (cùng maPhieu)
        C-->>UI: Mã phiếu, tồn mới
        UI-->>NVK: Trang chi tiết phiếu, nút In phiếu
    end
```

### S20. Đóng gói, giao vận chuyển (UC22)

```mermaid
sequenceDiagram
    autonumber
    actor NVK as NV kho
    participant UI as UI
    participant C as Controller
    participant DB as CSDL
    NVK->>UI: Chọn đơn đã xác nhận, bấm Bắt đầu đóng gói
    UI->>C: Gửi yêu cầu
    C->>DB: DonHang = DANG_DONG_GOI
    C-->>UI: In phiếu đóng gói để soạn hàng
    NVK->>UI: Gửi kiện cho đơn vị vận chuyển, nhập đơn vị, mã vận đơn, phí ship thật
    UI->>C: Lưu vận đơn
    C->>DB: Lưu VanDon (CHO_LAY)
    C-->>UI: Trả phiếu giao
    UI-->>NVK: In phiếu giao, dán lên kiện
    NVK->>UI: Bàn giao cho shipper, bấm Đã bàn giao
    UI->>C: Gửi xác nhận bàn giao
    C->>DB: Trừ kho, DonHang = DANG_GIAO
    C-->>UI: Cập nhật xong
    alt khách bấm Đã nhận được hàng (S9) / NV bán hàng ghi khách lẻ báo đã nhận / đối soát COD (S17) / quá 5 ngày hệ thống tự xác nhận
        C->>DB: VanDon, DonHang = DA_GIAO (COD: ThanhToan = CHO_THU_HO; đối soát thì DA_DOI_SOAT)
    else shipper báo giao thất bại
        NVK->>UI: Bấm Giao thất bại / hoàn về, nhập lý do
        UI->>C: Gửi kết quả giao
        C->>DB: VanDon = HOAN_VE
    end
    C-->>UI: Cập nhật xong
    UI-->>NVK: Hiển thị trạng thái giao
```

> Không nối API đơn vị vận chuyển (đã thử GHN ở lát 12b rồi gỡ 2026-11-19 – môi trường thử không tự chuyển trạng thái, không chạy trọn
> vẹn trên máy cá nhân): nhân viên kho nhập mã vận đơn và tự chọn kết quả giao.


## 6. Kế hoạch lát cắt (mỗi lát một session, làm theo thứ tự)

Mỗi lát là một luồng chạy được từ giao diện tới CSDL (entity → repository → service → controller → trang React).

> **Đã đủ 13 lát (chốt 2026-11-20): không thêm lát mới.** Yêu cầu mới ghi thành "nâng cấp" của lát liên quan (dòng tiến độ ở mục 8,
> bảng API, danh sách quyết định), ví dụ gợi ý mã giảm giá = nâng cấp lát 5 / 6 / 10.

| Lát | Phạm vi | Use case | Trình tự | Lớp / bảng mới |
|---|---|---|---|---|
| 0 | Khung dự án MVC, kết nối MySQL | – | – | – |
| **1** | **Nền tảng + tài khoản**: JWT, phân quyền, xử lý lỗi, đăng ký, đăng nhập, xem / sửa thông tin, đổi mật khẩu, tài khoản chủ cửa hàng mặc định. *Nâng cấp bảo mật 2026-12-02 (đã làm): chống dò mật khẩu, token trong cookie HttpOnly – xem mục 8* | UC09 (trừ quên mật khẩu), UC08 (phần thông tin) | S1, S2 | NguoiDung, VaiTro |
| 2 | Danh mục sản phẩm: quản trị thêm / sửa / ẩn / xóa sản phẩm, biến thể, ảnh, danh mục, thương hiệu; khách xem, tìm, lọc, chi tiết | UC12, UC01 | S3, S12 + sơ đồ hoạt động 2.4 | DanhMuc, ThuongHieu, SanPham, BienThe, HinhAnh, NongDo, GioiTinh |
| 3 | Tồn kho: phiếu nhập kho nhiều dòng theo chứng từ NCC (bổ sung 2026-11-17), kiểm kê, hàng hỏng, cảnh báo sắp hết | UC21 | S19, S19c + hoạt động 2.5 | BienDongKho, LoaiBienDong, PhieuNhap (R27) |
| 4 | Giỏ hàng, yêu thích | UC04, UC03 | S6, S5 | GioHang, MucGioHang, YeuThich |
| 5 | Đặt hàng COD + chuyển khoản QR + mã giảm giá + sổ địa chỉ; giữ hàng, tác vụ hủy đơn quá hạn | UC10, UC13, UC08 (địa chỉ) | S7, S12, S2 | DiaChi, MaGiamGia, DonHang, MucDonHang, ThanhToan, LichSuTrangThaiDon, các enum đơn / thanh toán |
| 6 | Xử lý đơn, tạo đơn tại quầy, đóng gói, giao vận (vận đơn nhập tay trước) | UC17, UC18, UC22 | S16, S20 | VanDon, TrangThaiVD |
| 7 | Theo dõi, hủy đơn; đối soát chuyển khoản và COD | UC05, UC19 | S9, S17 | – |
| 8 | Email: quên mật khẩu, xác nhận đơn, báo trạng thái | UC09 (phần còn lại) | S1 | – |
| 9 | Đổi trả, hoàn tiền | UC06, UC20 | S10, S18 + hoạt động 2.3 | YeuCauDoiTra, HinhThucDT, TrangThaiDT, KetQuaKT |
| 10 | Đánh giá, nội dung, gợi ý mùi hương | UC07, UC15, UC02 | S11, S14, S4 | DanhGia, Banner, BaiViet, LoaiBaiViet |
| 11 | Quản lý người dùng, báo cáo | UC14, UC16 | S13, S15 | – |
| 12 | VNPay (IPN qua ngrok, hoàn tiền) – lát 12a. Lát 12b (GHN) đã làm rồi **gỡ bỏ 2026-11-19**, xem ghi chú dưới bảng | UC11 | S8 | – |
| 13 | Hàng chiết: chiết từ chai gốc (phiếu chiết hàng) + không đổi trả (hủy đơn giữ nguyên quy tắc chung) | UC21, UC12, UC06, UC10 | S19b, S12, S10 | R26 `BienThe.bienTheNguon`; `LoaiBienDong` XUAT_CHIET / NHAP_CHIET, `BienDongKho.maPhieu`; `DanhMuc.choPhepDoiTra`, `MucDonHang.doiTraDuoc` |


> Số S trong bảng là số mục ở **mục 5** (S1 = Đăng ký, đăng nhập…; xem tiêu đề từng sơ đồ).

### Lát 12b – GHN: đã bỏ (2026-11-19)

Đã làm 12b-1 / 12b-2 / 12b-3 (địa chỉ chọn theo danh mục GHN, cân nặng biến thể, tạo / in / tra cứu / hủy vận đơn GHN, phí ship GHN) rồi
**gỡ toàn bộ** theo yêu cầu người dùng: GHN môi trường thử không tự chuyển trạng thái giao, không gửi trạng thái về máy cá nhân, và chặn
một số phường / xã đã sáp nhập – luồng không chạy trọn vẹn, khó hiểu. Web quay về luồng lát 5 / 6: địa chỉ gõ tay (tỉnh / thành, phường / xã,
số nhà), phí ship cố định + miễn phí từ 1 triệu, kho nhập vận đơn tay, tự chọn kết quả giao. **Không đề xuất lại tích hợp vận chuyển.**
Bản sao lưu code / tài liệu / 4 bảng CSDL trước khi gỡ: `D:\HALU perfume\sao-luu\truoc-xoa-ghn-2026-11-19\`.

## 7. Lát 1 – chi tiết công việc

**Mục tiêu:** đăng ký, đăng nhập bằng JWT; mỗi API biết ai đang gọi và vai trò gì; trang quản trị chỉ nhân viên / chủ cửa hàng vào được.

Backend
1. Thêm thư viện JWT vào `pom.xml` (ví dụ `io.jsonwebtoken:jjwt-*`, hoặc `spring-boot-starter-oauth2-resource-server` dùng khóa HS256).
2. `model.enums.VaiTro`; `model.entity.NguoiDung` đúng sơ đồ lớp (`email` duy nhất, `matKhauHash` mã hóa BCrypt, `dangHoatDong` mặc định true, `ngayTao`).
3. `repository.NguoiDungRepository`: `findByEmail`, `existsByEmail`.
4. `security`: tạo / kiểm token (khóa và thời hạn lấy từ `app.jwt.secret`, `app.jwt.expiration-minutes`), bộ lọc đọc header `Authorization` (*từ nâng cấp bảo mật 2026-12-02: đọc cookie `halu_token`*).
5. `config.SecurityConfig`: không dùng session; mở công khai `POST /api/auth/**` và các `GET` xem sản phẩm / nội dung (cho các lát sau); `/api/quan-tri/**` cần vai trò khác `KHACH_HANG`; còn lại cần đăng nhập. CORS cho `http://localhost:3000`.
6. `exception.GlobalExceptionHandler`: trả `{ "thongBao": "...", "chiTiet": {...} }` cho lỗi kiểm tra dữ liệu, sai đăng nhập, không có quyền, không tìm thấy.
7. DTO: `DangKyRequest(hoTen, email, soDienThoai, matKhau)`, `DangNhapRequest(email, matKhau)`, `DangNhapResponse(token, hoTen, vaiTro)`, `NguoiDungResponse`, `CapNhatThongTinRequest`, `DoiMatKhauRequest`.
8. `service.TaiKhoanService`: đăng ký (email chưa có → mã hóa mật khẩu → lưu với `KHACH_HANG`); đăng nhập (tìm theo email → tài khoản còn hoạt động → đúng mật khẩu → trả token); cập nhật thông tin; đổi mật khẩu (kiểm mật khẩu cũ).
9. Controller: `POST /api/auth/dang-ky`, `POST /api/auth/dang-nhap`, `GET /api/tai-khoan/toi`, `PUT /api/tai-khoan/toi`, `PUT /api/tai-khoan/mat-khau`.
10. Khi khởi động, nếu chưa có `CHU_CUA_HANG` thì tạo từ `app.admin.email`, `app.admin.password` (thêm 2 dòng này vào `application-local.properties` và file `.example`).

Frontend
1. Trang `DangNhap`, `DangKy`, `TaiKhoan` (xem / sửa thông tin, đổi mật khẩu).
2. `store`: lưu token, họ tên, vai trò (localStorage) (*từ nâng cấp bảo mật 2026-12-02: chỉ họ tên, vai trò; token ở cookie HttpOnly*); đầu trang hiện tên và nút Đăng xuất.
3. Chặn đường `/quan-tri`: chưa đăng nhập hoặc là `KHACH_HANG` thì chuyển đi.
4. `axiosClient`: gặp 401 thì xóa token, chuyển về `/dang-nhap` (sửa lỗi L-04: mang theo lý do để trang Đăng nhập hiện; gặp 403 thì hỏi lại vai trò – L-07).

Ngoài phạm vi lát 1: quên mật khẩu qua email (lát 8), sổ địa chỉ (lát 5).

**Xong lát 1 khi:** đăng ký được → đăng nhập nhận token → `GET /api/tai-khoan/toi` trả đúng người; sai mật khẩu báo lỗi rõ ràng;
tài khoản chủ cửa hàng vào được `/quan-tri`, khách thì không; bảng `nguoi_dung` có trong `halu_perfume`.

## 8. Tiến độ (cập nhật cuối mỗi session)

- [x] **Lát 0** – Khung dự án MVC (backend Spring Boot 4.1.2 + frontend React/Vite), kết nối MySQL `halu_perfume` chạy được.
- [x] **Lát 1** – Nền tảng + tài khoản: JWT, phân quyền theo vai trò, lỗi thống nhất, đăng ký / đăng nhập / xem, sửa thông tin / đổi mật khẩu, tự tạo chủ cửa hàng; trang `DangNhap`, `DangKy`, `TaiKhoan`, chặn `/quan-tri`.
  - [x] **Lát 1 nâng cấp bảo mật (làm 2026-12-02)** – 2 việc người dùng chọn (đã bỏ: mật khẩu mạnh hơn, đăng nhập 2 bước, header bảo mật,
    nhật ký bảo mật). Chạy trọn trên local, không thư viện / dịch vụ ngoài, **không đổi CSDL**.
    **(1) Chống dò mật khẩu** – `security.GioiHanThu` (bộ đếm trong bộ nhớ, cửa sổ trượt, 10 phút dọn một lần; khởi động lại backend thì đếm lại).
    - Theo email (chữ thường): sai **5 lần / 15 phút** → **tạm khóa đăng nhập 15 phút**, kể cả gõ đúng mật khẩu; đếm cả email chưa đăng ký;
      đăng nhập đúng xóa bộ đếm; hết khóa đếm lại từ đầu. Lần sai thứ 5 vẫn trả 401, từ lần thứ 6 trả 429.
    - Theo máy (IP): đăng nhập **20 / phút**, đăng ký **10 / giờ**, quên mật khẩu **10 / giờ** (đếm mọi lần gọi tới controller; lỗi nhập liệu
      `@Valid` không tính). IP: `security.DiaChiMay` – chỉ tin `X-Forwarded-For` khi yêu cầu đến từ chính máy (proxy Vite `xfwd: true`), lấy
      **phần tử cuối** (do proxy thêm) nên tự ghi IP giả phía trước không lách được.
    - Quên mật khẩu: thêm **3 thư / giờ / email** (`QuenMatKhauService`, sau quy tắc 60 giây); quá thì không gửi, vẫn trả cùng câu.
    - Bị chặn → **429** `{thongBao}` + header `Retry-After` (`exception.QuaNhieuYeuCauException`): "Bạn đã nhập sai quá 5 lần. Vui lòng thử lại sau
      N phút." / "Bạn thao tác quá nhanh, vui lòng thử lại sau ít phút.". Frontend hiện ở khung lỗi chung, giữ ô đã nhập (sẵn có).
    - Cấu hình `app.bao-mat.*` trong `application.properties`: `sai-toi-da`, `sai-trong`, `thoi-gian-khoa` (Duration: `30s`, `15m`),
      `dang-nhap-moi-phut`, `dang-ky-moi-gio`, `quen-mat-khau-moi-gio`, `thu-quen-mat-khau-moi-gio`, `cookie-secure`.
    **(2) Token trong cookie HttpOnly** – `security.CookieDangNhap`: `halu_token=<JWT>; HttpOnly; SameSite=Lax; Path=/api; Max-Age = app.jwt.expiration-minutes`
    (chưa `Secure` vì localhost là http – bật `app.bao-mat.cookie-secure=true` khi có HTTPS).
    - Đăng nhập / đăng ký / đổi mật khẩu gửi `Set-Cookie`; **JSON không còn `token`** (`DangNhapResponse(hoTen, vaiTro)`; đổi mật khẩu trả `{thongBao}`,
      bỏ `DoiMatKhauResponse`). Service trả `TaiKhoanService.CoToken<T>(token, noiDung)`, controller ghi cookie. Đặt lại mật khẩu không đăng nhập luôn (giữ như cũ).
    - `SecurityConfig`: token **chỉ đọc từ cookie** (header `Authorization` bị bỏ qua), vẫn bỏ qua ở `/api/auth/**`. Token trong cookie bị từ chối
      (sai, hết hạn, cấp trước lần đổi mật khẩu, tài khoản bị khóa) → 401 **và xóa cookie** (`JsonLoiBaoMat`), để trang công khai không bị 401 mãi.
    - Chống giả mạo yêu cầu: `SameSite=Lax` + bộ lọc `security.KiemTraNguonGoc` – POST/PUT/PATCH/DELETE vào `/api/**` có `Origin` khác
      `app.frontend-url` → 403 (cổng localhost khác cũng bị chặn: SameSite coi mọi cổng localhost là cùng site). Không có `Origin` (curl) thì cho qua.
      GET không kiểm → IPN VNPay không ảnh hưởng.
    - API mới `POST /api/auth/dang-xuat` → 204, xóa cookie.
    - Frontend: `store/phienLuuTru.js` (đọc / lưu / xóa phiên: chỉ `hoTen`, `vaiTro`); `axiosClient` bỏ gắn header; `useAuth().dangXuat()` gọi
      `/auth/dang-xuat`; bỏ `doiToken`; `GioHangContext`, `YeuThichContext` dùng `daDangNhap = !!phien`. Phiên kiểu cũ (còn khóa `token` trong
      `localStorage`) bị xóa khi mở trang → khách đăng nhập lại một lần.
    - Sửa kèm: trang Đăng nhập chỉ chuyển trang một chỗ (`<Navigate>` theo vai trò) – trước đây gọi thêm `navigate()` nên nhân viên đăng nhập xong
      bị đưa về trang chủ thay vì `/quan-tri`.
    **Đã kiểm tra:** JUnit `GioiHanThuTest` BM-01…05 (đồng hồ giả) + `BaoMatTest`, `TienIchTest` đạt; API trên 8081 + `halu_test` (khóa đặt 20 giây)
    31/31 mục đạt (cookie, Authorization bị bỏ qua, cookie hỏng bị xóa, Origin lạ 403, đổi mật khẩu → cookie cũ 401, đăng xuất, khóa theo email cả
    email chưa đăng ký, hết khóa, đúng mật khẩu xóa đếm, 20 / phút theo IP, IP giả không lách được, đăng ký, quên mật khẩu, IPN 200);
    thư quên mật khẩu thứ 4 trong giờ không gửi (log); Chrome headless qua `localhost:3000` 12/12 (dọn phiên cũ, đăng nhập vào `/quan-tri`,
    `localStorage` không có token, `document.cookie` không thấy token, tải lại vẫn đăng nhập, API quản trị 200, đăng xuất xóa cookie → 401).
  - [x] **(Lát 1 sửa lỗi L-04 – phát hiện 2026-12-04 khi kiểm thử hệ thống HT-10, HT-96; ĐÃ SỬA 2026-12-04, kèm L-03)** Tài khoản bị khóa hoặc phiên đăng nhập
    hết hạn: người đang mở web bị đưa về `/dang-nhap` nhưng **không có câu nào báo lý do**. Nguyên nhân: `api/axiosClient.js` gặp 401 thì xóa phiên
    và chuyển thẳng về `/dang-nhap`, bỏ mất `thongBao` của máy chủ. Cần sửa: mang lý do theo khi chuyển trang (VD lưu `thongBao` của lỗi 401 vào
    `sessionStorage`), trang Đăng nhập hiện "Tài khoản đã bị khóa, vui lòng liên hệ cửa hàng" / "Phiên đăng nhập đã hết hạn, vui lòng đăng nhập lại".
    Có thể làm cùng L-03 (`JsonLoiBaoMat` trả câu riêng cho trường hợp đổi mật khẩu / bị khóa / hết hạn). Sửa xong chạy lại HT-10, HT-96.
    **Đã sửa (2026-12-04):**
    - **L-03** (câu "Mật khẩu đã được thay đổi…" không tới người dùng): nguyên nhân thật là `InvalidBearerTokenException` chỉ nhận mô tả ASCII,
      câu tiếng Việt bị thay bằng "Invalid token". Thêm lớp lỗi `security.MatKhauDaDoiException` (converter ném khi token cấp trước lần đổi mật khẩu);
      `JsonLoiBaoMat` trả đúng câu đó (401, xóa cookie). Các mô tả `InvalidBearerTokenException` còn lại đổi sang tiếng Anh (chỉ để ghi log).
    - **L-04:** `axiosClient` gặp 401 thì lưu lý do vào `sessionStorage` (`phienLuuTru.ghiLyDoDangXuat`) trước khi về `/dang-nhap`; trang Đăng nhập
      hiện một lần (khung cam) rồi xóa: "Tài khoản đã bị khóa, vui lòng liên hệ cửa hàng" / "Mật khẩu đã được thay đổi, vui lòng đăng nhập lại" /
      "Phiên đăng nhập đã hết hạn…". Cookie hết hạn cùng lúc với token nên trình duyệt không gửi gì, máy chủ chỉ báo "Bạn cần đăng nhập" – người
      đang có phiên thì trang đổi thành "Phiên đăng nhập đã hết hạn, vui lòng đăng nhập lại". Trang gọi nhiều API cùng lúc: chỉ lỗi đầu tiên (mang lý do
      thật) được ghi, các lỗi sau không ghi đè.
    - Kiểm lại (8081 + `halu_test`, giao diện thử 3001, Chrome headless): HT-10, HT-96 đạt; thêm: đổi mật khẩu ở máy khác → máy cũ thấy câu L-03;
      cookie hết hạn tự nhiên → "Phiên đăng nhập đã hết hạn…"; khách chưa đăng nhập không thấy câu báo; tải lại trang Đăng nhập thì câu báo ẩn.
      JUnit DV-49 sửa theo lớp lỗi mới (55/55 đạt).
- [x] **Lát 2** – Danh mục sản phẩm: DanhMuc, ThuongHieu, SanPham, BienThe, HinhAnh, NongDo, GioiTinh; quản trị thêm / sửa / ẩn / xóa
  sản phẩm + biến thể (lưu cùng một form), ảnh (tải, ảnh chính, xóa), danh mục, thương hiệu (logo); khách tìm, lọc, sắp xếp, phân trang, xem chi tiết;
  trang `DanhSachSanPham`, `ChiTietSanPham`, trang chủ có sản phẩm mới; quản trị `QuanLySanPham`, `SuaSanPham`, `QuanLyDanhMuc`, `QuanLyThuongHieu`.
  - [x] **(Lát 2 nâng cấp 2026-11-26, người dùng yêu cầu) Gợi ý khi gõ ở ô tìm đầu trang**: gõ từ 2 ký tự → sau 250ms hiện tối đa 6 nước hoa
    thả xuống ngay dưới ô (`components/OTimKiem.jsx`, thay form tìm cũ trong `KhachHangLayout`). Mỗi gợi ý: **ảnh**, thương hiệu, **tên**,
    **giá dung tích nhỏ nhất → giá dung tích lớn nhất** kèm số ml ("400.000 ₫ (10 ml) – 3.200.000 ₫ (100 ml)"; một dung tích thì "450.000 ₫ · 50 ml"),
    "Hết hàng" nếu hết. Bấm gợi ý → trang chi tiết; phím ↑ / ↓ chọn, Enter mở gợi ý đang chọn, không chọn thì sang `/san-pham?tuKhoa=` như cũ;
    cuối danh sách "Xem tất cả N kết quả cho “…”"; không có thì báo "Không tìm thấy nước hoa nào cho “…”". Dùng lại API tìm kiếm
    `/api/san-pham?tuKhoa&kichThuoc=6` (cùng cách khớp tên / thương hiệu / nhóm hương); `SanPhamTomTatResponse` thêm
    `dungTichNho, giaDungTichNho, dungTichLon, giaDungTichLon` (dung tích nhỏ / lớn nhất **đang bán**, giá hiện tại – có khuyến mãi thì giá khuyến mãi).
    Điện thoại: hộp tìm trải gần hết bề ngang ngay dưới đầu trang.
- [x] **Lát 3** – Tồn kho: BienDongKho, LoaiBienDong; phiếu nhập kho / hàng hỏng (kèm ảnh) / kiểm kê, lịch sử kho, cảnh báo sắp hết
  (**bổ sung 2026-11-17: phiếu nhập kho nhiều dòng theo chứng từ NCC** – PhieuNhap, S19c, trang `DanhSachPhieuNhap`, `LapPhieuNhap`,
  `ChiTietPhieuNhap` có In; thay phiếu nhập 1 biến thể; xem quyết định "(Lát 3 bổ sung)" cuối mục 8)
  (trang `QuanLyTonKho`, `LichSuKho`, thẻ cảnh báo ở `TongQuan`); `KhoService` có sẵn `giuHang`, `nhaHang`, `xuatKho`, `nhapTra` cho lát 5, 6, 9.
- [x] **Lát 4** – Giỏ hàng, yêu thích: GioHang, MucGioHang, YeuThich; thêm / sửa số lượng / xóa / xóa hết (kiểm tra còn hàng,
  giới hạn mỗi sản phẩm), giỏ tạm cho khách vãng lai + gộp sau đăng nhập; trái tim ở thẻ sản phẩm và trang chi tiết;
  trang `GioHang` (`/gio-hang`), `YeuThich` (`/yeu-thich`), số trên biểu tượng giỏ ở đầu trang. Nút "Đặt hàng" để sẵn, mở ở lát 5.
- [x] **Lát 5** – Đặt hàng COD + chuyển khoản QR, mã giảm giá, sổ địa chỉ: DiaChi, MaGiamGia, DonHang, MucDonHang, ThanhToan,
  LichSuTrangThaiDon, KenhBan, TrangThaiDon, TrangThaiTT, PhuongThuc, LoaiGiam; giữ hàng khi đặt, tác vụ tự hủy đơn trả trước quá hạn
  (`scheduler.HuyDonQuaHanScheduler`); trang `SoDiaChi` (`/tai-khoan/dia-chi`), `DatHang` (`/dat-hang`), `ChiTietDonHang` (`/don-hang/:maDon`,
  có VietQR + đếm ngược); quản trị `QuanLyMaGiamGia` (`/quan-tri/ma-giam-gia`); nút "Đặt hàng" ở giỏ đã mở.
  **Nâng cấp 2026-11-20 – gợi ý mã giảm giá:** mã có cờ "Gợi ý cho khách" (`MaGiamGia.congKhai`, mã cũ = mã riêng); giỏ hàng có một dòng
  gợi ý (mã tốt nhất dùng được / mua thêm bao nhiêu để dùng mã), trang đặt hàng có danh sách mã đủ / gần đủ điều kiện với nút **Dùng**
  (`components/GoiYMaGiamGia.jsx`). Cùng đợt: lát 6 (đơn tại quầy) và lát 10 (banner gắn mã) – xem quyết định "(Lát 5 / 6 / 10 nâng cấp)".
  - [x] **(Lát 5 sửa lỗi – phát hiện 2026-12-02 khi chạy kiểm thử tích hợp; ĐÃ SỬA 2026-12-02 theo cách (a))** Hai lỗi cùng một nguyên nhân, xem trang
    "Lỗi phát hiện" trong `D:\HALU perfume\HALU-kiem-thu.xlsx`:
    - **L-01 – Bán vượt tồn khi nhiều khách đặt CÙNG LÚC (nghiêm trọng, TH-33):** món còn 1 chai, 3 khách bấm "Đặt hàng" đồng thời → cả 3 đơn
      được tạo, mỗi đơn ghi 1 dòng `GIU_HANG` nhưng `dangGiu` cuối cùng chỉ = 1 (ghi đè lẫn nhau). Đặt lần lượt thì vẫn chặn đúng (TH-60 đạt).
    - **L-02 – Mã giảm giá bị dùng quá lượt (TH-59):** mã `soLuot = 1`, 3 khách dùng cùng lúc → cả 3 đơn được giảm, `daDung` chỉ ghi 1.
    - **Nguyên nhân:** `KhoService.khoaBienThe` và `MaGiamGiaService.dungMa` có khóa dòng (`SELECT … FOR UPDATE`, khóa chặn đúng), nhưng
      biến thể / mã đã nằm sẵn trong bộ nhớ của Hibernate (nạp từ giỏ hàng, lúc xem trước) nên kết quả câu khóa không cập nhật đối tượng;
      `entityManager.refresh(...)` ngay sau đó là câu đọc thường, mà MySQL mặc định **REPEATABLE READ** trả "ảnh chụp" lúc giao dịch bắt
      đầu → giao dịch sau vẫn thấy `dangGiu` / `daDung` cũ. (Xem bằng log SQL: 3 luồng cùng `for update`, sau đó mỗi luồng `update bien_the
      set dang_giu=1`.)
    - **Cách sửa đề xuất (chọn 1):** (a) đặt mức cô lập READ COMMITTED cho kết nối – `spring.datasource.hikari.transaction-isolation=TRANSACTION_READ_COMMITTED`
      trong `application.properties` (gọn nhất, sửa cả hai lỗi và mọi chỗ khóa khác); hoặc (b) trong `khoaBienThe` / `dungMa`: `entityManager.detach(...)`
      đối tượng trước khi chạy câu khóa rồi dùng luôn kết quả câu khóa, bỏ `refresh`. Không đổi API, không đổi giao diện.
    - **Chỗ dùng chung cần chạy lại sau khi sửa:** mọi nơi gọi `khoaBienThe` – đặt hàng web (lát 5), đơn tại quầy / Zalo, đơn đổi hàng (lát 6, 9),
      phiếu nhập / hàng hỏng / kiểm kê (lát 3), phiếu chiết (lát 13); `dungMa` – đặt hàng web và tại quầy.
    - **Xong khi:** chạy lại kịch bản tích hợp (backend thử 8081 + `halu_test`): TH-33 (3 khách cùng lúc món còn 1 → đúng 1 đơn), TH-59 (mã 1 lượt
      → đúng 1 đơn được giảm), TH-60 và các TH đặt hàng / kho khác vẫn đạt; 50 test JUnit vẫn đạt; cập nhật trạng thái TH-33, TH-59 và
      trang "Lỗi phát hiện" trong file Excel; đánh dấu mục này.
    - **Đã sửa (2026-12-02):** chọn cách (a) – thêm `spring.datasource.hikari.transaction-isolation=TRANSACTION_READ_COMMITTED` vào
      `application.properties` (áp cho mọi giao dịch, cả backend 8080 của người dùng sau khi tự khởi động lại); code khóa giữ nguyên
      (`khoaBienThe`, `dungMa`, `traLuot` vẫn khóa rồi refresh), chỉ thêm chú thích giải thích vì sao cần READ COMMITTED.
      **Quy tắc từ nay:** không đổi mức cô lập về REPEATABLE READ; chỗ khóa mới cũng theo mẫu "câu khóa + refresh".
      Kiểm lại: 50 test JUnit đạt; chạy lại toàn bộ 60 tình huống tích hợp (8081 + `halu_test`, đã xóa) **60/60 đạt** (TH-33: 1 đơn thành công,
      2 đơn 409 "tạm hết hàng", giữ 1; TH-59: 1 đơn được giảm, 2 đơn 400 hết lượt, CSDL ghi 1 lượt); chạy riêng "3 khách cùng lúc món còn 1"
      thêm 5 lần – cả 5 lần đúng.
- [x] **Lát 6** – Xử lý đơn, đơn tại quầy, đóng gói, giao vận: VanDon, TrangThaiVD; NV bán hàng xác nhận / hủy (nhả hàng, trả lượt mã);
  NV kho đóng gói → nhập vận đơn tay → bàn giao (trừ kho) → đã giao (COD: CHO_THU_HO) / hoàn về → nhận lại hàng (nhập lại kho, đơn hủy);
  tạo đơn tại quầy / Zalo / Facebook (gắn tài khoản khách hoặc khách lẻ, nhận tại quầy đi thẳng tới DA_GIAO); in phiếu đóng gói / phiếu giao;
  trang `QuanLyDonHang` (`/quan-tri/don-hang`, thẻ đếm theo trạng thái), `ChiTietDonQuanTri` (`/quan-tri/don-hang/:id`),
  `TaoDonTaiQuay` (`/quan-tri/don-hang/moi`); thẻ "Đơn cần xử lý" ở `TongQuan`; khách thấy mã vận đơn ở trang đơn.
  **Nâng cấp 2026-11-20:** form tạo đơn tại quầy gợi ý mã công khai theo tạm tính (tự cập nhật khi thêm / bớt hàng), bấm **Dùng** để điền mã.
  - [x] **(Lát 6 sửa lỗi L-05 – phát hiện 2026-12-04, HT-50; ĐÃ SỬA 2026-12-04, mức thấp)** Trang `QuanLyDonHang` **không có ô lọc theo ngày đặt**
    (API `GET /api/quan-tri/don-hang` đã nhận `tuNgay`, `denNgay`). Cần sửa: thêm 2 ô ngày (từ – đến) vào thanh lọc, giữ trên URL như các bộ lọc khác.
    Sửa xong chạy lại HT-50.
    **Đã sửa:** thanh lọc thêm "Đặt từ … đến …" (tính cả hai ngày, giữ trên URL `?tuNgay=&denNgay=`, ô này giới hạn theo ô kia). Thẻ đếm theo trạng thái
    vẫn đếm mọi ngày. Kiểm lại HT-50 đạt (lọc 20/11 – 21/11 khớp CSDL, đơn 23:30 ngày 21/11 vẫn có, tải lại giữ bộ lọc).
  - [x] **(Lát 6 sửa lỗi L-06 – phát hiện 2026-12-04, HT-55, CN-17; ĐÃ SỬA 2026-12-04)** Bán tại quầy (kênh Cửa hàng, khách lấy hàng ngay): tạo đơn,
    giao ngay, trừ kho đúng nhưng **không in được hóa đơn** cho khách – trang chi tiết đơn quản trị chỉ có "In phiếu đóng gói" và "In phiếu giao"
    (cần vận đơn); khách có tài khoản chỉ nhận hóa đơn qua email. Cần sửa: thêm nút **"In hóa đơn"** cho đơn kênh `CUA_HANG` (dùng lại khung in
    phiếu: tên shop, mã đơn, thời gian, khách, dòng hàng, giảm giá, tổng, cách thanh toán). Sửa xong chạy lại HT-55, CN-17.
    **Đã sửa:** `ChiTietDonQuanTri` có nút **"In hóa đơn"** cho đơn kênh `CUA_HANG` chưa hủy (mọi nhân viên xem được đơn). Hóa đơn: "HALU Perfume –
    Hóa đơn bán hàng", mã đơn, thời gian, khách + SĐT (địa chỉ nếu giao đi), bảng sản phẩm / SL / đơn giá / thành tiền, tạm tính, giảm giá (mã), phí giao
    (nếu có), tổng cộng, cách trả (COD nhận tại quầy = "Tiền mặt") – chỉ ghi "Đã thanh toán" / "Chưa thanh toán" / "Đã hoàn tiền" (không ghi trạng thái
    nội bộ như "Shipper đã thu tiền"), lời cảm ơn. Dùng chung khung in `.phieu-in`. Không đổi API. Kiểm lại HT-55 đạt (đơn web không có nút này).
- [x] **Lát 7** – Theo dõi, hủy đơn, đối soát: khách xem "Đơn hàng của tôi" (thẻ theo nhóm trạng thái, phân trang), thanh tiến trình đơn,
  tự hủy đơn chờ xác nhận (chọn lý do, nhả hàng, trả lượt mã); NV bán hàng đối soát chuyển khoản (khớp → DA_THANH_TOAN + tự xác nhận đơn)
  và COD / tiền két (khớp → DA_DOI_SOAT), cả lượt nhiều đơn hoặc từng đơn; trang `DonHangCuaToi` (`/don-hang`, link ở đầu trang và Tài khoản),
  quản trị `DoiSoat` (`/quan-tri/doi-soat`, menu "Đối soát"), thẻ "Chờ đối soát" ở `TongQuan`, nút "Đã nhận chuyển khoản / Đối soát tiền COD"
  ở `ChiTietDonQuanTri`. Đã thử API thật (24 kiểm tra đạt).
- [x] **Lát 8** – Email: quên mật khẩu (`MaDatLaiMatKhau`, link có hạn 30 phút, dùng 1 lần), đổi / đặt lại mật khẩu thì token cũ hết hiệu lực
  (`NguoiDung.matKhauDoiLuc`) và gửi email báo; email đơn hàng: đặt hàng (chuyển khoản kèm QR + hạn), xác nhận (kể cả khi đối soát chuyển khoản),
  đang giao (đơn vị + mã vận đơn + tiền thu hộ), đã giao / hóa đơn tại quầy, hủy (NV hủy, khách hủy, quá hạn, hàng hoàn về);
  trang `QuenMatKhau` (`/quen-mat-khau`, link ở trang Đăng nhập), `DatLaiMatKhau` (`/dat-lai-mat-khau?ma=`); thẻ "Email gửi khách" + nút gửi thử ở `TongQuan`
  (chủ cửa hàng). Đã thử API thật (38 kiểm tra đạt, chạy với `--app.mail.bat=false` nên chưa gửi thư thật qua Gmail).
- [x] **Lát 9** – Đổi trả, hoàn tiền: YeuCauDoiTra, MucDoiTra (mới), HinhThucDT, TrangThaiDT, KetQuaKT, BuocDoiTra; khách gửi yêu cầu cho đơn
  đã giao trong `app.doi-tra.so-ngay` (7) ngày (chọn chai + số lượng, đổi hàng / hoàn tiền, lý do, ảnh) → NV bán hàng duyệt (hướng dẫn gửi hàng) /
  từ chối → NV kho kiểm tra từng chai (nguyên vẹn nhập lại kho, hỏng ghi HONG) → NV bán hàng hoàn tiền (ThanhToan HOAN_TIEN, cộng `soTienHoan`)
  hoặc tạo đơn đổi hàng → HOAN_TAT; email mỗi bước; hoàn tiền đơn đã hủy mà cửa hàng đã nhận tiền (nút `HOAN_TIEN` ở chi tiết đơn);
  tác vụ `HetHanDoiTraScheduler` chuyển DA_GIAO hết hạn đổi trả → HOAN_TAT. Trang khách `GuiDoiTra` (`/don-hang/:maDon/doi-tra`),
  `DoiTraCuaToi` (`/doi-tra`), `ChiTietDoiTra` (`/doi-tra/:id`), khung "Đổi trả" ở trang đơn; quản trị `QuanLyDoiTra` (`/quan-tri/doi-tra`, menu
  "Đổi trả"), `ChiTietDoiTraQuanTri` (`/quan-tri/doi-tra/:id`), thẻ "Đổi trả cần xử lý" ở `TongQuan`. Đã thử API thật (35 kiểm tra đạt,
  `--app.mail.bat=false`); **chưa chạy thử tác vụ hết hạn đổi trả** (phải chờ 7 ngày hoặc đặt `so-ngay=0`, sẽ chuyển mọi đơn đã giao trong CSDL).
  - [x] **(Lát 9 nâng cấp 2026-11-20)** Khách chọn **hoàn tiền** cho đơn **COD / chuyển khoản** phải nhập **tài khoản nhận tiền**: ngân hàng + số
    tài khoản + chủ tài khoản, **hoặc** ảnh mã QR ngân hàng (hoặc cả hai) – khung "Tài khoản nhận tiền hoàn" ở `GuiDoiTra`; nhân viên thấy ở
    `ChiTietDoiTraQuanTri` (nút Chép số TK / tên, mở ảnh QR) ngay trong form hoàn tiền; khách thấy lại ở `ChiTietDoiTra`. Component mới
    `components/TaiKhoanNhanHoan.jsx`. **Email đổi trả rút còn 2 thư** (người dùng chốt): duyệt (hướng dẫn đóng gói chung + lời nhắn nhân viên)
    và đã hoàn tiền (số tiền, tài khoản che còn 4 số cuối, mã giao dịch); bỏ thư "đã nhận yêu cầu", "bị từ chối", "đổi hàng hoàn tất".
    Đã thử API trên CSDL riêng `halu_test` (cổng 8081, đã xóa CSDL và ảnh thử): 23 kiểm tra đạt, log email đúng 2 loại thư. **Chưa bấm thử giao diện** (chỉ `npm run build`).
  - [x] **(Lát 9 nâng cấp 2026-11-20, lần 2)** **Nơi khách gửi hàng trả về**: người nhận, SĐT, địa chỉ cửa hàng trong cấu hình
    `app.doi-tra.nhan-hang.*` (`application-local.properties`; địa chỉ = Đường Phan Tây Nhạc, Phường Xuân Phương, Quận Nam Từ Liêm, Hà Nội – như kho cũ);
    hiện trong email duyệt và khung "Gửi hàng về cửa hàng" ở `ChiTietDoiTra` (API `GET /api/doi-tra/noi-gui-ve`). Khách gửi qua đơn vị bất kỳ,
    chọn **người nhận trả cước**; phí gửi về cửa hàng trả khi nhận kiện, **không ghi vào hệ thống**. Đã thử: API trả đúng tiếng Việt, 23 kiểm tra cũ vẫn đạt.
  - [x] **(Lát 9 nâng cấp 2026-11-24)** Lý do gợi ý "Không còn nhu cầu"; **NV kho sửa kết quả kiểm tra ghi nhầm** (nút "Sửa kết quả kiểm tra" ở
    `ChiTietDoiTraQuanTri`, form điền sẵn số chai hỏng cũ + lý do bắt buộc): báo hỏng nhầm → chai nhập lại kho bán tiếp, báo nguyên vẹn nhầm →
    trừ khỏi tồn. Đã thử API trên `halu_test` (cổng 8081, đã xóa): 18 kiểm tra đạt (tồn 17 → 18 → 20 → 19 đúng từng bước, lịch sử kho ghi đúng loại).
    **Chưa bấm thử giao diện** (chỉ `npm run build`).
  - [x] **(Lát 9 nâng cấp 2026-11-26)** **Phí ship hoàn về**: NV kho nhập phí ship cửa hàng đã trả cho kiện hàng khách gửi về ngay khi ghi kết quả
    kiểm tra (bắt buộc, 0 = không mất phí), sửa được trong "Sửa kết quả kiểm tra"; hiện ở mục "Kho kiểm tra" của `ChiTietDoiTraQuanTri`. Lưu
    `YeuCauDoiTra.phiShipHoanVe` (cột mới) làm số liệu cho **thống kê chi phí hao hụt đổi trả** (2026-11-26: đã hiện ở Báo cáo, xem lát 11). Đã thử API trên `halu_test`:
    8 kiểm tra mới + 18 kiểm tra sửa kết quả đều đạt. **Chưa bấm thử giao diện** (chỉ `npm run build`).
  - [x] **(Lát 9 sửa lỗi 2026-11-26)** Thanh tiến trình ở `ChiTietDoiTra` (khách) hiện bước vừa xong là "đang chờ" (vd. kho đã nhận hàng mà
    bước 3 chưa tích). Nay: bước có thời điểm (`ngayTao`, `ngayDuyet`, `ngayKiemTra`, `ngayHoanTat`) = ✓, bước đầu tiên chưa có thời điểm = đang chờ.
- [x] **Lát 10** – Đánh giá, nội dung, gợi ý mùi hương: DanhGia, Banner, BaiViet, LoaiBaiViet (+ `DanhGia.TinhTrang`); khách đã mua và đã nhận
  hàng viết / sửa / xóa đánh giá (1–5 sao, 10–1000 ký tự; ~~chờ duyệt~~ → từ 2026-11-20 hiện ngay) ngay ở trang sản phẩm, xem điểm trung bình, số đánh giá theo sao, lọc theo sao;
  điểm hiện ở thẻ sản phẩm, trang chi tiết, sắp xếp "Đánh giá cao"; link "★ Đánh giá" ở trang đơn đã giao. Chủ cửa hàng duyệt / ẩn (`QuanLyDanhGia`,
  `/quan-tri/danh-gia`, thẻ "Đánh giá sản phẩm" ở `TongQuan`), quản lý banner (`QuanLyBanner`, `/quan-tri/banner`) và bài viết
  (`QuanLyBaiViet`, `SuaBaiViet` có xem trước, `/quan-tri/bai-viet`). Khách: banner chạy vòng ở trang chủ, mục "Được khách đánh giá cao",
  `GoiYMuiHuong` (`/goi-y`, 4 câu hỏi), `TinTuc` (`/tin-tuc`), `DocBaiViet` (`/bai-viet/:slug`), `HoiDap` (`/hoi-dap`), chân trang liệt kê trang
  chính sách / giới thiệu. Đã thử API thật (58 kiểm tra đạt, `--app.mail.bat=false`); **chưa bấm thử giao diện trên trình duyệt** (chỉ `npm run build`).
  **Nâng cấp 2026-11-20 – banner quảng cáo mã (R28):** form banner có ô chọn mã công khai; trang chủ hiện thẻ mã + mô tả + nút **Sao chép mã**
  trên banner (**UI-1 nâng cấp 2026-11-25:** bỏ thẻ mã và nút sao chép, chỉ còn dòng ưu đãi – xem mục 10); mã hết hạn / hết lượt / chưa tới ngày / thôi công khai thì banner tự ẩn, trang quản trị ghi "Tự ẩn: …".
- [x] **Lát 11** – Người dùng, báo cáo: chủ cửa hàng xem / tìm tài khoản (thẻ Khách hàng · Nhân viên · Bị khóa, lọc vai trò, số đơn mỗi tài khoản),
  tạo tài khoản nhân viên (mật khẩu ban đầu do chủ đưa trực tiếp, email báo tài khoản không kèm mật khẩu), đổi vai trò (email báo, hiệu lực ngay),
  khóa / mở khóa (đăng xuất ngay, đánh giá tạm ẩn – R18); không tự khóa / đổi vai trò chính mình. Báo cáo theo kỳ (7 ngày, 30 ngày, tháng này,
  tháng trước, năm nay, tự chọn ≤ 731 ngày): doanh thu thực = tiền đã về − đã hoàn, so với kỳ trước, biểu đồ cột theo ngày / tháng (SVG tự vẽ, có
  khung gợi ý + xem dạng bảng), theo kênh bán và cách thanh toán, đơn đặt theo trạng thái + tỉ lệ hủy, 10 sản phẩm bán chạy (trừ chai trả lại),
  khách mới / khách mua, tồn kho hiện tại, COD chưa đối soát; tải CSV. Trang `QuanLyNguoiDung` (`/quan-tri/nguoi-dung`), `ChiTietNguoiDung`
  (`/quan-tri/nguoi-dung/:id`), `BaoCao` (`/quan-tri/bao-cao`), menu "Người dùng", "Báo cáo", thẻ "30 ngày gần nhất" ở `TongQuan` (chủ cửa hàng).
  Đã thử API thật (57 kiểm tra đạt, `--app.mail.bat=false`), gồm R18 khóa / mở khóa trừ / cộng lại đánh giá; **chưa bấm thử giao diện trên trình duyệt** (chỉ `npm run build`).
  - [x] **(Lát 11 nâng cấp 2026-11-26, người dùng yêu cầu) Chi phí cửa hàng tự chịu** ở khu thẻ số liệu đầu trang Báo cáo: 3 thẻ "Chai hỏng do
    khách trả", "Phí ship hàng trả về" (cam khi còn yêu cầu kho chưa nhập phí), "Phí ship đơn miễn phí giao" + dòng tổng; thêm vào CSV. **Tính riêng,
    không trừ vào doanh thu thực** (chủ cửa hàng trả trực tiếp). Đã thử API trên `halu_test` (cổng 8081, đã xóa): 15 kiểm tra đạt. **Chưa bấm thử giao diện** (chỉ `npm run build`).
  - [x] **(Lát 11 sửa lỗi L-07 – phát hiện 2026-12-04, HT-83, CN-30; ĐÃ SỬA 2026-12-04, mức thấp)** Chủ cửa hàng đổi vai trò nhân viên (VD bán hàng → kho):
    máy chủ áp quyền mới ngay (vai trò đọc từ CSDL mỗi yêu cầu), nhưng **menu trái của nhân viên vẫn theo vai trò cũ** cho tới khi đăng nhập lại –
    các mục cũ mở ra không tải được dữ liệu (403). Nguyên nhân: `QuanTriLayout` lấy vai trò lưu trên trình duyệt lúc đăng nhập, không làm mới.
    Cần sửa: khi mở khung quản trị (và khi gặp 403) gọi `GET /api/tai-khoan/toi` để cập nhật `vaiTro` trong phiên; hoặc làm phiên cũ hết hiệu lực
    khi đổi vai trò. Sửa xong chạy lại HT-83, CN-30.
    **Đã sửa (cách 1, không đăng xuất nhân viên):** `useAuth().lamMoiPhien()` gọi `GET /api/tai-khoan/toi`, khác họ tên / vai trò thì cập nhật phiên;
    `QuanTriLayout` gọi mỗi lần chuyển trang; `axiosClient` gặp 403 thì phát sự kiện `halu:thieu-quyen` để `AuthContext` gọi lại. `YeuCauDangNhap`:
    nhân viên mở trang không đủ quyền thì về `/quan-tri` (trước đây về trang chủ khách). Kiểm lại HT-83 đạt (bán hàng → kho: bấm mục menu khác là
    menu đổi, nhãn "NV kho", mở lại Đối soát → về Tổng quan); thêm: NV đứng yên ở Tồn kho bị đổi sang bán hàng, thao tác kho gặp 403 → tự về Tổng quan, menu mới.
- [x] **Lát 12a** – VNPay (UC11, S8; **MoMo làm rồi bỏ 2026-12-01**, xem quyết định cuối mục 8): khách chọn VNPay ở trang đặt hàng (cổng chưa cấu hình khóa thì khóa lựa chọn), đặt xong
  được chuyển sang cổng; IPN (`/api/thanh-toan/vnpay/ipn`) kiểm chữ ký, số tiền → DA_THANH_TOAN, đơn tự xác nhận, email; thất bại thì ghi
  lý do, khách bấm "Thanh toán lại" (link mới) khi còn hạn 30 phút; trang `KetQuaThanhToan` (`/thanh-toan/ket-qua`, Return URL) hỏi backend rồi về
  trang đơn. Tiền về sau khi đơn đã hủy: ghi đã nhận, email khách, nhân viên chuyển khoản trả rồi bấm Hoàn tiền.
  **Đã bỏ 2026-12-02** tra cứu cổng khi IPN chưa tới và hoàn tiền qua API VNPay – **lỗi do môi trường sandbox của VNPay**: API `merchant_webapi` (querydr / refund) luôn lỗi – tra cứu trả 99 "Unexpected error" với mọi yêu cầu, hoàn tiền trả HTTP 500; đơn VNPay hoàn tay như chuyển khoản.
  Đã thử API trên CSDL riêng `halu_test` (39 kiểm tra đạt): VNPay khóa giả (ký link, IPN 97/04/01/00/02, trả muộn, hoàn bị từ chối)
  (lúc đó còn MoMo, đã thử với môi trường test MoMo). **Thử với khóa sandbox thật (2026-12-01 / 02, `halu_test` cổng 8081 + ngrok, đã xóa sau khi thử):**
  tài khoản sandbox đầu không gọi IPN (không sửa được IPN URL) → người dùng đăng ký tài khoản mới với IPN
  `https://sector-emotion-widow.ngrok-free.dev/api/thanh-toan/vnpay/ipn`. Với tài khoản mới: trả bằng thẻ test NCB (mã 00) → **VNPay tự gọi IPN**,
  đơn tự xác nhận, lưu mã GD; khách bấm Hủy (mã 24) → VNPay cũng gọi IPN, đơn ghi "Bạn đã hủy giao dịch", tạo được link thanh toán lại.
  Thử thêm bằng tham số VNPay đã ký: gửi lại IPN → 02, sửa số tiền → 97. **API tra cứu / hoàn tiền của VNPay sandbox không chạy (đã bỏ khỏi code 2026-12-02)** (querydr luôn trả 99
  "Unexpected error" kể cả sai chữ ký, refund trả HTTP 500; nhiều dự án khác gặp y hệt) → tra cứu dự phòng và hoàn tiền qua cổng chưa thử được với VNPay;
  HALU xử lý đúng khi lỗi (đơn giữ nguyên, hoàn tiền báo 409, không ghi gì). Chưa bấm thử giao diện trang HALU.
- [–] **Lát 12b – GHN**: làm 2026-11-19 rồi **gỡ bỏ cùng ngày** (xem "Lát 12b – GHN: đã bỏ" cuối mục 6 và ghi chú cuối mục 8).
- [x] **Lát 13 – Hàng chiết: chiết từ chai gốc + không đổi trả** (làm xong 2026-11-17, quyết định ở cuối mục 8; người dùng chốt 2026-11-16 / 17; 
  giữ tên lát 13, không gộp vào lát 3 / lát 9). Bối cảnh: hàng chiết (10 / 20 ml sang từ chai lớn) là **sản phẩm riêng thuộc danh mục "Chiết"**
  do quản trị tạo, mỗi cỡ là một biến thể / SKU riêng có tồn riêng (vd. `Le Labo Another 13 100ml` bán nguyên chai và
  `Le Labo Another 13 Chiết 10ml` bán chiết). **Cửa hàng tự chiết từ chai gốc của mình**, không nhập chiết từ bên ngoài.
  **Giá:** giá bán chiết do quản trị tự nhập như mọi biến thể (người dùng lấy giá đã tính sẵn ở web khác) – hệ thống **không tính giá vốn, lời / lỗ**.

  **Phần A – Phiếu chiết hàng (kho, S19b):**
  1. **Gắn chai nguồn (R26):** ở form sửa sản phẩm, biến thể chiết có ô **"Chiết từ"** chọn biến thể chai nguồn (tìm theo tên / SKU), lưu
     `BienThe.bienTheNguon`. Ràng buộc: chai nguồn không phải hàng chiết (không có nguồn), dung tích nguồn > dung tích chiết, không tự trỏ chính nó.
  2. **Lập phiếu:** trang Tồn kho thêm loại phiếu thứ 4 **"Chiết hàng"** (quyền NV_KHO, cạnh Nhập kho / Hàng hỏng / Kiểm kê): chọn chai nguồn
     → hiện các cỡ chiết gắn với nó → nhập **số chai mở** (mặc định 1) và **số ống thực tế** từng cỡ, ghi chú hao hụt. Một phiếu chiết được nhiều cỡ
     (vd. 1 chai 100 ml → 5 ống 10 ml + 2 ống 20 ml).
  3. **Số ống gợi ý** = (dung tích nguồn ÷ dung tích chiết) − 1 cho mỗi chai, chừa hao hụt khi chiết (**100 ml → 9 ống 10 ml**, người dùng đồng ý);
     NV sửa theo số thực tế làm ra. Chỉ gợi ý khi phiếu có đúng 1 cỡ chiết; nhiều cỡ thì NV tự nhập.
  4. **Kiểm tra:** số chai mở ≥ 1 và ≤ `conLai` của chai nguồn (**không lấy chai đang giữ cho đơn khác**); mỗi cỡ ≥ 0 ống, tổng ≥ 1 ống;
     **tổng ml chiết ≤ ml của số chai mở** (vượt → 400). Biến thể chiết phải đúng là biến thể gắn với chai nguồn đó.
  5. **Ghi kho trong 1 giao dịch** qua `KhoService` (khóa chai nguồn + các biến thể chiết, khóa theo thứ tự id để tránh kẹt): chai nguồn
     `tonThuc − số chai` ghi **`XUAT_CHIET`** (số âm); mỗi cỡ chiết `tonThuc + số ống` ghi **`NHAP_CHIET`**; các dòng cùng **`maPhieu`**
     (vd. `CH2611170001`) để lịch sử kho hiện gộp "Phiếu chiết CH…: −1 × 100 ml → +9 × 10 ml", kèm người làm, thời gian, ghi chú.
  6. **Báo cáo:** `XUAT_CHIET` **không tính là bán, không tính là hàng hỏng**; bán chạy / doanh số tính theo ống chiết bán ra như hàng thường.
     Giá trị tồn tính cả hàng chiết theo giá niêm yết như cũ.
  7. Hàng chiết sau khi chiết là **món hàng bình thường trong kho**: giữ hàng khi đặt, nhả khi hủy, kiểm kê, hàng hỏng, cảnh báo sắp hết như cũ.
     Phiếu nhập kho thường cho biến thể chiết vẫn để (phòng khi cần), nhưng cách làm chính là phiếu chiết.
  8. **Lưu ý CSDL:** cột `bien_dong_kho.loai` là kiểu `enum(...)` của MySQL (quyết định lát 3) → thêm `XUAT_CHIET`, `NHAP_CHIET` phải
     `ALTER TABLE bien_dong_kho MODIFY loai enum(...)` bằng tay (ghi câu lệnh vào mục Quyết định). `bienTheNguon`, `maPhieu` là cột mới, tự thêm.

  **Phần B – Hàng chiết không đổi trả (đổi trả, S10):**
  1. **Hủy đơn: không đổi gì.** Như mọi hàng khác, khách tự hủy được khi đơn còn `CHO_XAC_NHAN` (chưa NV xác nhận); NV hủy theo quy tắc cũ
     (quyết định lát 9). Đơn có hàng chiết đã thanh toán trước thì hủy vẫn hoàn tiền như thường.
  2. **Đổi trả: dòng hàng chiết không được đổi trả**, cả đổi hàng lẫn hoàn tiền, kể cả trong hạn 7 ngày.
     - Đơn có cả chai và chiết: khách vẫn gửi đổi trả được **phần chai**; dòng chiết hiện nhãn "Không áp dụng đổi trả", không chọn được.
     - Đơn **chỉ toàn chiết**: không có nút "Đổi trả", `coTheYeuCau = false`, lý do "Hàng chiết không áp dụng đổi trả".
     - Backend chặn cả khi gọi API thẳng: yêu cầu có dòng chiết → 400 ở ô `muc`.
     - Hạn đổi trả và tác vụ DA_GIAO → HOAN_TAT giữ nguyên (đơn toàn chiết vẫn chờ hết hạn rồi mới HOAN_TAT, để đơn giản).
  3. **Nhận biết hàng chiết bằng cờ của danh mục, không dò theo tên:** thêm `DanhMuc.choPhepDoiTra` (mặc định `true`); form danh mục quản trị
     có ô "Cho phép đổi trả" – danh mục Chiết bỏ tick.
  4. **Chốt lúc đặt hàng:** thêm `MucDonHang.doiTraDuoc`, chép từ danh mục của sản phẩm **khi tạo đơn** (đơn online, tại quầy, đơn đổi hàng).
     Sau này quản trị đổi danh mục / bỏ tick thì đơn cũ vẫn theo điều kiện lúc khách mua. Dòng đơn cũ (trước lát 13, cột mới để trống) coi là `true`.
  5. **Báo trước cho khách** (khách phải biết trước khi mua): nhãn "Hàng chiết – không áp dụng đổi trả" ở trang chi tiết sản phẩm (gần nút thêm
     vào giỏ), dòng trong giỏ hàng và trang đặt hàng; trang chi tiết đơn hiện nhãn ở dòng chiết.
  6. **Đổi hàng (lát 9):** NV vẫn được chọn hàng chiết làm hàng giao đổi; dòng đó trong đơn đổi mang `doiTraDuoc = false`.
  **Việc cần làm – phần A:** `BienThe.bienTheNguon` (R26) + ô "Chiết từ" trong form sản phẩm (`SanPhamRequest` biến thể thêm `bienTheNguonId`,
  response thêm tên / SKU nguồn); `LoaiBienDong` thêm 2 giá trị (+ ALTER TABLE tay); `BienDongKho.maPhieu`; API kho mới
  `GET /api/quan-tri/kho/chiet/{bienTheNguonId}` (cỡ chiết + số gợi ý) và `POST /api/quan-tri/kho/phieu-chiet`
  `{bienTheNguonId, soChai, muc:[{bienTheId, soOng}], ghiChu?}`; lịch sử kho hiện / lọc 2 loại mới; báo cáo bỏ `XUAT_CHIET` khỏi bán / hỏng;
  frontend: loại phiếu "Chiết hàng" ở trang Tồn kho, `utils/kho.js` thêm tên loại, ô "Chiết từ" ở `SuaSanPham`.
  **Việc cần làm – phần B:** entity + cột mới (tự thêm nhờ `ddl-auto=update`); `DanhMucRequest/Response` thêm `choPhepDoiTra`; chép cờ khi tạo `MucDonHang`;
  `DieuKienDoiTraResponse.muc[]` thêm `doiTraDuoc` (dòng chiết `conTraDuoc = 0`), kiểm tra trong `DoiTraService` khi tạo yêu cầu; response chi tiết
  sản phẩm / giỏ / đơn thêm cờ để hiện nhãn; frontend: ô tick ở `QuanLyDanhMuc`, nhãn ở `ChiTietSanPham`, giỏ, đặt hàng, chi tiết đơn, `GuiDoiTra`.
  **Kiểm tra cuối lát:** lập phiếu chiết 1 chai 100 ml → 9 ống, xem tồn và lịch sử; chiết vượt dung tích / vượt số chai còn → bị chặn;
  đặt đơn hàng chiết → hủy khi CHO_XAC_NHAN được; đơn đã giao có chiết → không gửi đổi trả được dòng chiết.
  **Ngoài lát này (ghi để biết):** chiết giao sai / vỡ khi nhận thì NV liên hệ khách xử lý ngoài hệ thống; nội dung bài **Chính sách đổi trả**
  (BaiViet CHINH_SACH) do quản trị tự sửa thêm câu "hàng chiết không áp dụng đổi trả".

**API đã có**

| Phương thức | Đường dẫn | Quyền | Lát |
|---|---|---|---|
| POST | `/api/auth/dang-ky` → 201 `{hoTen, vaiTro}` + cookie `halu_token` (đăng ký xong là đăng nhập luôn); quá 10 lần / giờ / máy → 429 | công khai | 1 |
| POST | `/api/auth/dang-nhap` → `{hoTen, vaiTro}` + cookie `halu_token`; sai → 401, bị khóa → 403; sai 5 lần / 15 phút → tạm khóa 15 phút, quá 20 lần / phút / máy → 429 | công khai | 1 |
| POST | `/api/auth/dang-xuat` → 204, xóa cookie `halu_token` (lát 1 nâng cấp bảo mật) | công khai | 1 |
| GET | `/api/tai-khoan/toi` → `NguoiDungResponse` | đã đăng nhập | 1 |
| PUT | `/api/tai-khoan/toi` `{hoTen, soDienThoai}` | đã đăng nhập | 1 |
| PUT | `/api/tai-khoan/mat-khau` `{matKhauCu, matKhauMoi}` → `{thongBao}` + cookie token mới (lát 8: token cũ hết hiệu lực; lát 1 nâng cấp: token mới đi qua cookie) | đã đăng nhập | 1, 8 |
| POST | `/api/auth/quen-mat-khau` `{email}` → luôn 200 `{thongBao}` cùng một câu (không lộ email có đăng ký hay không); cùng tài khoản cách nhau ≥ 60 giây mới gửi lại, tối đa 3 thư / giờ / email; quá 10 lần / giờ / máy → 429 | công khai | 8, 1 |
| POST | `/api/auth/dat-lai-mat-khau/kiem-tra` `{ma}` → `{email (che bớt), hetHan}`; mã sai / hết hạn / đã dùng → 400 ô `ma` | công khai | 8 |
| POST | `/api/auth/dat-lai-mat-khau` `{ma, matKhauMoi}` → `{thongBao}`; mã hỏng → 400 ô `ma`; tài khoản bị khóa → 403 | công khai | 8 |
| GET | `/api/quan-tri/email` → `{daCauHinh, diaChiGui}` | CHU_CUA_HANG | 8 |
| POST | `/api/quan-tri/email/thu` → gửi thư thử tới email của chính mình, chờ Gmail trả lời; chưa cấu hình / Gmail từ chối → 409 kèm lý do | CHU_CUA_HANG | 8 |
| GET | `/api/danh-muc`, `/api/thuong-hieu` → danh sách (danh mục xếp theo `thuTu`) | công khai | 2 |
| GET | `/api/san-pham?tuKhoa&danhMucId&thuongHieuId&gioiTinh&nongDo&nhomHuong&giaTu&giaDen&conHang&sapXep&trang&kichThuoc` → `TrangResponse<SanPhamTomTatResponse>`; `sapXep` = `MOI_NHAT` (mặc định) / `GIA_TANG` / `GIA_GIAM` / `TEN` / `DANH_GIA` (lát 10) / `BAN_CHAY` (UI-1); `trang` từ 0, `kichThuoc` ≤ 48. (Lát 2 nâng cấp 2026-11-26) mỗi sản phẩm thêm `dungTichNho, giaDungTichNho, dungTichLon, giaDungTichLon` – gợi ý ô tìm đầu trang gọi với `kichThuoc=6` | công khai | 2 |
| GET | `/api/san-pham/nhom-huong` → các nhóm hương đang bán | công khai | 2 |
| GET | `/api/san-pham/{slug}` → `SanPhamChiTietResponse` (chỉ biến thể đang bán, không có số tồn; từ UI-3 có thêm `huongDau`, `huongGiua`, `huongCuoi`, null = chưa nhập; `khauHieu` (slogan, null = không có); từ UI-3 nâng cấp 2026-11-24 có `hoSoMuiHuong` = `{muiHuongChinh:[{ten, doManh}], muaDong, muaXuan, muaHe, muaThu, banNgay, banDem, luuHuongGio, toaHuongMet}` hoặc null; **hàng chiết**: ô hồ sơ / tầng tháp hương nào trống thì lấy của sản phẩm chai nguồn, API quản trị thì không); ẩn → 404 | công khai | 2 |
| GET | `/uploads/**` → ảnh đã tải lên | công khai | 2 |
| GET / POST | `/api/quan-tri/danh-muc` `{ten, slug?, thuTu, choPhepDoiTra?}` (có `soSanPham`; `DanhMucResponse.choPhepDoiTra` có cả ở API công khai và trong chi tiết sản phẩm, lát 13) | CHU_CUA_HANG | 2, 13 |
| PUT / DELETE | `/api/quan-tri/danh-muc/{id}`; xóa khi còn sản phẩm → 409 | CHU_CUA_HANG | 2 |
| GET | `/api/quan-tri/thuong-hieu?quocGia&trang&kichThuoc` → `TrangResponse<ThuongHieuResponse>` (xếp theo tên, mặc định 10 / trang, tối đa 50; lọc quốc gia không phân biệt hoa thường, dấu) | CHU_CUA_HANG | 2 |
| GET | `/api/quan-tri/thuong-hieu/quoc-gia` → các quốc gia đã nhập (cho ô lọc) | CHU_CUA_HANG | 2 |
| POST | `/api/quan-tri/thuong-hieu` `{ten, quocGia, logo}` (`logo` = link ảnh http / https, bỏ trống = không có) | CHU_CUA_HANG | 2 |
| PUT / DELETE | `/api/quan-tri/thuong-hieu/{id}`; xóa khi còn sản phẩm → 409 | CHU_CUA_HANG | 2 |
| GET | `/api/quan-tri/san-pham?tuKhoa&danhMucId&thuongHieuId&gioiTinh&nongDo&dangBan&sapXep&trang&kichThuoc` (cả sản phẩm ẩn) | CHU_CUA_HANG | 2 |
| GET | `/api/quan-tri/san-pham/danh-muc-mui-huong` → `[{ten, soSanPham}]` tên mùi hương chính đã dùng, dùng nhiều trước (UI-3 nâng cấp 2026-11-25) | CHU_CUA_HANG | 2 |
| GET | `/api/quan-tri/san-pham/{id}` → chi tiết, biến thể có `tonThuc`, `dangGiu`, `conLai` | CHU_CUA_HANG | 2 |
| POST / PUT | `/api/quan-tri/san-pham[/{id}]` `{ten, slug?, moTa, khauHieu? (slogan ≤ 200 ký tự, trống = null), danhMucId, thuongHieuId, nongDo, gioiTinh, nhomHuong, huongDau?, huongGiua?, huongCuoi? (UI-3, ≤ 200 ký tự), hoSoMuiHuong? (UI-3 nâng cấp 2026-11-24: `{muaDong…banDem? 0–100, luuHuongGio? 1–48, toaHuongMet? 0,1–20, muiHuongChinh?: [{ten ≤ 40, doManh 1–100}] ≤ 12}`; null hoặc trống hết = xóa hồ sơ), dangBan, bienThe:[{id?, sku? (trống = tự tạo, ≤ 250 ký tự), dungTichMl, gia, giaKhuyenMai?, dangBan, bienTheNguonId?}], hinhAnh:["https://…", …] (1–4 link, ảnh đầu = ảnh chính)}` | CHU_CUA_HANG | 2 |
| PATCH | `/api/quan-tri/san-pham/{id}/trang-thai` `{dangBan}` (ẩn / hiện) | CHU_CUA_HANG | 2 |
| DELETE | `/api/quan-tri/san-pham/{id}` → `{daXoa, thongBao}` (`daXoa=false`: chỉ ẩn) | CHU_CUA_HANG | 2 |
| GET | `/api/quan-tri/kho?tuKhoa&tinhTrang&sapXep&trang&kichThuoc` → `TrangResponse<TonKhoResponse>`; `tinhTrang` = `DANG_BAN` / `SAP_HET` (≤ ngưỡng, gồm hết) / `HET_HANG` / `NGUNG_BAN`; `sapXep` = `TEN` / `CON_LAI_TANG`; mỗi dòng có `tonThuc, dangGiu, conLai, tinhTrang` | NV_KHO | 3 |
| GET | `/api/quan-tri/kho/bien-the/{bienTheId}` → `TonKhoResponse` | NV_KHO | 3 |
| GET | `/api/quan-tri/kho/tong-quan` → `{nguongCanhBao, soBienTheDangBan, soSapHet, soHetHang}` | NV_KHO | 3 |
| GET | `/api/quan-tri/kho/lich-su?bienTheId&loai&tuNgay&denNgay&trang&kichThuoc` (ngày `yyyy-MM-dd`) → `TrangResponse<BienDongKhoResponse>`, mới nhất trước | NV_KHO | 3 |
| GET | `/api/gio-hang` → `GioHangResponse {muc:[MucGioHangResponse], tongSoLuong, tamTinh, coTheDatHang, soLuongToiDa, thongBao:[]}`; mỗi dòng có `bienTheId, sanPhamId, tenSanPham, slug, thuongHieu, anh, dungTichMl, sku, donGia, giaGoc?, soLuong, thanhTien, tinhTrang, canhBao?`; `tinhTrang` = `CO_THE_MUA` / `NGUNG_BAN` / `HET_HANG` / `KHONG_DU` | đã đăng nhập | 4 |
| POST | `/api/gio-hang/muc` `{bienTheId, soLuong}` (cộng dồn) → `GioHangResponse`; ngừng bán / không đủ hàng → 409, vượt giới hạn → 400 | đã đăng nhập | 4 |
| PUT / DELETE | `/api/gio-hang/muc/{bienTheId}` `{soLuong}` (tăng thì kiểm tra hàng, giảm luôn được) / xóa dòng → `GioHangResponse` | đã đăng nhập | 4 |
| DELETE | `/api/gio-hang` (xóa hết) → giỏ rỗng | đã đăng nhập | 4 |
| POST | `/api/gio-hang/gop` `{muc:[{bienTheId, soLuong}]}` gộp giỏ tạm sau đăng nhập → `GioHangResponse` (dòng bị bỏ / giảm ghi vào `thongBao`, không báo lỗi) | đã đăng nhập | 4 |
| POST | `/api/gio-hang/tam` `{muc:[...]}` → `GioHangResponse` tính cho giỏ tạm, không lưu (biến thể đã xóa bị bỏ khỏi kết quả) | công khai | 4 |
| GET | `/api/yeu-thich` → `[{ngayThem, sanPham: SanPhamTomTatResponse}]` mới thích trước (sản phẩm đang ẩn không hiện) | đã đăng nhập | 4 |
| GET | `/api/yeu-thich/id` → `[sanPhamId]` | đã đăng nhập | 4 |
| PUT / DELETE | `/api/yeu-thich/{sanPhamId}` thích / bỏ thích → `{sanPhamId, daThich}`; sản phẩm ẩn / không có → 404 | đã đăng nhập | 4 |
| GET / POST | `/api/dia-chi` → `[DiaChiResponse {id, nguoiNhan, soDienThoai, tinhThanh, phuongXa, diaChiChiTiet, macDinh, chuoiDayDu}]` (mặc định trước) / thêm `{nguoiNhan, soDienThoai, tinhThanh, phuongXa, diaChiChiTiet, macDinh?}` → 201; quá 10 → 400 ô `diaChi` | đã đăng nhập | 5 |
| PUT / DELETE | `/api/dia-chi/{id}` sửa → `DiaChiResponse` / xóa → `{thongBao}`; địa chỉ người khác → 404 | đã đăng nhập | 5 |
| PUT | `/api/dia-chi/{id}/mac-dinh` → cả sổ địa chỉ | đã đăng nhập | 5 |
| POST | `/api/don-hang/xem-truoc` `{maGiamGia?}` → `XemTruocDonResponse {gioHang, tamTinh, phiShip, giamGia, tongTien, maGiamGia, moTaGiam, loiMaGiamGia, phiShipChuan, mienPhiShipTu, hanThanhToanPhut, thanhToanOnline}`; mã sai **không** báo lỗi mà trả `loiMaGiamGia` | đã đăng nhập | 5 |
| POST | `/api/don-hang` `{diaChiId, phuongThuc: COD\|CHUYEN_KHOAN\|VNPAY, maGiamGia?, ghiChu?, tongTienDuKien?}` → 201 `DonHangResponse`; giỏ trống / không đủ hàng / tổng tiền lệch → 409; mã không dùng được → 400 ô `maGiamGia`; (lát 12) cổng chưa cấu hình / số tiền ngoài giới hạn cổng (VNPay 5.000 ₫ – 999.999.999 ₫, MoMo 1.000 ₫ – 50.000.000 ₫) → 400 ô `phuongThuc` | đã đăng nhập | 5, 12 |
| GET | `/api/don-hang/{maDon}` → `DonHangResponse {id, maDon, kenh, trangThai, nguoiNhan, sdtNhan, diaChiGiao, ghiChu, tamTinh, phiShip, giamGia, tongTien, maGiamGia, ngayDat, coTheHuy, muc:[MucDonHangResponse], thanhToan: ThanhToanResponse, lichSu:[LichSuTrangThaiResponse], chuyenKhoan?: ChuyenKhoanResponse {daCauHinh, nganHang, soTaiKhoan, chuTaiKhoan, soTien, noiDung, qrUrl, hanThanhToan}}`; chỉ đơn của mình (khác → 404) | đã đăng nhập | 5 |
| POST | `/api/don-hang/{maDon}/thanh-toan-online` → `{maDon, phuongThuc, payUrl}` (mỗi lần một mã tham chiếu mới); đơn không phải VNPay, đã trả, đã hủy, hết hạn → 409; cổng lỗi → 409 | đã đăng nhập | 12 |
| GET | `/api/thanh-toan/vnpay/ipn?vnp_…` → `{RspCode, Message}`: 00 đã ghi nhận (cả thanh toán thất bại), 01 không có đơn, 02 đã ghi nhận trước đó, 04 sai số tiền, 97 sai chữ ký, 99 lỗi | công khai (VNPay gọi) | 12 |
| GET / POST | `/api/quan-tri/ma-giam-gia?tuKhoa&trang&kichThuoc` → `TrangResponse<MaGiamGiaResponse>` (có `daDung, tinhTrang` = `CHUA_BAT_DAU` / `DANG_AP_DUNG` / `HET_LUOT` / `HET_HAN`, `moTa`) / thêm `{ma, loai, giaTri, giamToiDa?, donToiThieu?, ngayBatDau, ngayHetHan, soLuot}` → 201 | CHU_CUA_HANG | 5 |
| PUT / DELETE | `/api/quan-tri/ma-giam-gia/{id}`; xóa mã đã gắn với đơn → 409 | CHU_CUA_HANG | 5 |
| POST / PUT | (nâng cấp 2026-11-20) `/api/quan-tri/ma-giam-gia[/{id}]` thêm `congKhai?` (bỏ trống = mã riêng); `MaGiamGiaResponse` thêm `congKhai`. Xóa mã đang gắn banner → banner bỏ gắn mã | CHU_CUA_HANG | 5 |
| GET | (nâng cấp 2026-11-20) `/api/quan-tri/ma-giam-gia/cho-banner` → `[MaGiamGiaResponse]` mã công khai chưa hết hạn, còn lượt (gồm mã sắp bắt đầu) | CHU_CUA_HANG | 10 |
| GET | (nâng cấp 2026-11-20) `/api/ma-giam-gia/goi-y?tamTinh=` → `[GoiYMaResponse {ma, moTa, duDieuKien, giamDuKien, conThieu, totNhat}]` – mã công khai đang áp dụng; đủ điều kiện trước (giảm nhiều trước), rồi chưa đủ (thiếu ít trước); tối đa 5; không áp mã | công khai | 5, 6 |
| GET | `/api/quan-tri/don-hang?trangThai&kenh&phuongThuc&tuKhoa&tuNgay&denNgay&sapXep&trang&kichThuoc` → `TrangResponse<DonHangTomTatResponse {id, maDon, kenh, trangThai, nguoiNhan, sdtNhan, tongTien, phuongThuc, trangThaiTT, hanThanhToan, ngayDat, soSanPham, maVanDon, trangThaiVD}>`; `tuKhoa` tìm mã đơn / tên / SĐT / mã vận đơn; `sapXep` = `MOI_NHAT` (mặc định) / `CU_NHAT` | NV_BAN_HANG, NV_KHO | 6 |
| GET | `/api/quan-tri/don-hang/dem` → `{CHO_XAC_NHAN: n, …}` đủ 7 trạng thái | NV_BAN_HANG, NV_KHO | 6 |
| GET | `/api/quan-tri/don-hang/{id}` → `DonHangQuanTriResponse {don: DonHangResponse (có nguoiDoi, vanDon.phiShip, chuyenKhoan), taiKhoan, thaoTac:[…], luuY:[…]}`; `thaoTac` = các nút người đang xem bấm được: `XAC_NHAN, HUY, DONG_GOI, LUU_VAN_DON, BAN_GIAO, GIAO_XONG, HOAN_VE, NHAN_HANG_HOAN` (+ lát 7, 9: `DOI_SOAT, HOAN_TIEN`) | NV_BAN_HANG, NV_KHO | 6 |
| POST | `/api/quan-tri/don-hang/{id}/xac-nhan` · `/huy` `{lyDo}` → `DonHangQuanTriResponse`; sai trạng thái → 409, sai vai trò → 403 | NV_BAN_HANG (NV_KHO hủy được khi DANG_DONG_GOI) | 6 |
| POST | `/api/quan-tri/don-hang/{id}/dong-goi` · `/ban-giao` · `/ket-qua-giao` `{ketQua: HOAN_VE, ghiChu}` (bắt buộc ghiChu; từ 2026-11-20 gửi DA_GIAO → 400, "Đã giao" do khách / hệ thống) · `/nhan-hang-hoan` `{ghiChu?}` | NV_KHO | 6 |
| PUT | `/api/quan-tri/don-hang/{id}/van-don` `{donVi, maVanDon, phiShip}` tạo / sửa (khi CHO_LAY); mã trùng → 409 ô `maVanDon` | NV_KHO | 6 |
| POST | `/api/quan-tri/don-hang` `{kenh: CUA_HANG\|ZALO\|FACEBOOK, khachHangId?, nguoiNhan, sdtNhan, nhanTaiQuay?, diaChiGiao?, phuongThuc: COD\|CHUYEN_KHOAN, daNhanTien?, maGiaoDich?, maGiamGia?, phiShip?, ghiChu?, muc:[{bienTheId, soLuong}], tongTienDuKien?}` → 201 `DonHangQuanTriResponse` | NV_BAN_HANG | 6 |
| POST | `/api/quan-tri/don-hang/xem-truoc` `{muc, maGiamGia?, nhanTaiQuay?, phiShip?}` → `{tamTinh, phiShip, giamGia, tongTien, maGiamGia, moTaGiam, loiMaGiamGia}` | NV_BAN_HANG | 6 |
| GET | `/api/quan-tri/don-hang/bien-the?tuKhoa` → ≤ 20 `BienTheBanResponse {bienTheId, tenSanPham, thuongHieu, anh, sku, dungTichMl, gia, giaHienTai, conLai}` (chỉ đang bán) | NV_BAN_HANG | 6 |
| GET | `/api/quan-tri/don-hang/khach-hang?tuKhoa` (≥ 2 ký tự: email / SĐT / tên) → ≤ 10 `KhachHangResponse {id, hoTen, email, soDienThoai, diaChi:[DiaChiResponse]}` | NV_BAN_HANG | 6 |
| GET | `/api/don-hang?nhom&trang&kichThuoc` → `TrangResponse<DonHangCuaToiResponse {maDon, kenh, trangThai, ngayDat, tongTien, phuongThuc, trangThaiTT, hanThanhToan, coTheHuy, coTheXacNhanNhan, choChuyenKhoan, soSanPham, muc:[{tenSanPham, dungTichMl, soLuong, anh}] (2 dòng đầu), soDongKhac, donVi, maVanDon, trangThaiVD}>`, mới đặt trước; `nhom` = `CHO_XAC_NHAN` / `DANG_XU_LY` / `DANG_GIAO` / `DA_GIAO` / `DA_HUY` | đã đăng nhập | 7 |
| GET | `/api/don-hang/dem` → `{CHO_XAC_NHAN: n, DANG_XU_LY, DANG_GIAO, DA_GIAO, DA_HUY}` | đã đăng nhập | 7 |
| POST | `/api/don-hang/{maDon}/huy` `{lyDo}` → `DonHangResponse`; đơn đã xác nhận / đã hủy → 409, đơn người khác → 404 | đã đăng nhập | 7 |
| POST | (2026-11-20) `/api/don-hang/{maDon}/da-nhan-hang` → `DonHangResponse` (thêm `coTheXacNhanNhan`): khách xác nhận đã nhận, như NV kho chọn "Đã giao"; chưa đang giao / vận đơn hoàn về / đã giao → 409, đơn người khác → 404 | đã đăng nhập | 7 (bổ sung) |
| GET | `/api/quan-tri/doi-soat?loai=CHUYEN_KHOAN\|COD&donVi&tuKhoa&trang&kichThuoc` → `TrangResponse<DoiSoatResponse {donHangId, maDon, kenh, trangThai, nguoiNhan, sdtNhan, phuongThuc, soTien, noiDungCK, hanThanhToan, ngayDat, thoiGianThu, donVi, maVanDon}>`, cũ nhất trước; `donVi` (COD) = tên đơn vị hoặc `TAI_QUAY` | NV_BAN_HANG | 7 |
| GET | `/api/quan-tri/doi-soat/tong-quan` → `{soChuyenKhoan, tienChuyenKhoan, soCod, tienCod, codTheoDonVi:[{donVi, soDon, tongTien}]}` | NV_BAN_HANG | 7 |
| POST | (2026-11-20) `/api/quan-tri/don-hang/{id}/khach-da-nhan` `{nguon: ZALO\|FACEBOOK\|DIEN_THOAI\|TRA_VAN_DON, ghiChu?}` → `DonHangQuanTriResponse`: chỉ đơn không gắn tài khoản, DANG_GIAO, vận đơn DANG_GIAO (khác → 409) | NV_BAN_HANG, NV_KHO | 7 (bổ sung) |
| POST | `/api/quan-tri/doi-soat` `{dong:[{donHangId, soTienNhan, maGiaoDich?}]}` (≤ 100) → `KetQuaDoiSoatResponse {khop:[Dong], lech:[Dong], tongDaKhop}`, `Dong {donHangId, maDon, phuongThuc, soTienCan, soTienNhan, chenhLech, khop, lyDo}`; mỗi dòng một giao dịch | NV_BAN_HANG | 7 |
| POST | `/api/quan-tri/don-hang/{id}/doi-soat` `{soTienNhan, maGiaoDich?}` → `DonHangQuanTriResponse` (thao tác `DOI_SOAT`); lệch → 400 ô `soTienNhan`, không còn chờ đối soát → 409 | NV_BAN_HANG | 7 |
| GET | `/api/don-hang/{maDon}/doi-tra` → `DieuKienDoiTraResponse {coTheYeuCau, lyDoKhongDuoc, soNgayDoiTra, ngayNhanHang, hanDoiTra, muc:[{mucDonHangId, tenSanPham, dungTichMl, anh, donGia, daMua, daYeuCau, conTraDuoc, doiTraDuoc}], yeuCau:[YeuCauDoiTraTomTatResponse], canTaiKhoanHoan}`; (lát 13) dòng chiết `conTraDuoc = 0`, đơn toàn chiết `coTheYeuCau = false`; (nâng cấp 2026-11-20) `canTaiKhoanHoan` = đơn COD / chuyển khoản | đã đăng nhập | 9, 13 |
| POST | `/api/doi-tra` JSON `{maDon, hinhThuc: DOI_HANG\|HOAN_TIEN, lyDo, muc:[{mucDonHangId, soLuong}], nganHang?, soTaiKhoan?, chuTaiKhoan?}` hoặc multipart ô `yeuCau` (JSON) + `anh` (ảnh chai) + `qr` (ảnh mã QR ngân hàng) → 201 `YeuCauDoiTraResponse`; hết hạn / chưa giao / đang có yêu cầu mở → 409; quá số chai → 400 ô `muc`; (lát 13) chọn dòng hàng chiết → 400 ô `muc`; (nâng cấp 2026-11-20) hoàn tiền đơn COD / chuyển khoản thiếu cả 3 ô lẫn QR → 400 ô `taiKhoanNhan`, điền dở → 400 ô `nganHang` / `soTaiKhoan` / `chuTaiKhoan` | đã đăng nhập | 9, 13 |
| GET | (nâng cấp 2026-11-20) `/api/doi-tra/noi-gui-ve` → `NoiNhanHangTraResponse {daCauHinh, nguoiNhan, soDienThoai, diaChi}` – nơi khách gửi hàng trả về | đã đăng nhập | 9 |
| GET | `/api/doi-tra?trang&kichThuoc` → `TrangResponse<YeuCauDoiTraTomTatResponse {id, donHangId, maDon, nguoiNhan, sdtNhan, hinhThuc, trangThai, buoc, lyDo, soSanPham, giaTriHangTra, soTienHoan, maDonDoi, ngayTao}>` · `/api/doi-tra/{id}` → `YeuCauDoiTraResponse` (của người khác → 404; nâng cấp 2026-11-20 thêm `nganHangNhan, soTaiKhoanNhan, chuTaiKhoanNhan, anhQrNhan`, nhân viên cũng nhận ở `/api/quan-tri/doi-tra/{id}`) | đã đăng nhập | 9 |
| GET | `/api/quan-tri/doi-tra?buoc&hinhThuc&tuKhoa&trang&kichThuoc` (việc đang chờ: cũ nhất trước) · `/dem` → `{CHO_DUYET, CHO_KIEM_TRA, CHO_HOAN_TAT, HOAN_TAT, TU_CHOI}` | NV_BAN_HANG, NV_KHO | 9 |
| GET | `/api/quan-tri/doi-tra/{id}` → `YeuCauDoiTraQuanTriResponse {yeuCau, don: DonHangResponse, taiKhoan, conHoanDuoc, soNgayDoiTra, thaoTac:[DUYET, TU_CHOI, KIEM_TRA, HOAN_TAT], luuY}` | NV_BAN_HANG, NV_KHO | 9 |
| POST | `/api/quan-tri/doi-tra/{id}/duyet` `{phanHoi?}` · `/tu-choi` `{phanHoi}` (bắt buộc) | NV_BAN_HANG | 9 |
| POST | `/api/quan-tri/doi-tra/{id}/kiem-tra` `{ghiChu?, phiShipHoanVe, muc:[{mucDoiTraId, soHong}]}` (lỗi từng dòng ở ô `soHong.<id>`); (nâng cấp 2026-11-26) thiếu / âm `phiShipHoanVe` → 400 ô `phiShipHoanVe` (0 = không mất phí); `YeuCauDoiTraResponse.phiShipHoanVe` chỉ trả cho nhân viên | NV_KHO | 9 |
| POST | (nâng cấp 2026-11-24) `/api/quan-tri/doi-tra/{id}/sua-kiem-tra` `{ghiChu (lý do, bắt buộc), phiShipHoanVe? (2026-11-26: trống = giữ số cũ), muc:[{mucDoiTraId, soHong}]}` → `YeuCauDoiTraQuanTriResponse` (thao tác `SUA_KIEM_TRA`); chưa kiểm tra / đã từ chối → 409; thiếu lý do → 400 ô `ghiChu`; không đổi số nào → 400 ô `muc`; thêm chai hỏng vượt số còn trong kho → 400 ô `soHong.<id>` | NV_KHO | 9 |
| POST | `/api/quan-tri/doi-tra/{id}/hoan-tat` hoàn tiền `{soTienHoan, ghiChu?}` / đổi hàng `{muc:[{bienTheId, soLuong}], nhanTaiQuay?, nguoiNhan?, sdtNhan?, diaChiGiao?, ghiChu?}`; kho chưa kiểm tra / COD chưa đối soát → 409 | NV_BAN_HANG | 9 |
| POST | `/api/quan-tri/don-hang/{id}/hoan-tien` `{ghiChu?}` – đơn DA_HUY đã nhận tiền, hoàn toàn bộ số còn lại (thao tác `HOAN_TIEN`) | NV_BAN_HANG | 9 |
| GET | `/api/san-pham/{slug}/danh-gia?soSao&trang&kichThuoc` (mặc định 5, ≤ 50) → `DanhGiaSanPhamResponse {diemTrungBinh (null = chưa có), soDanhGia, theoSao: {"5": n … "1": n}, soDaAn, danhSach: TrangResponse<DanhGiaResponse {id, hoTen, soSao, noiDung, ngayTao, ngaySua, traLoi, ngayTraLoi}>}`, mới nhất trước; sản phẩm ẩn → 404 | công khai | 10 |
| GET | `/api/danh-gia/san-pham/{sanPhamId}` → `DieuKienDanhGiaResponse {duocDanhGia, lyDo, danhGia: DanhGiaCuaToiResponse {id, soSao, noiDung, ngayTao, ngaySua, tinhTrang, lyDoAn, traLoi, ngayTraLoi} hoặc null}` | đã đăng nhập | 10 |
| POST | `/api/danh-gia` `{sanPhamId, soSao 1–5, noiDung 10–1000}` → 201 (mới) / 200 (sửa cái đã có) `DanhGiaCuaToiResponse`, luôn DANG_HIEN (đang bị ẩn mà sửa thì hiện lại); chưa mua / chưa nhận → 403 | đã đăng nhập | 10 |
| DELETE | `/api/danh-gia/{id}` → `{thongBao}`; của người khác → 404 | đã đăng nhập | 10 |
| GET | `/api/quan-tri/danh-gia?tinhTrang=DANG_HIEN\|DA_AN&canTraLoi&soSao&tuKhoa&trang&kichThuoc` → `TrangResponse<DanhGiaQuanTriResponse {…, tinhTrang, lyDoAn, ngayXuLy, nguoiXuLy, traLoi, ngayTraLoi, nguoiTraLoi, sanPhamId, tenSanPham, slug, anhSanPham, sanPhamDangBan, nguoiDungId, hoTen, email, taiKhoanHoatDong}>`; `canTraLoi=true` = đang hiện, ≤ 3 sao, chưa trả lời (cũ nhất trước) · `/dem` → `{DANG_HIEN, DA_AN, CAN_TRA_LOI}` | CHU_CUA_HANG | 10 |
| POST | `/api/quan-tri/danh-gia/{id}/an` `{lyDo: XUC_PHAM\|THONG_TIN_CA_NHAN\|QUANG_CAO_SPAM\|KHONG_LIEN_QUAN}` (thiếu → 400 ô `lyDo`) · `/hien-lai` → `DanhGiaQuanTriResponse`; đã ở trạng thái đó → 409 | CHU_CUA_HANG | 10 |
| PUT / DELETE | `/api/quan-tri/danh-gia/{id}/tra-loi` `{noiDung ≤ 1000}` trả lời / sửa câu trả lời · xóa câu trả lời → `DanhGiaQuanTriResponse` | CHU_CUA_HANG | 10 |
| GET | `/api/banner` → `[BannerResponse {id, tieuDe, anh, lienKet, thuTu, hienThi}]` đang hiện, theo `thuTu` | công khai | 10 |
| – | (nâng cấp 2026-11-20) `BannerRequest` thêm `maGiamGiaId?` (chỉ mã công khai, sai → 400 ô `maGiamGiaId`; giữ nguyên mã đang gắn thì không kiểm lại); `BannerResponse` thêm `maGiamGiaId, maGiamGia, moTaMa, lyDoAn`. `/api/banner` bỏ banner có `lyDoAn` (mã hết hiệu lực) | – | 10 |
| GET / POST | `/api/quan-tri/banner` (tất cả) / thêm multipart ô `banner` (JSON `{tieuDe, lienKet?, thuTu?, hienThi?}`) + `anh` (bắt buộc) → 201; tối đa 10 banner (409); `lienKet` phải là `/…` hoặc `http(s)://…` (400 ô `lienKet`) | CHU_CUA_HANG | 10 |
| PUT / DELETE | `/api/quan-tri/banner/{id}` multipart như trên (`anh` bỏ trống = giữ ảnh) hoặc JSON (chỉ đổi thông tin) / xóa (xóa cả file ảnh) | CHU_CUA_HANG | 10 |
| GET | `/api/bai-viet?loai&tuKhoa&sapXep&trang&kichThuoc` → `TrangResponse<BaiVietTomTatResponse {id, tieuDe, slug, loai, ngayDang, ngayCapNhat, hienThi, tomTat, anhBia}>` mới đăng trước, `sapXep=CU_NHAT` cũ trước, `tuKhoa` tìm trong tiêu đề + nội dung (UI-4) (`loai` trống = mọi loại trừ FAQ) · `/api/bai-viet/hoi-dap` → `[BaiVietResponse]` các FAQ đủ nội dung · `/api/bai-viet/lien-ket` → trang GIOI_THIEU + CHINH_SACH cho chân trang · `/api/bai-viet/{slug}` → `BaiVietResponse {id, tieuDe, slug, loai, noiDung, ngayDang, ngayCapNhat, hienThi, anhBia, baiTruoc, baiSau}` (`baiTruoc` / `baiSau` = `{tieuDe, slug}` tin tức đăng ngay trước / sau, chỉ có với TIN_TUC – UI-4); nháp → 404 | công khai | 10 |
| GET / POST | `/api/quan-tri/bai-viet?loai&hienThi&tuKhoa&trang&kichThuoc` / `{tieuDe, slug?, loai, noiDung, hienThi?}` → 201; slug sai dạng / dành riêng → 400, trùng → 409 | CHU_CUA_HANG | 10 |
| GET / PUT / DELETE | `/api/quan-tri/bai-viet/{id}` (xóa bài thì xóa luôn file ảnh bìa) | CHU_CUA_HANG | 10 |
| POST / DELETE | `/api/quan-tri/bai-viet/{id}/anh-bia` multipart ô `anh` (JPG / PNG / WEBP, lưu `/uploads/bai-viet/`, ảnh cũ bị xóa) / xóa ảnh bìa → `BaiVietResponse`; ảnh sai định dạng → 400 | CHU_CUA_HANG | UI-4 |
| GET | `/api/goi-y?gioiTinh&dip=HANG_NGAY\|HEN_HO\|TIEC_TOI\|MUA_HE&muiHuong=HOA_CO\|GO\|CAM_CHANH\|TUOI_MAT\|PHUONG_DONG\|NGOT_NGAO (lặp được)&giaDen` → `GoiYResponse {tieuChi:[…], khopDayDu, sanPham:[{sanPham: SanPhamTomTatResponse, diemPhuHop, lyDo:[…]}]}` (≤ 12) | công khai | 10 |
| GET | `/api/quan-tri/nguoi-dung?nhom=KHACH_HANG\|NHAN_VIEN\|BI_KHOA&vaiTro&tuKhoa&trang&kichThuoc` → `TrangResponse<NguoiDungQuanTriResponse {id, hoTen, email, soDienThoai, vaiTro, dangHoatDong, ngayTao, soDon, laToi}>`, mới tạo trước; `tuKhoa` mỗi từ có trong họ tên / email / SĐT · `/dem` → `{KHACH_HANG, NHAN_VIEN, BI_KHOA, CHU_CUA_HANG, NV_BAN_HANG, NV_KHO}` | CHU_CUA_HANG | 11 |
| GET | `/api/quan-tri/nguoi-dung/{id}` → `ChiTietNguoiDungResponse {nguoiDung, thongKe {soDon, soDonHuy, soDonDaNhan, soDonDangXuLy, lanDatGanNhat, tongDaTra, soDiaChi, soDanhGia}, donGanDay:[DonHangTomTatResponse] (5), thaoTac:[DOI_VAI_TRO, KHOA \| MO_KHOA], luuY}`; tài khoản của mình → `thaoTac` rỗng | CHU_CUA_HANG | 11 |
| POST | `/api/quan-tri/nguoi-dung` `{hoTen, email, soDienThoai?, vaiTro: NV_BAN_HANG\|NV_KHO\|CHU_CUA_HANG, matKhau}` → 201 `ChiTietNguoiDungResponse`; email trùng → 409 ô `email`; `KHACH_HANG` → 400 ô `vaiTro` | CHU_CUA_HANG | 11 |
| PUT | `/api/quan-tri/nguoi-dung/{id}/vai-tro` `{vaiTro}` · POST `/{id}/khoa` · `/{id}/mo-khoa` → `ChiTietNguoiDungResponse`; tài khoản của mình → 403; đã ở trạng thái / vai trò đó → 409 | CHU_CUA_HANG | 11 |
| GET | `/api/quan-tri/bao-cao?tuNgay&denNgay` (yyyy-MM-dd, tính cả 2 ngày, trống = 30 ngày gần nhất, ≤ 731 ngày) → `BaoCaoResponse {tuNgay, denNgay, theo: NGAY\|THANG (> 62 ngày), tien, kyTruoc: Tien {tuNgay, denNgay, tienNhan, tienHoan, doanhThu, soDonCoTien, giaTriTrungBinh, soDonDat}, bieuDo:[{moc, tienNhan, tienHoan, doanhThu, soDon}], theoKenh / theoPhuongThuc:[{ma, soDon, tienNhan, tienHoan, doanhThu}], donHang {soDonDat, soDonThanhCong, soDonDangXuLy, soDonHuy, theoTrangThai}, sanPhamBanChay:[{sanPhamId, ten, slug, thuongHieu, anh, dangBan, soLuongBan, soLuongTra, soLuongThuc, doanhSoNiemYet, giamGia, doanhSoThuc}] (≤ 10), khachHang {khachMoi, khachMua}, tonKho {nguongCanhBao, soBienTheDangBan, soSapHet, soHetHang, tongChai, dangGiu, giaTriTon}, choThuHo {soDon, soTien}, chiPhi {tong, hangHong {soChai, tien}, shipHoanVe {soKien, tien, soChuaNhap}, shipMienPhi {soDon, tien}} (nâng cấp 2026-11-26)}`; từ > đến → 400 ô `denNgay` | CHU_CUA_HANG | 11 |
| POST | `/api/quan-tri/kho/phieu` JSON `{bienTheId, loai: HANG_HONG\|KIEM_KE, soLuong, lyDo?}`, hoặc multipart ô `phieu` (JSON) + `anh` (chỉ HANG_HONG) → 201 `{thongBao, bienDong?, tonKho, canhBao?}` (bổ sung 2026-11-17: bỏ `NHAP_KHO`, `nhaCungCap`, `soLo`, `chungTu` – nhập kho dùng phiếu nhập) | NV_KHO | 3 |
| POST | `/api/quan-tri/kho/phieu-nhap` `{nhaCungCap, soChungTu?, ngayChungTu?, ghiChu?, muc:[{bienTheId, soLuong}]}` (1–50 dòng, SL 1–100.000) → 201 `PhieuNhapResponse {id, maPhieu, nhaCungCap, soChungTu, ngayChungTu, ghiChu, soDong, tongSoLuong, nguoiLap, thoiGian, dong:[{bienTheId, sanPhamId, tenSanPham, thuongHieu, sku, dungTichMl, soLuong, tonSau}]}`; cùng NCC + số chứng từ đã nhập → 400 ô `soChungTu` (kèm mã phiếu cũ); không số chứng từ + không ghi chú → 400 ô `ghiChu`; có ngày mà không số → 400 ô `soChungTu`; ngày sau hôm nay → 400 ô `ngayChungTu`; biến thể không có / trùng / hàng chiết → 400 ô `muc[i].bienTheId` | NV_KHO | 3 (bổ sung) |
| GET | `/api/quan-tri/kho/phieu-nhap?tuKhoa&tuNgay&denNgay&trang&kichThuoc` → `TrangResponse<PhieuNhapTomTatResponse {id, maPhieu, nhaCungCap, soChungTu, ngayChungTu, soDong, tongSoLuong, nguoiLap, thoiGian}>` (mới nhất trước; tuKhoa tìm mã phiếu / NCC / số chứng từ) · `/api/quan-tri/kho/phieu-nhap/{maPhieu}` → `PhieuNhapResponse` (không có → 404) · `/api/quan-tri/kho/nha-cung-cap` → `[String]` tên NCC đã dùng (≤ 50, gần đây trước) | NV_KHO | 3 (bổ sung) |
| GET | `/api/quan-tri/kho/chai-nguon` → `[TonKhoResponse]` các chai đang có cỡ chiết gắn vào · `/api/quan-tri/kho/chiet/{bienTheNguonId}` → `ChietHangResponse {nguon: TonKhoResponse, coChiet:[{bienThe: TonKhoResponse, soOngMoiChai}]}` | NV_KHO | 13 |
| POST | `/api/quan-tri/kho/phieu-chiet` `{bienTheNguonId, soChai, muc:[{bienTheId, soOng}], ghiChu?}` → 201 `PhieuChietResponse {thongBao, maPhieu, bienDong:[…], nguon, hangChiet:[…], canhBao:[…]}`; nguồn là hàng chiết → 400 ô `bienTheNguonId`; quá số chai còn bán được → 400 ô `soChai`; cỡ không gắn với nguồn / trùng → 400 ô `muc[i].bienTheId`; 0 ống hoặc tổng ml vượt → 400 ô `muc` | NV_KHO | 13 |
| – | (Lát 13) `GET /api/quan-tri/kho/lich-su` thêm `maPhieu`; `BienDongKhoResponse.maPhieu`; `TonKhoResponse.chietTuSku`; `BienTheRequest.bienTheNguonId`, `BienTheResponse` (quản trị) thêm `bienTheNguonId, nguonSku, nguonTen`; `MucGioHangResponse.doiTraDuoc`, `MucDonHangResponse.doiTraDuoc` | – | 13 |

**Nền tảng đã có (lát sau dùng lại, không viết lại)**

- Lấy id người đang gọi: tham số `Authentication auth` trong controller → `NguoiDungHienTai.id(auth)`.
- Báo lỗi nghiệp vụ: `throw NghiepVuException.khongHopLe("truong", "...")` (400), `.saiDangNhap` (401), `.khongCoQuyen` (403),
  `.khongTimThay` (404), `.trung("truong", "...")` (409). Lỗi `@Valid` tự thành 400 kèm `chiTiet` theo từng ô.
- Phân quyền chi tiết trong `/api/quan-tri/**`: `@PreAuthorize("hasRole('NV_KHO')")`… (đã bật `@EnableMethodSecurity`).
  `RoleHierarchy`: `CHU_CUA_HANG` tự có quyền của `NV_BAN_HANG` và `NV_KHO`, nên chỉ cần ghi vai trò nhân viên.
- Thêm đường GET công khai mới: sửa mảng `GET_CONG_KHAI` trong `SecurityConfig` (đã có sẵn `/api/san-pham/**`, `/api/danh-muc/**`,
  `/api/thuong-hieu/**`, `/api/goi-y/**`, `/api/banner/**`, `/api/bai-viet/**`, `/uploads/**`).
- Frontend: `useAuth()` (`phien`, `laNhanVien`, `dangNhap`, `dangXuat`, `doiHoTen`) trong `store/AuthContext.jsx`;
  chặn trang bằng `<YeuCauDangNhap danhSachVaiTro={[...]}>`; đọc lỗi bằng `docLoi(err)` (`utils/loi.js`); ô nhập `components/ONhap.jsx`
  (thêm `nhieuDong` = textarea, `luaChon=[{giaTri, nhan}]` + `chonTrong` = select).
- (Lát 2) Nhiều lỗi ô nhập cùng lúc: `NghiepVuException.nhieuLoi(map)` (400); không làm được do trạng thái dữ liệu: `.xungDot("...")` (409).
- (Lát 2) Lưu ảnh: `integration.storage.LuuTruAnh.luu(tep, "nhom", "tep")` → `/uploads/nhom/<ngẫu nhiên>.jpg|png|webp` (kiểm nội dung file,
  hủy giao dịch thì tự xóa file); xóa file sau khi lưu CSDL: `xoaSauKhiLuu(urls)`. Ảnh tối đa 5MB (lỗi trả ô `tep`). Vite proxy cả `/uploads`.
- (Lát 2) Phân trang trả `TrangResponse<T>` `{noiDung, trang, kichThuoc, tongSo, tongTrang}` (`TrangResponse.tu(page, chuyen)`), không trả `Page` của Spring.
- (Lát 2) Tạo slug: `service.TaoSlug.tu(chuoi, doDai)` (bỏ dấu tiếng Việt), `TaoSlug.khongTrung(goc, daCo)` thêm -2, -3.
- (Lát 2, nâng cấp 2026-11-25) **SKU tự tạo**: ô SKU của biến thể không bắt buộc; để trống thì khi lưu tạo
  = tên sản phẩm đầy đủ bỏ dấu (lấy cả EDP / EDT / EDC… có trong tên) + "-" + dung tích, chữ thường, ví dụ "Nước hoa Việt Nam" 50 ml →
  `nuoc-hoa-viet-nam-50`, "Nước hoa Việt Nam EDP" 50 ml → `nuoc-hoa-viet-nam-edp-50`; trùng biến thể khác thì thêm `-2`, `-3`.
  Tự gõ SKU vẫn được (lưu chữ thường; thay cho quy tắc cũ "lưu chữ in hoa"). SKU đã lưu **không tự đổi** khi sửa tên sản phẩm
  (SKU cũ chữ in hoa giữ nguyên, gõ lại khác hoa thường cũng không đổi); muốn tạo lại thì xóa trống ô SKU rồi lưu.
  Cột `bien_the.sku` nới 50 → 250 ký tự (tên sản phẩm tối đa 200). Form hiện SKU sẽ tạo bằng chữ mờ trong ô trống.
  Code: `QuanLySanPhamService.chotSku` (backend), `skuTuTao` trong `SuaSanPham.jsx` (chỉ để hiện trước).
- (Lát 2, sửa sau) **Ảnh sản phẩm là link ảnh trên web, 1–4 ảnh, lưu cùng form sản phẩm** (ô `hinhAnh` của POST / PUT,
  gửi cả danh sách, thay toàn bộ ảnh cũ). Ảnh đầu danh sách là ảnh chính ("Đặt làm ảnh chính" = đưa lên đầu); không có
  0 ảnh nên sản phẩm mới phải có ảnh ngay khi tạo. Đã bỏ 3 API tải / đặt ảnh chính / xóa ảnh (`…/hinh-anh`).
  Kiểm tra: link `http(s)` đầy đủ, ≤ 255 ký tự, không trùng; lỗi gắn ô `hinhAnh[i]`. Ảnh cũ giữ nguyên (kể cả file
  `/uploads/san-pham/…`) không kiểm tra lại; bỏ ảnh kiểu cũ thì file được xóa. `SanPham.datDanhSachAnh(links)` giữ nguyên
  ảnh có link trùng (giữ id). Sản phẩm đang có 0 ảnh (lúc đổi: "Dior Sauvage EDT") phải thêm ảnh ở lần sửa tới.
  `index.html` đặt `<meta name="referrer" content="same-origin">`: tải ảnh từ web khác không gửi Referer (tránh bị chặn hotlink).
- (Lát 2, sửa sau) **Logo thương hiệu là link ảnh trên web** (ô `logo` trong form thêm / sửa), không tải file lên nữa
  (đã bỏ `POST /api/quan-tri/thuong-hieu/{id}/logo`). Chỉ nhận link `http://` / `https://` đầy đủ, tối đa 255 ký tự; giữ nguyên
  logo cũ thì không kiểm tra lại. Logo kiểu cũ (file `/uploads/thuong-hieu/…`) vẫn hiện được, đổi / xóa thì file được xóa.
  Ảnh hiện với `referrerPolicy="no-referrer"`; link hỏng hiện "Lỗi ảnh". Web nguồn xóa ảnh thì logo mất – chủ cửa hàng tự thay link.
- (Lát 2) Chuẩn hóa tên trước khi lưu và kiểm tra trùng: `service.ChuanHoaChu.ten(s)` gộp mọi khoảng trắng liên tiếp
  (kể cả dấu cách không ngắt, tab) thành 1 dấu cách, bỏ hai đầu; `tenHoacNull(s)` cho ô không bắt buộc. Đang dùng cho tên
  thương hiệu, quốc gia, tên danh mục, tên sản phẩm. Trùng tên = khác nhau chỉ ở hoa thường / dấu / khoảng trắng (gạch nối vẫn là khác).
- (Lát 2) Frontend: `utils/sanPham.js` (`dinhDangTien`, `TEN_NONG_DO`, `TEN_GIOI_TINH`, `TEN_SAP_XEP`), `components/TheSanPham.jsx`, `components/PhanTrang.jsx`.
- (Lát 3) **Mọi thay đổi số tồn đi qua `KhoService`**: trong `@Transactional` gọi `khoService.khoaBienThe(id)` (SELECT … FOR UPDATE)
  rồi `giuHang(bt, sl, ghiChu, nguoi)` (trả false nếu không đủ) / `nhaHang` / `xuatKho` / `nhapTra`; mỗi lệnh tự ghi 1 dòng BienDongKho.
  Việc tự động ghi `nguoi = KhoService.HE_THONG`. Không sửa `tonThuc`, `dangGiu` trực tiếp.
- (Lát 3) Ngưỡng cảnh báo sắp hết: `app.kho.nguong-canh-bao` (mặc định 5) trong `application.properties`.
- (Lát 3) Frontend: `utils/kho.js` (`LOAI_BIEN_DONG`, `TINH_TRANG_TON`, `TEN_LOAI_PHIEU`, `dinhDangThoiGian`, `soCoDau`);
  nhãn màu `.nhan.do`, thông báo `.thong-bao.canh-bao`. Bộ lọc trang tồn kho / lịch sử nằm trên URL (`?tinhTrang=SAP_HET`, `?bienTheId=`).
- (Lát 4) Lát 5 đặt hàng từ giỏ: dùng `GioHangRepository.findByNguoiDungId`, chỉ cho đặt khi mọi dòng `MucGioHang.coTheMua()`
  (giống `GioHangResponse.coTheDatHang`), giữ hàng qua `KhoService.giuHang`, xong thì `gio.lamTrong()` (R21).
  Giới hạn mỗi biến thể: `app.gio-hang.so-luong-toi-da` (mặc định 10) – nên dùng lại cho đơn tại quầy.
- (Lát 4) Frontend: `useGioHang()` (`gio`, `soLuong`, `them`, `capNhat`, `xoa`, `lamTrong`, `taiLai`, `thongBaoGop`) trong
  `store/GioHangContext.jsx` – tự xử lý giỏ tạm (localStorage `gioHangTam`) hay giỏ CSDL, các hàm ném `Error(thongBao)`;
  `useYeuThich()` (`daThich(id)`, `doi(id)`) trong `store/YeuThichContext.jsx`; `components/NutYeuThich.jsx` (`coChu` = có chữ),
  `components/ChonSoLuong.jsx` (− ô số +, `toiDa`, `onDoi`). Sau khi đặt hàng ở lát 5 gọi `taiLai()` để số trên giỏ về 0.
- (Lát 5) **Hủy đơn đang giữ hàng** (lát 6 NV hủy, lát 7 khách hủy dùng lại): khóa đơn `DonHangRepository.khoaTheoId(id)` rồi
  `DonHangService.huyDangGiuHang(don, lyDo, nguoi)` – đổi DA_HUY + ghi lịch sử, nhả hàng từng biến thể, trả lượt mã. Chỉ cho
  CHO_XAC_NHAN / DA_XAC_NHAN / DANG_DONG_GOI (`TrangThaiDon.dangGiuHang()`); đơn đã giao shipper (hoàn về) và hoàn tiền phải tự làm.
- (Lát 5) Đổi trạng thái đơn luôn qua `DonHang.doiTrangThai(moi, nguoiDoi, ghiChu)` (hoặc `xacNhan`, `huy`): kiểm đúng mũi tên sơ đồ
  (`TrangThaiDon.chuyenDuocSang`), sai → 409, tự ghi LichSuTrangThaiDon. Thanh toán: `ThanhToan.doiTrangThai(moi)` (`TrangThaiTT.chuyenDuocSang`).
- (Lát 5) Người thực hiện ghi vào lịch sử đơn / kho: `DonHangService.tenNguoi(nguoiDung)` = "Họ tên (email)"; tự động = `KhoService.HE_THONG`.
- (Lát 5) Trả đơn cho khách: `DonHangResponse.tu(don, false, chuyenKhoan)` (ẩn `nguoiDoi`); trang quản trị lát 6 dùng `hienNguoiDoi = true`.
  `DonHangRepository.timIdQuaHanThanhToan(luc)` là mẫu truy vấn đơn theo trạng thái thanh toán cho trang đối soát (lát 7).
- (Lát 5) Frontend: `utils/donHang.js` (`TRANG_THAI_DON`, `TRANG_THAI_TT`, `PHUONG_THUC`, `LOAI_GIAM`, `TINH_TRANG_MA` – có `ten`, `mau`
  cho nhãn; `dinhDangNgay`, `giayConLai`, `dinhDangDemNguoc`), `components/FormDiaChi.jsx` (`banDau`, `onLuu` async, `onHuy`, `hienMacDinh`).
  Trang `ChiTietDonHang` là chỗ lát 7 thêm nút hủy (dùng `don.coTheHuy`) và trang "Đơn hàng của tôi".
- (Lát 6) **Thao tác trên đơn ở `XuLyDonService`**: mỗi thao tác khóa đơn → `kiem(d, nv, ThaoTac)` (sai trạng thái 409, sai vai trò 403)
  → đổi trạng thái → kho. Quy tắc nằm ở `hopLe` (trạng thái) và `coQuyen` (vai trò); response tự liệt kê `thaoTac` được làm,
  frontend chỉ hiện nút có trong danh sách. Thêm thao tác mới (ví dụ lát 7 "Xác nhận đã nhận chuyển khoản") thì thêm vào enum `ThaoTac`.
- (Lát 6) Tiền: `ThanhToan.xacNhanChuyenKhoan(maGiaoDich)` (→ DA_THANH_TOAN, ghi `thoiGianTT`) – lát 7 đối soát dùng lại rồi gọi
  `xacNhan` đơn; `ThanhToan.ghiDaThuHo()` (COD → CHO_THU_HO) – lát 7 đối soát chuyển tiếp CHO_THU_HO → DA_DOI_SOAT.
  Lưu ý "cần hoàn tiền" khi hủy / hoàn về đơn đã nhận tiền mới chỉ là ghi chú (`luuY`, lịch sử) – lát 9 làm hoàn tiền thật.
- (Lát 6) `DatHangService.giuHangVaThemMuc(don, Map<bienTheId, soLuong>, nguoi, dauLoi)` dùng chung cho đơn web và đơn tại quầy.
  `DonHangService.choNhanVien(d)` = `DonHangResponse` bản nhân viên (có QR chuyển khoản để gửi khách).
- (Lát 6) Frontend: `utils/donHang.js` thêm `KENH_BAN`, `TRANG_THAI_VD`, `THE_TRANG_THAI`, `NHAN_TAI_QUAY`. Phiếu in: phần tử `.phieu-in`
  chỉ hiện khi in (`@media print`), gọi `window.print()`. Ô tìm có gợi ý: lớp `.o-tim-goi-y` + `.ds-goi-y`.
- (Lát 6) Request JSON có ô đúng / sai **dùng `Boolean`** (không dùng `boolean`): Jackson 3 bật `FAIL_ON_NULL_FOR_PRIMITIVES`, thiếu ô là 400.

- (Lát 7) **Đối chiếu tiền một đơn: `DoiSoatService.apDung(donDaKhoa, soTienNhan, maGD, nguoi)`** (gọi trong giao dịch, trả `khop` + `lyDo`);
  `DoiSoatService.lyDoKhongDoiSoatDuoc(d)` = null khi đơn đang chờ đối soát. Lát 12 (VNPay) và lát 9 (hoàn tiền) dựa vào trạng thái tiền này.
  Xử lý nhiều dòng độc lập: `TransactionTemplate` mỗi dòng một giao dịch (mẫu cho các thao tác hàng loạt sau này).
- (Lát 7) `DonHangService.khachHuy(nguoiDungId, maDon, lyDo)`; nhóm trạng thái phía khách `DonHangService.NhomDonKhach`.
  `DonHangDieuKien.cuaKhach(...)`, `DonHangDieuKien.choDoiSoat(...)` (nạp kèm thanh toán, vận đơn).
- (Lát 7) Frontend: `utils/donHang.js` thêm `NHOM_DON_KHACH`, `BUOC_DON`, `LY_DO_KHACH_HUY`, `TAI_QUAY`, `tenDonViThu(donVi)`.
  Trang đơn của khách nhận `state.moHuy` để mở sẵn form hủy (nút "Hủy đơn" ở danh sách).

- (Lát 8) **Gửi email cho khách: `ThongBaoEmailService`** (service) – `baoDon(don, lyDoChoKhach)` gọi ngay sau khi đổi trạng thái đơn, tự chọn
  nội dung theo trạng thái hiện tại (CHO_XAC_NHAN = đặt hàng, DA_XAC_NHAN, DANG_GIAO, DA_GIAO, DA_HUY); đơn không gắn tài khoản thì bỏ qua.
  Thư được soạn trong giao dịch, **chỉ gửi khi giao dịch lưu thành công**, gửi ở luồng nền (`integration.mail.GuiEmail.guiSauKhiLuu`,
  dùng `applicationTaskExecutor`); lỗi Gmail chỉ ghi log. Mẫu HTML chung: `integration.mail.MauEmail` (`khung`, `doan`, `hop`, `nut`, `e()` thoát HTML).
  Lát sau (đổi trả, tài khoản nhân viên mới, VNPay) thêm phương thức vào `ThongBaoEmailService`.
- (Lát 8) `app.mail.bat=false` (hoặc chưa khai báo `spring.mail.username`) = không gửi, log `[Email chưa cấu hình – không gửi] tới …: <tiêu đề>`;
  khi đó link quên mật khẩu được in ra log (WARN) để vẫn thử được. Thử nhanh: chạy backend với `--app.mail.bat=false`.
- (Lát 8) Frontend: ~~`useAuth().doiToken(token)` thay token sau khi đổi mật khẩu~~ (bỏ ở lát 1 nâng cấp bảo mật: backend gửi cookie mới); trang Đăng nhập hiện `location.state.thongBao` (thông báo thành công).

- (Lát 9) **Đổi trả ở `DoiTraService`** (mẫu giống `XuLyDonService`: khóa yêu cầu → `kiem(y, nv, ThaoTac)` → đổi trạng thái qua method của
  `YeuCauDoiTra`); bước xử lý suy ra bằng `YeuCauDoiTra.buoc()`. Hoàn tiền luôn qua `ThanhToan.hoanTien(soTien, ghiChu)` / `conHoanDuoc()`
  (mọi cách thanh toán, cả VNPay – hoàn qua API VNPay đã bỏ 2026-12-02). `DonHang.thoiDiemGiao()` = lúc DA_GIAO (lát 10 dùng để kiểm "đã nhận hàng" khi đánh giá).
  `DatHangService.taoDonDoiHang(...)` tạo đơn mới không qua giỏ. `KhoService.nhapTraHong` = NHAP_TRA + HONG cho chai trả về bị hỏng.
- (Lát 9) `ThongBaoEmailService`: `doiTraDaNhan`, `doiTraDuocDuyet`, `doiTraBiTuChoi`, `doiTraHoanTat`, `daHoanTienDonHuy`. `DonHangQuanTriResponse.doiTra`,
  `ThanhToanResponse.soTienHoan / thoiGianHoan / ghiChuHoan` đã có cho báo cáo lát 11 (doanh thu thực = soTien − soTienHoan).
- (Lát 9) Frontend: `utils/doiTra.js` (`HINH_THUC_DT`, `BUOC_DOI_TRA`, `THE_BUOC_DOI_TRA`, `TIEN_TRINH_DOI_TRA`, `LY_DO_DOI_TRA`, `KET_QUA_KT`).

- (Lát 10) **Điểm đánh giá lưu sẵn trên SanPham** (`tongSoSao`, `soDanhGia`, `diemDanhGia`): mọi thay đổi đánh giá đi qua `DanhGiaService`
  (khóa dòng sản phẩm → khóa đánh giá → cộng / trừ bằng `SanPham.themDiem` / `boDiem`). `SanPhamTomTatResponse`, `SanPhamChiTietResponse` đã có
  `diemTrungBinh` (null = chưa có), `soDanhGia`; `BoLocSanPham.SapXep.DANH_GIA` sắp theo điểm. SanPham thêm `@DynamicUpdate`.
- (Lát 10) **Lát 11 khóa / mở khóa tài khoản phải gọi `DanhGiaService.truocKhiDoiTrangThaiTaiKhoan(nguoiDungId, seHoatDong)`** trong cùng giao dịch,
  *trước* khi đổi `dangHoatDong` (R18: đánh giá của tài khoản bị khóa không hiện và không tính điểm). Báo cáo lát 11 có thể đếm đánh giá qua
  `DanhGiaRepository`. Kiểm "đã nhận sản phẩm": `MucDonHangRepository.daNhanSanPham(nguoiDungId, sanPhamId)`.
- (Lát 10) Frontend: `components/SoSao.jsx` (`SoSao` hiện sao lẻ, `ChonSao`), `components/KhungDanhGia.jsx`, `components/NoiDungBaiViet.jsx`
  (hiện nội dung chữ thường an toàn, không dùng HTML), `utils/noiDung.js` (`LOAI_BAI_VIET`, `TINH_TRANG_DANH_GIA`, `DANH_CHO`, `DIP_DUNG`,
  `MUI_HUONG`, `NGAN_SACH`, `laLienKetNgoai`). Nút dạng chữ: lớp `.nut-chu`.

- (Lát 11) Quản lý tài khoản ở `QuanLyNguoiDungService` (khóa dòng `NguoiDungRepository.khoaTheoId` → kiểm thao tác → đổi); danh sách lọc bằng
  `NguoiDungDieuKien`. `VaiTro.ten()` = tên tiếng Việt (email, thông báo). Số liệu tiền theo kỳ: `ThanhToanRepository.tienNhan / tienHoan`
  (lát 12 VNPay tự vào báo cáo khi ghi `thoiGianTT`, `DA_THANH_TOAN`). `ThongBaoEmailService.taiKhoanNhanVienMoi`, `vaiTroDaDoi`.
- (Lát 11) Frontend: `components/BieuDoCot.jsx` (biểu đồ cột một chuỗi, `soGon(so)` = 1,5 tr / 500 N), màu biểu đồ `--bieu-do` (#a8711c, đã kiểm
  độ tương phản / độ đậm màu); `utils/nguoiDung.js` (`NHOM_NGUOI_DUNG`, `VAI_TRO_NHAN_VIEN_TAO`, `MOI_VAI_TRO`, `MAU_VAI_TRO`, `VIEC_CUA_VAI_TRO`);
  thẻ số liệu tĩnh dùng `<div>` trong `.the-so-lieu` (nút bấm vẫn là `<button>`).

- (Lát 12) **Thanh toán online ở `ThanhToanOnlineService`**: `dangBat()` (cổng đã có khóa), `lyDoKhongDung(pt, soTien)`, `taoLink`, `ipnVnPay`,
  `apDung` (ghi kết quả cổng). Đã bỏ 2026-12-02: `kiemTraLai`, `kiemTraTheoId`, `hoanQuaCong` (tra cứu / hoàn qua API VNPay, lỗi do môi trường sandbox).
  Cổng: `integration.payment.VnPayClient` (tạo link, kiểm chữ ký IPN), kết quả chung `KetQuaCong`. `PhuongThuc.online()`, `.ten()`.
- (Lát 12) Mã tham chiếu gửi cổng = `maDon-yyyyMMddHHmmss` (`ThanhToan.maThamChieu`): IPN tách mã đơn ở trước dấu gạch; VNPay cần thời điểm tạo
  khi tra cứu / hoàn nên lấy từ phần sau dấu gạch. Đã trả thì `maThamChieu` = lần trả thành công, `maGiaoDich` = mã GD của cổng (dùng khi hoàn).
- (Lát 12) Frontend: `moTrangThanhToan(axiosClient, maDon)` trong `utils/donHang.js`; `PHUONG_THUC.*.online`; `ThanhToanResponse.maGiaoDich / ketQuaCong`.
- (Lát 12) `HaluBackendApplication` bật `com.sun.security.enableAIAcaIssuers`: VNPay sandbox dùng gốc Sectigo R46 mà JDK 21.0.5 chưa có – Java tự tải
  chứng chỉ trung gian để nối tới gốc USERTrust (vẫn kiểm tra đầy đủ). Không bật thì tra cứu / hoàn VNPay lỗi "PKIX path building failed".

**Quyết định / thay đổi so với thiết kế** (ghi lại để session sau không làm ngược)

- Dùng Spring Boot 4.1.2 thay cho Spring Boot 3 ghi trên drawio (Initializr đã bỏ bản 3).
- JWT dùng `spring-security-oauth2-resource-server` + `spring-security-oauth2-jose` (Nimbus, HS256, phiên bản do Spring Boot quản lý), không dùng jjwt.
  Token: `sub` = id người dùng, `iss` = `halu-perfume`, claim `vaiTro`, hạn `app.jwt.expiration-minutes`.
- Mỗi yêu cầu có token đều đọc lại NguoiDung trong CSDL (`NguoiDungJwtConverter`): vai trò lấy từ CSDL, tài khoản bị khóa bị chặn ngay (401)
  dù token còn hạn. Đổi vai trò có hiệu lực ngay, không cần đăng nhập lại.
- `dangKy`, `dangNhap`, `doiMatKhau` của sơ đồ lớp nằm ở `TaiKhoanService` (cần mã hóa BCrypt, tạo token); entity giữ
  `capNhatThongTin`, `khoaTaiKhoan`, thêm `moKhoaTaiKhoan`, `doiVaiTro` (dùng ở lát 11).
- Email lưu chữ thường (không phân biệt hoa thường khi đăng nhập), không cho sửa email. Số điện thoại không bắt buộc, 10 số bắt đầu bằng 0.
  Mật khẩu 8–64 ký tự.
- Đăng ký / đăng nhập bỏ qua token cũ (header `Authorization`, từ nâng cấp bảo mật 2026-12-02 là cookie `halu_token`) – token cũ hết hạn không chặn đăng nhập lại. Frontend: 401 ở API khác → xóa phiên, về `/dang-nhap`.
- Chủ cửa hàng mặc định: `app.admin.email` / `app.admin.password` (và `app.admin.name` tùy chọn) trong `application-local.properties`;
  chỉ tạo khi CSDL chưa có `CHU_CUA_HANG`.
- ~~Đổi mật khẩu chưa thu hồi token cũ~~ → lát 8 đã thu hồi (xem quyết định lát 8).
- JVM đặt múi giờ mặc định Asia/Ho_Chi_Minh trong `HaluBackendApplication.main`.
- (Lát 2) Quản lý sản phẩm, danh mục, thương hiệu chỉ `CHU_CUA_HANG` (`@PreAuthorize` cả controller). NV kho xem biến thể để nhập kho làm ở lát 3.
- (Lát 2) `BienThe.giaKhuyenMai` là `Long`, null = không khuyến mãi (gửi 0 cũng thành null); phải nhỏ hơn `gia`.
  SKU duy nhất toàn hệ thống (xem quyết định "SKU tự tạo"); trong một sản phẩm không trùng dung tích. Mỗi sản phẩm tối đa 20 biến thể, 1–4 ảnh (xem quyết định "Ảnh sản phẩm là link").
- (Lát 2) Sản phẩm và biến thể lưu chung một form (PUT cả danh sách): có `id` = sửa, không `id` = thêm, biến thể cũ vắng mặt = xóa.
  Biến thể còn tồn kho (`tonThuc` hoặc `dangGiu` > 0) không xóa được, chỉ bỏ chọn "Đang bán".
- (Lát 2) Xóa sản phẩm: đã có đơn **hoặc còn tồn kho** → chỉ ẩn (`daXoa=false`). Kiểm tra "đã có đơn" hiện luôn trả false
  (`QuanLySanPhamService.daCoDonHang`): **lát 5 phải thay bằng truy vấn MucDonHang**. (Lát 3 đã thêm: đã có BienDongKho → chỉ ẩn, `khongXoaDuoc`.)
- (Lát 2) Danh mục / thương hiệu còn sản phẩm thì không xóa được (409), chưa làm chức năng chuyển hàng loạt sản phẩm sang danh mục khác.
- (Lát 2) Trang khách hiện mọi sản phẩm đang bán có ≥ 1 biến thể đang bán, **kể cả hết hàng** (nhãn "Hết hàng", lọc `conHang=true`
  để chỉ xem còn hàng) – vì biến thể mới có tồn 0 cho tới khi nhập kho. Khách không thấy số tồn, chỉ thấy còn / hết.
- (Lát 2) Tìm từ khóa: tách theo khoảng trắng, mỗi từ phải có trong tên sản phẩm, tên thương hiệu hoặc nhóm hương; không phân biệt
  hoa thường và dấu (nhờ collation `utf8mb4_0900_ai_ci` của MySQL). Sắp theo giá dùng giá hiện tại thấp nhất của biến thể đang bán.
- (Lát 2) Slug bỏ trống thì tự tạo từ tên (trùng thì thêm -2, -3); tự nhập mà trùng thì báo lỗi. Slug `nhom-huong` dành cho API.
- (Lát 2) "Ghi nhật ký người sửa" (sơ đồ 2.4) hiện là log của backend (`Người dùng #id sửa sản phẩm #id`), chưa lưu bảng.
- (Lát 2) `SanPham.diemTrungBinh()` để lát 10 (cùng DanhGia). `hibernate.default_batch_fetch_size=50` để danh sách không bị N+1.
- (Lát 3) Ba loại phiếu của NV kho map sang LoaiBienDong: `NHAP_KHO` → NHAP, `HANG_HONG` → HONG, `KIEM_KE` → DIEU_CHINH.
  Nhà cung cấp, số lô, chứng từ không có cột riêng: gộp vào `ghiChu` ("Nhà cung cấp: … · Số lô: … · Chứng từ: …").
  Thêm thuộc tính `BienDongKho.anh` (ảnh chai hỏng, `/uploads/kho/…`) theo sơ đồ 2.5.
- (Lát 3) `BienDongKho.soLuong` có dấu (+ tăng / − giảm); GIU_HANG / NHA_GIU là thay đổi của `dangGiu`, loại khác là của `tonThuc`.
  `tonSau` = tonThuc sau thay đổi. `nguoiThucHien` = "Họ tên (email)". Lịch sử chỉ thêm, không sửa / xóa.
- (Lát 3) Luôn giữ `tonThuc ≥ dangGiu`: hàng hỏng chỉ trừ tối đa `conLai`; kiểm kê không được nhỏ hơn `dangGiu` (báo lỗi, xử lý đơn trước).
  Hàng hỏng bắt buộc lý do; kiểm kê lệch bắt buộc lý do; kiểm kê khớp số thì **không ghi lịch sử** (đúng sơ đồ 2.5).
  Form nhập kho có ô tick "đã kiểm hàng (đúng SKU, đủ số lượng, tem, hạn dùng)" – chỉ kiểm ở frontend.
- (Lát 3) Cảnh báo sắp hết chỉ tính biến thể **đang bán và sản phẩm đang bán**, khi `conLai ≤ ngưỡng` (hết hàng = 0).
  Cảnh báo hiện ở trang Tồn kho, sau mỗi phiếu và ở trang Tổng quan (chủ cửa hàng, NV kho); gửi email cảnh báo để lát 8 nếu cần.
- (Lát 3) Tồn kho: quyền `NV_KHO` (chủ cửa hàng có qua RoleHierarchy). NV bán hàng chưa xem được tồn (xem lại ở lát 6 khi tạo đơn tại quầy).
- (Lát 3) `BienThe` có `@DynamicUpdate` (sửa giá ở form sản phẩm không ghi đè số tồn); thao tác kho khóa dòng bằng `PESSIMISTIC_WRITE`.
- (Lát 3) Hibernate tạo cột enum `loai` thành kiểu `enum(...)` của MySQL: thêm giá trị mới vào `LoaiBienDong` thì phải `ALTER TABLE` tay (lát 13: Hibernate 7 đã tự thêm, xem cuối mục 8)
  (ddl-auto=update không sửa cột có sẵn).
- (Lát 4) **Bỏ vào giỏ không giữ hàng**: chỉ kiểm tra số còn bán được (`conLai`) lúc thêm / tăng số lượng; hàng chỉ được giữ khi đặt (lát 5).
  Vì vậy giỏ có thể trở thành hết hàng sau khi thêm: dòng báo `HET_HANG` / `KHONG_DU`, không tự sửa số lượng.
- (Lát 4) Giá trong giỏ luôn là giá hiện tại của biến thể (không chép giá như MucDonHang). `tamTinh` chỉ cộng các dòng mua được.
- (Lát 4) Giới hạn: mỗi biến thể tối đa `app.gio-hang.so-luong-toi-da` (10) chai, giỏ tối đa 30 dòng. Khách không thấy số tồn,
  chỉ khi chọn nhiều hơn số còn mới báo "Chỉ còn N sản phẩm".
- (Lát 4) Sản phẩm / biến thể bị ẩn: dòng giỏ vẫn giữ, báo "ngừng bán" (R4); dòng yêu thích vẫn giữ nhưng không hiện, bán lại thì hiện lại.
  Biến thể / sản phẩm / tài khoản bị xóa thì dòng giỏ, dòng thích tự xóa theo (`@OnDelete` → `ON DELETE CASCADE` trong MySQL).
- (Lát 4) Khách vãng lai: giỏ tạm `[{bienTheId, soLuong}]` trong localStorage `gioHangTam`, giá / còn hàng hỏi `POST /api/gio-hang/tam`.
  Đăng nhập (hoặc đăng ký) xong thì tự gộp vào giỏ CSDL: cộng dồn số lượng, giảm cho vừa hàng còn / giới hạn, bỏ dòng ngừng bán / hết hàng,
  báo lại các thay đổi ở trang giỏ hàng. Yêu thích chỉ dành cho người đã đăng nhập.
- (Lát 4) Mọi vai trò đã đăng nhập đều có giỏ / yêu thích (không chặn nhân viên). `MucGioHang`, `YeuThich` dùng khóa ghép `@EmbeddedId` + `@MapsId`;
  `YeuThich` cài `Persistable` để lưu thẳng bản ghi mới.
- (Lát 5) Đặt hàng lấy **toàn bộ giỏ** (không chọn từng dòng), chỉ khi mọi dòng mua được. Một giao dịch: khóa biến thể theo id tăng dần
  → kiểm còn bán / đủ hàng → `giuHang` → chép MucDonHang (giá hiện tại) → khóa mã + tăng lượt → phí ship → ThanhToan → lịch sử → `gio.lamTrong()`.
  Lỗi ở đâu cũng rollback hết (không giữ hàng, không tốn lượt mã). Lỗi tồn kho gom các dòng vào 1 câu 409.
- (Lát 5) `KhoService.khoaBienThe` thêm `entityManager.refresh(bt, PESSIMISTIC_WRITE)`: biến thể đã đọc trước trong cùng giao dịch (qua giỏ / đơn)
  thì Hibernate trả bản cũ trong bộ nhớ dù câu FOR UPDATE đã chạy – refresh đọc lại số tồn mới nhất. Mã giảm giá khóa theo cách tương tự.
- (Lát 5) Khách gửi `tongTienDuKien` (số đang thấy); backend tính lại khác số đó → 409, trang đặt hàng tự tính lại để khách xem rồi bấm lại.
- (Lát 5) Phí giao hàng không phụ thuộc địa chỉ: `app.order.phi-ship` (30.000) cố định, miễn phí khi tạm tính ≥ `app.order.mien-phi-ship-tu`
  (1.000.000; 0 = không miễn phí).
- (Lát 5) Mã giảm giá: tính trên tạm tính (tiền hàng), không trừ phí ship, không vượt tạm tính. PHAN_TRAM 1–100 (giamToiDa 0 = không giới hạn),
  SO_TIEN ≥ 1.000 ₫. Ngày bắt đầu / hết hạn tính cả ngày. `soLuot` là tổng lượt cho mọi khách (chưa giới hạn mỗi khách một lần).
  `daDung` = số đơn chưa hủy đang dùng mã: đơn hủy thì trả lại lượt. Mã đã gắn đơn (kể cả đơn hủy) không xóa được – muốn ngừng thì sửa ngày hết hạn.
  Mã lưu chữ in hoa; khách gõ thường vẫn nhận.
- (Lát 5) Mã đơn `HL` + `yyMMdd` + 4 ký tự (bỏ O/0/I/1), ví dụ `HL261108ADQJ`; cũng là `ThanhToan.noiDungCK`. Khách tra đơn theo mã đơn, không theo id.
- (Lát 5) Thêm `ThanhToan.hanThanhToan` (không có trong drawio): đặt chuyển khoản → hạn = lúc đặt + `app.order.hold-minutes` (30 phút); COD = null.
  `HuyDonQuaHanScheduler` chạy mỗi `app.order.quet-qua-han-ms` (60s): đơn CHO_XAC_NHAN + CHUA_THANH_TOAN + quá hạn → hủy, nhả hàng
  (lịch sử ghi "Hệ thống"), mỗi đơn một giao dịch, khóa đơn rồi kiểm lại (NV vừa xác nhận tiền thì bỏ qua). **COD không có hạn**: giữ hàng tới khi NV xử lý (lát 6).
  Thử nhanh: chạy backend với `--app.order.hold-minutes=1 --app.order.quet-qua-han-ms=15000`.
- (Lát 5) VietQR: ảnh lấy từ `https://img.vietqr.io/image/{bin}-{soTK}-compact2.png?amount&addInfo&accountName` (`integration.payment.VietQR`),
  tài khoản đọc từ `app.bank.bin`, `app.bank.account-number`, `app.bank.account-name`, `app.bank.name` (tên hiện cho khách, tùy chọn).
  Chưa khai báo → `chuyenKhoan.daCauHinh = false`: vẫn cho đặt, trang đơn báo khách liên hệ cửa hàng.
- (Lát 5) VNPay hiện ở trang đặt hàng nhưng bị khóa ("Sắp ra mắt"), backend từ chối (lát 12). Email xác nhận đơn để lát 8.
- (Lát 5) `DonHang.nguoiDung` cho phép trống (R10 đổi thành 0..1) để lát 6 tạo đơn tại quầy cho khách lẻ. Đơn chép người nhận / SĐT / địa chỉ
  lúc đặt (không khóa ngoại tới DiaChi). Địa chỉ: tỉnh/thành + phường/xã (2 cấp) + chi tiết, nhập tay; SĐT bắt buộc 10 số; tối đa 10 địa chỉ;
  bỏ tick "mặc định" ở địa chỉ đang mặc định không có tác dụng (phải chọn địa chỉ khác làm mặc định).
- (Lát 5) Lịch sử trạng thái trả cho khách không có `nguoiDoi` (không lộ email nhân viên). Danh sách "Đơn hàng của tôi" và nút hủy để lát 7.
- (Lát 5) `QuanLySanPhamService.daCoDonHang` đã dùng `MucDonHangRepository.existsByBienTheId` (kể cả đơn đã hủy).
- (Lát 6) Phân công: NV bán hàng xác nhận, hủy, tạo đơn tại quầy; NV kho đóng gói, vận đơn, bàn giao, kết quả giao, nhận hàng hoàn
  và hủy khi đang đóng gói (hết hàng / chai hỏng, đúng sơ đồ trạng thái). Mọi nhân viên xem được danh sách, chi tiết đơn. Chủ cửa hàng làm hết.
- (Lát 6) **Đơn trả trước chưa nhận tiền không xác nhận được** (409, kèm lưu ý "chờ khách chuyển khoản"): xác nhận tiền ở trang Đối soát
  (lát 7). COD xác nhận ngay. Vì vậy tới lát 7, đơn chuyển khoản web chỉ có thể chờ hoặc bị hủy.
- (Lát 6) S20 tách nút "Đã đóng gói" thành 3 bước: **Bắt đầu đóng gói** (DA_XAC_NHAN → DANG_DONG_GOI, in phiếu đóng gói để soạn hàng)
  → **Nhập vận đơn** (đơn vị, mã, phí ship thật; tạo VanDon CHO_LAY, in phiếu giao) → **Đã bàn giao shipper** (trừ kho `xuatKho`,
  DonHang và VanDon = DANG_GIAO). Vận đơn sửa được tới lúc bàn giao. Mã vận đơn lưu chữ in hoa, duy nhất.
- (Lát 6) Kết quả giao do NV kho tự chọn: **Đã giao** → VanDon, DonHang = DA_GIAO, COD chưa trả → ThanhToan = CHO_THU_HO (**bỏ 2026-11-20**, xem cuối mục 8);
  **Hoàn về** (bắt buộc lý do) → chỉ VanDon = HOAN_VE, đơn vẫn DANG_GIAO; **Đã nhận lại hàng** → `nhapTra` từng dòng, DonHang = DA_HUY
  (lịch sử ghi lý do hoàn), trả lượt mã giảm giá. Chai vỡ khi hoàn thì NV kho lập thêm phiếu hàng hỏng. DA_GIAO → HOAN_TAT (hết hạn đổi trả) để lát 9.
- (Lát 6) Thêm vào `VanDon` (khác drawio): `ngayTao`, `ghiChu` (lý do hoàn); `ngayGiao` = lúc khách nhận (DateTime). `phiShip` của vận đơn
  là tiền cửa hàng trả đơn vị vận chuyển (chỉ nhân viên thấy), khác `DonHang.phiShip` khách trả. `tienThuHo` = tổng tiền nếu COD chưa trả, còn lại 0.
- (Lát 6) Đơn tại quầy / Zalo / Facebook (UC18): giữ hàng, mã giảm giá, kiểm `tongTienDuKien` như đơn web; phí ship để trống = bảng phí
  chuẩn, nhân viên được nhập số khác. COD hoặc chuyển khoản "đã thấy tiền" (→ DA_THANH_TOAN) thì **xác nhận luôn**; chuyển khoản chưa có tiền
  thì chờ như đơn web (có hạn, quá hạn tự hủy; mở đơn lấy QR gửi khách). Gắn tài khoản khách (tìm theo email / SĐT / tên) hoặc để khách lẻ.
- (Lát 6) **Nhận tại quầy** (chỉ kênh CUA_HANG): không địa chỉ (ghi "Nhận tại cửa hàng"), không phí ship, không vận đơn, phải trả ngay
  (tiền mặt = COD, hoặc chuyển khoản đã thấy tiền); đơn đi hết DA_XAC_NHAN → DANG_DONG_GOI → DANG_GIAO → DA_GIAO trong 1 lần (mỗi bước
  1 dòng lịch sử, đúng sơ đồ), trừ kho ngay; tiền mặt ghi CHO_THU_HO để đối soát tiền két ở lát 7. Không thêm `PhuongThuc.TIEN_MAT`
  (cột enum MySQL phải ALTER tay).
- (Lát 6) Email báo trạng thái đơn (S16) để lát 8. Chưa có tài khoản NV để thử phân quyền theo vai trò (tạo ở lát 11); đã thử bằng chủ cửa hàng.

- (Lát 7) Khách chỉ tự hủy khi CHO_XAC_NHAN (đúng S9); đơn đã xác nhận báo liên hệ cửa hàng. Đơn tại quầy gắn tài khoản khách cũng hiện
  trong "Đơn hàng của tôi". Hủy dùng lại `huyDangGiuHang`; đơn đã nhận tiền (hiếm ở CHO_XAC_NHAN) chỉ ghi chú "cần hoàn tiền" (lát 9).
- (Lát 7) **Đối soát khớp = bằng đúng số tiền** (`ThanhToan.soTien`). Thiếu / thừa → không đổi gì, báo số chênh; khách chuyển bù thì NV nhập tổng.
  Chuyển khoản khớp → `xacNhanChuyenKhoan` rồi **tự xác nhận đơn** (lịch sử ghi "Đã nhận chuyển khoản … đơn được xác nhận", người = NV đối soát) –
  không cần bấm "Xác nhận" riêng. Danh sách chờ chuyển khoản chỉ gồm đơn còn CHO_XAC_NHAN (kể cả đã quá hạn mà tác vụ chưa kịp hủy:
  tiền về thì vẫn xác nhận được). Đơn đã bị hủy mà khách lỡ chuyển tiền: không đối soát được (báo "cần hoàn lại cho khách"), xử lý tay / lát 9.
- (Lát 7) COD: so với tổng tiền đơn (tiền thu hộ), **chưa trừ phí ship** của đơn vị vận chuyển (phí ship thật ghi riêng ở vận đơn).
  `doiSoatCOD` thêm tham số `maChungTu` (mã bảng kê / phiếu thu, tùy chọn) lưu vào `maGiaoDich` – đã sửa sơ đồ lớp.
  Tiền mặt tại quầy (CHO_THU_HO, không có vận đơn) đối soát chung, nhóm "Tiền mặt tại quầy" (`donVi=TAI_QUAY`).
  Đối soát COD không ghi LichSuTrangThaiDon (đơn không đổi trạng thái), chỉ ghi log backend; chưa có bảng lịch sử đối soát.
- (Lát 7) Quyền đối soát: `NV_BAN_HANG` (chủ cửa hàng qua RoleHierarchy), cả trang Đối soát lẫn nút `DOI_SOAT` trên chi tiết đơn.
- (Lát 7) Dữ liệu thử để lại trong CSDL: sản phẩm "Sản phẩm thử lát 7 TEST7-81271" (đã ẩn), khách `khach.thu.lat7.*@example.com`
  (2 tài khoản, một lần chạy hỏng giữa chừng), đơn HL2611089J8W (đã hủy), HL2611087P46 (đã xác nhận, đang giữ 1 chai), HL2611087FAW (đã giao, đã đối soát).

- (Lát 8) Thêm lớp `MaDatLaiMatKhau` (R22) và `NguoiDung.matKhauDoiLuc` (đã sửa sơ đồ lớp). CSDL chỉ lưu **SHA-256 của mã**, mã thật chỉ có trong link
  email (`app.frontend-url/dat-lai-mat-khau?ma=…`, 32 byte ngẫu nhiên). Hạn `app.mat-khau.han-dat-lai-phut` (30). Tạo mã mới thì xóa mã chưa dùng cũ;
  đặt lại xong thì mã thành đã dùng. Dọn mã hết hạn > 1 ngày lúc 3 giờ sáng (`QuenMatKhauService.donMaCu`).
- (Lát 8) Quên mật khẩu với email chưa đăng ký / tài khoản bị khóa: không gửi gì nhưng trả **cùng một câu** như thành công (không cho dò email).
  Đặt lại xong **không tự đăng nhập**: chuyển về trang Đăng nhập kèm thông báo.
- (Lát 8) **Đổi / đặt lại mật khẩu thu hồi mọi token cũ**: `NguoiDungJwtConverter` từ chối token có `iat` trước `matKhauDoiLuc` (so tới giây) → 401.
  Đổi mật khẩu trong trang Tài khoản trả token mới nên thiết bị đang dùng không bị đăng xuất. Cả hai cách đều gửi email "Mật khẩu đã được thay đổi".
- (Lát 8) Email đơn hàng gửi ở các mốc: đặt hàng (web, và đơn tại quầy / Zalo / FB có gắn tài khoản), xác nhận (NV xác nhận hoặc đối soát chuyển khoản khớp),
  bàn giao vận chuyển, đã giao (đơn nhận tại quầy: "hóa đơn mua hàng"), hủy. **Không gửi** khi bắt đầu đóng gói, nhập vận đơn, báo "hoàn về"
  (việc nội bộ), đối soát COD. Lý do hủy NV nhập **được gửi cho khách** (nhãn ô nhập đã ghi rõ); đơn đã trả tiền bị hủy thì thư báo cửa hàng sẽ liên hệ hoàn tiền.
- (Lát 8) Gmail: thư ghi người gửi `app.mail.ten-nguoi-gui` (HALU Perfume) <`spring.mail.username`>; thời gian chờ SMTP 10 giây. Ảnh QR trong thư là link
  img.vietqr.io (Gmail tải được). Chưa làm: email cảnh báo sắp hết hàng (lát 3 để ngỏ), email tài khoản nhân viên mới (S13, lát 11), email thanh toán VNPay (lát 12).
- (Lát 8) Dữ liệu thử để lại: khách `khach.thu.lat8.*@example.com` (2 tài khoản), đơn HL2611089P4F, HL261108BF34 (đều đã hủy, đã nhả hàng).
  Sản phẩm thử lát 7 được bật bán tạm rồi ẩn lại.

- (Lát 9) Thêm lớp **`MucDoiTra`** (R23, R25: khách chọn chai nào, bao nhiêu chai; kho ghi `soHong` từng dòng) và **R24 đơn đổi hàng**
  (`YeuCauDoiTra.donDoi`); `YeuCauDoiTra` thêm người / thời điểm từng bước, `phanHoi` (hướng dẫn gửi hàng hoặc lý do từ chối), `ghiChuKiemTra`,
  `ghiChuHoanTat`; `ketQuaKiemTra` là tóm tắt (có chai hỏng → HONG). `ThanhToan` thêm `thoiGianHoan`, `ghiChuHoan`. Đã sửa sơ đồ lớp, trạng thái.
- (Lát 9) **Hạn đổi trả** `app.doi-tra.so-ngay` (7) tính từ lúc đơn sang DA_GIAO (mọi kênh, kể cả nhận tại quầy). Mỗi đơn chỉ 1 yêu cầu đang mở
  (CHO_DUYET / DA_DUYET); trả từng phần được, tổng chai trả (trừ yêu cầu bị từ chối) ≤ số đã mua. Ảnh tùy chọn, 1 ảnh, lưu `/uploads/doi-tra/`.
  Đơn có yêu cầu đang mở thì tác vụ hết hạn chờ tới khi xong mới chuyển HOAN_TAT. Đơn HOAN_TAT không đổi trả được nữa.
- (Lát 9) Phân công: NV bán hàng duyệt / từ chối / hoàn tất; NV kho kiểm tra hàng về; mọi nhân viên xem. Thêm mũi tên **DA_DUYET → TU_CHOI**
  (khách không gửi hàng / gửi sai hàng) khi kho chưa kiểm tra; đã kiểm tra (đã nhập kho) thì không từ chối được. Hoàn tất bắt buộc sau kiểm tra.
- (Lát 9) **Kho khi kiểm tra**: chai nguyên vẹn → `nhapTra` (NHAP_TRA, bán tiếp được); chai hỏng → NHAP_TRA rồi HONG ngay (tồn bán được không đổi,
  lịch sử thấy chai đã về và bị loại, gắn ảnh khách gửi). Không cần NV kho lập phiếu hàng hỏng riêng.
- (Lát 9) **Giá trị hàng trả** = Σ(giá đã mua × số chai trả) × (tạm tính − giảm giá) / tạm tính (chia mã giảm giá theo tỉ lệ, không hoàn phí ship).
  Hoàn tiền: đề xuất số này, NV nhập số thật đã chuyển (1 ₫ … `conHoanDuoc` = đã nhận − đã hoàn). Tiền chưa về cửa hàng (COD còn CHO_THU_HO)
  thì không hoàn được – phải đối soát trước (409). Hoàn nhiều lần vẫn HOAN_TIEN, cộng dồn `soTienHoan` (thêm vòng HOAN_TIEN → HOAN_TIEN).
  Mọi cách thanh toán (cả VNPay, từ 2026-12-02): NV tự chuyển khoản trả rồi ghi nhận.
- (Lát 9) **Đổi hàng**: NV chọn hàng giao (mặc định đúng biến thể khách trả, đổi được sang sản phẩm khác), tạo đơn mới: kênh như đơn gốc
  (nhận tại quầy → CUA_HANG), gắn tài khoản khách, địa chỉ mặc định của đơn gốc, **không phí ship**, `giamGia` = giá trị hàng trả (≤ tiền hàng mới),
  COD thu phần chênh lệch; đơn **đã xác nhận ngay**, giữ / trừ kho theo luồng S20 (nhận tại quầy: đi thẳng tới DA_GIAO). Hàng đổi rẻ hơn: **không hoàn phần dư**.
  Đơn 0 ₫: `ThanhToan.ghiDaThuHo()` tự chuyển tiếp DA_DOI_SOAT (không có tiền để đối soát). Không gửi email "đã xác nhận" cho đơn đổi (email hoàn tất đã báo mã đơn).
- (Lát 9) Hoàn tiền đơn đã hủy (NV hủy / hàng hoàn về / khách hủy đơn đã trả): NV bán hàng bấm "Đã hoàn tiền" → hoàn **toàn bộ** số còn lại, email cho khách.
  Đơn bị hủy rồi khách mới chuyển tiền (lát 7) vẫn xử lý tay (tiền đó không được ghi vào ThanhToan).
- (Lát 9) Dữ liệu thử để lại: khách `khach.thu.lat9.114272@example.com`, đơn HL2611087TU2 (tại quầy, đã hoàn 500.000 ₫), đơn đổi 0 ₫ (đã giao),
  HL261108UH47 (Zalo, đã hủy, đã hoàn); yêu cầu đổi trả #1 (hoàn tiền), #2 (đổi hàng, 1 chai hỏng). Sản phẩm thử lát 7 (cả biến thể) được
  bật bán tạm rồi ẩn lại; tồn của nó giảm 3 chai (bán 2, nhận lại 1 nguyên vẹn + 1 hỏng, giao đổi 1).
- (Lát 9, người dùng chốt) **Chỉ đơn CHO_XAC_NHAN mới hủy theo ý khách** (khách tự hủy trên web). Nhân viên đã xác nhận thì coi như đơn chốt:
  khách muốn đổi / không lấy nữa thì nhận hàng rồi đi **luồng đổi trả**. Nhân viên vẫn hủy được DA_XAC_NHAN / DANG_DONG_GOI nhưng chỉ vì lý do
  phía cửa hàng (hết hàng, chai hỏng, không liên lạc được, đơn trùng / ảo) – gợi ý "Khách yêu cầu hủy" đã bỏ khỏi form hủy của nhân viên.
- (Lát 9) **Có 2 phiên Claude cùng làm lát 9 lúc 11:35–11:43 và ghi đè file của nhau**; phiên được giữ đã đọc lại, biên dịch và thử API toàn bộ.
  `XuLyDonService.hoanTienDonHuy` là bản của phiên kia (khớp thiết kế, giữ nguyên).
- (Lát 9 nâng cấp 2026-11-20, người dùng chốt) **Tài khoản nhận tiền hoàn** lưu trên `YeuCauDoiTra` (`nganHangNhan`, `soTaiKhoanNhan`,
  `chuTaiKhoanNhan`, `anhQrNhan` – cột mới, tự thêm nhờ `ddl-auto=update`; đã sửa sơ đồ lớp, S10, S18). Bắt buộc khi `hinhThuc = HOAN_TIEN`
  (`DieuKienDoiTraResponse.canTaiKhoanHoan`, từ 2026-12-02 luôn true – đơn VNPay cũng hoàn tay); đổi hàng không hỏi
  (gửi kèm cũng bỏ qua). Hợp lệ = đủ 3 ô (ngân hàng gõ tự do có gợi ý, số TK 6–20 ký tự chữ / số – bỏ khoảng trắng, dấu chấm, gạch; chủ TK
  in hoa) **hoặc** ảnh QR (multipart ô `qr`, lưu `/uploads/doi-tra/`), hoặc cả hai. Thiếu → 400 ô `taiKhoanNhan`; điền dở → 400 từng ô
  `nganHang` / `soTaiKhoan` / `chuTaiKhoan`. Khách **không sửa** được sau khi gửi (sai thì nhân viên liên hệ). Yêu cầu gửi trước nâng cấp không có
  tài khoản: form hoàn tiền nhắc nhân viên liên hệ khách. Khách và nhân viên đều thấy đủ số TK; email hoàn tiền chỉ hiện 4 số cuối.
- (Lát 9 nâng cấp 2026-11-20, người dùng chốt) **Email luồng đổi trả chỉ 2 thư**: `doiTraDuocDuyet` (hướng dẫn đóng gói 4 bước chung + lời nhắn
  nhân viên – ô duyệt mặc định chỉ còn câu phí gửi hàng) và `doiTraDaHoanTien` (chỉ hình thức HOAN_TIEN). Đã bỏ `doiTraDaNhan`, `doiTraBiTuChoi`,
  email đổi hàng hoàn tất: khách xem kết quả / lý do từ chối / mã đơn đổi trên trang `ChiTietDoiTra`. Email hoàn tiền đơn bị hủy
  (`daHoanTienDonHuy`) là luồng khác, giữ nguyên.
- (Lát 9 nâng cấp 2026-11-24, người dùng yêu cầu) Thêm lý do gợi ý **"Không còn nhu cầu"** vào `LY_DO_DOI_TRA` (form `GuiDoiTra`).
  Chỉ là lựa chọn có sẵn ở frontend; backend nhận lý do dạng chữ nên không đổi. Vẫn qua bước duyệt như mọi lý do khác.
- (Lát 9 nâng cấp 2026-11-24, người dùng yêu cầu) **Sửa kết quả kiểm tra** (`DoiTraService.suaKiemTra`, thao tác `SUA_KIEM_TRA`, quyền NV_KHO):
  được sửa khi đã kiểm tra và yêu cầu chưa bị từ chối – lúc chờ hoàn tất **và cả sau khi hoàn tất** (sai sót kho phát hiện muộn). Không có trạng thái
  mới, không đổi sơ đồ trạng thái. Chỉ ghi phần chênh lệch vào kho: bớt chai hỏng → `nhapTra` (NHAP_TRA, ghi chú "báo hỏng nhầm, nhập lại bán");
  thêm chai hỏng → `KhoService.ghiHongHangTra` (HONG, kèm ảnh khách gửi), chỉ trừ được chai chưa bán / chưa giữ cho đơn khác, vượt thì báo dùng
  phiếu kiểm kê / hàng hỏng ở trang Tồn kho. Tính lại `ketQuaKiemTra`; lần sửa ghi nối vào `ghiChuKiemTra` ("Sửa giờ ngày – người: tên sp hỏng a → b.
  Lý do: …", giữ 500 ký tự mới nhất; không thêm cột mới). **Không đổi tiền**: số đã hoàn / đơn đổi giữ nguyên (giá trị hàng trả không phụ thuộc số
  chai hỏng); muốn hoàn thêm / bớt thì xử lý ngoài. Không gửi email cho khách; khách thấy số chai hỏng mới ở `ChiTietDoiTra`.
- (Lát 9 nâng cấp 2026-11-26, người dùng yêu cầu) **Phí ship hoàn về** `YeuCauDoiTra.phiShipHoanVe` (Long, ₫): số cửa hàng thực trả cho kiện hàng về
  (khách gửi "người nhận trả cước"), NV kho nhập lúc kiểm tra – **bắt buộc**, 0 … 10.000.000, 0 = không mất phí (khách tự trả / mang tới quầy).
  Sửa được ở "Sửa kết quả kiểm tra" (trống = giữ số cũ; chỉ đổi phí cũng là một lần sửa, ghi "phí ship hoàn về a → b" vào `ghiChuKiemTra`).
  Là **chi phí nội bộ**: chỉ nhân viên thấy (khách nhận `null`), **không** trừ vào tiền hoàn / giá trị đổi hàng. Yêu cầu đã kiểm tra trước nâng cấp:
  `null` = "chưa nhập", kho bổ sung bằng "Sửa kết quả kiểm tra". Thống kê chi phí hao hụt đổi trả (phí ship hoàn về + giá trị chai hỏng): đã làm
  ở Báo cáo (lát 11 nâng cấp 2026-11-26).
- (Lát 9 nâng cấp 2026-11-20, người dùng chốt) **Hàng trả: khách tự gửi qua đơn vị bất kỳ, chọn "người nhận trả cước", cửa hàng chịu phí**
  và trả khi nhận kiện – phí này là chi phí ngoài, ~~**không đưa vào hệ thống**~~ → **từ 2026-11-26 có ghi lại** `phiShipHoanVe` để thống kê
  (vẫn không trừ / cộng vào tiền hoàn, không có bước hoàn phí ship cho khách).
  Nơi nhận: `service.NoiNhanHangTra` đọc `app.doi-tra.nhan-hang.nguoi-nhan`, `.so-dien-thoai`, `.dia-chi` (tên, SĐT là thông tin cá nhân nên chỉ để
  ở `application-local.properties`, file `.example` để trống; chữ có dấu ghi `\uXXXX`). Thiếu một trong ba → `daCauHinh = false`, email và trang
  khách báo "liên hệ cửa hàng để nhận địa chỉ". Ô "lời nhắn thêm" lúc duyệt giờ để trống mặc định (hướng dẫn, địa chỉ, cước đã có sẵn trong thư).

- (Lát 10) **Đánh giá**: mỗi khách 1 đánh giá / sản phẩm (khóa ghép duy nhất), gửi lại = sửa. Được viết khi có đơn của mình chứa biến thể của
  sản phẩm ở DA_GIAO / HOAN_TAT (đơn tại quầy gắn tài khoản cũng tính; đơn đã đổi trả hoàn tiền vẫn tính). Chưa mua → 403 (đúng S11).
  ~~Duyệt trước (chờ duyệt / đang hiện / đã ẩn)~~ → thay bằng kiểm duyệt sau từ 2026-11-20 (xem mục ngay dưới).
  Khách xóa được đánh giá của mình. Công khai chỉ hiện họ tên (không email) + nhãn "Đã mua hàng"; sản phẩm ẩn thì đánh giá ẩn theo (trang 404).
  Chưa làm: ảnh trong đánh giá, email báo khách khi đánh giá bị ẩn / được trả lời.
- (2026-11-20, người dùng chốt) **Đánh giá: kiểm duyệt sau thay cho duyệt trước** – để cửa hàng không thể lọc bỏ đánh giá chê (mất uy tín):
  - Khách đã mua gửi là **hiện ngay** và tính điểm. Không còn trạng thái chờ duyệt: `DanhGia.TinhTrang` = `DANG_HIEN` / `DA_AN`.
    Java đổi `daDuyet` → `dangHien` nhưng **vẫn dùng cột `da_duyet`** (không tạo cột mới).
  - **Ẩn bắt buộc lý do** (`LyDoAnDanhGia`: xúc phạm, lộ thông tin cá nhân, quảng cáo / spam, không liên quan sản phẩm; cố ý không có "đánh giá xấu").
    Khách thấy lý do ở đánh giá của mình; sửa lại nội dung thì **hiện lại ngay** (cửa hàng ẩn tiếp được). Có nút "Hiện lại" khi ẩn nhầm.
    Dòng bị ẩn từ trước khi có lý do: `lyDoAn = null`, hiện là "Ẩn trước khi có quy định lý do".
  - **Cửa hàng trả lời công khai** (`traLoi`, `ngayTraLoi`; `nguoiTraLoi` chỉ ở trang quản trị) – khách thấy "Phản hồi từ HALU Perfume". Sửa / xóa được.
    Trả lời không ảnh hưởng điểm.
  - Trang sản phẩm ghi "N đánh giá đã bị ẩn do vi phạm quy định nội dung…" (`soDaAn`, chỉ đếm tài khoản còn hoạt động).
  - Quản trị: thẻ **Cần trả lời** (đang hiện, ≤ 3 sao, chưa trả lời – `DanhGiaRepository.SAO_CAN_TRA_LOI`) thay cho "Chờ duyệt", cả ở Tổng quan
    và số trên menu. Thẻ lọc trên URL `?loc=CAN_TRA_LOI|DANG_HIEN|DA_AN`.
  - Đánh giá "chờ duyệt" còn sót (da_duyet = 0, ngay_xu_ly null) được **tự hiện + cộng điểm lúc khởi động** (`config.ChuyenDoiDanhGiaCu` →
    `DanhGiaService.hienDanhGiaChoDuyetCu`, chạy lại vô hại). CSDL thật lúc đổi chỉ có 1 đánh giá (đang hiện) nên không đổi gì.
  - **Phân quyền giữ nguyên**: trả lời, ẩn, hiện lại đều chỉ `CHU_CUA_HANG` (người dùng chốt không mở cho NV bán hàng).
  - Đã thử API trên backend thử 8081 / `halu_test` (26 kiểm tra + thử chuyển đổi dòng cũ), xóa `halu_test` sau đó; `npm run build` đạt.
    **Chưa bấm thử giao diện trên trình duyệt.**
- (Lát 10) Quản lý đánh giá, banner, bài viết: chỉ `CHU_CUA_HANG` (UC15). Điểm trung bình làm tròn 1 chữ số.
- (Lát 10) **Banner**: ảnh bắt buộc (`/uploads/banner/`), tối đa 10; liên kết chỉ nhận `/…` (trong web) hoặc `http(s)://…` (mở tab mới) để chặn
  `javascript:`. Trang chủ: có banner đang hiện thì chạy vòng 5 giây, không có thì giữ khung giới thiệu cũ (UI-1 đổi: xem mục 10).
- (Lát 10) **Bài viết**: nội dung là chữ thường (không HTML, không cần lọc mã độc): dòng trống tách đoạn, `## ` tiêu đề mục, `- ` gạch đầu dòng;
  xuống dòng kiểu Windows được thống nhất về `\n`. Thêm `BaiViet.ngayCapNhat` (đã sửa sơ đồ lớp). `ngayDang` = lần đầu được hiện (bản nháp chưa có).
  Slug tự tạo từ tiêu đề (trùng thêm -2); các slug `hoi-dap`, `lien-ket`, `moi`, `tin-tuc` dành riêng. FAQ: mỗi bài một câu hỏi, gom ở `/hoi-dap`;
  CHINH_SACH + GIOI_THIEU tự hiện ở chân trang; TIN_TUC ở `/tin-tuc`. Ảnh bìa bài viết: thêm ở UI-4 (mục 10).
- (Lát 10) **Gợi ý mùi hương (S4)** ở `GoiYService`: câu trả lời → bộ lọc rồi **chấm điểm, không lọc cứng theo mùi** (luôn có kết quả, báo
  `khopDayDu = false` khi không chai nào hợp mùi đã chọn). Lọc cứng: đang bán, giới tính (NAM / NU gồm cả UNISEX), giá thấp nhất ≤ ngân sách.
  Điểm: nhóm hương khớp mùi thích +3 (từ khóa không dấu, nguyên từ, ví dụ "Gỗ" → `go`), mô tả có nốt hương +1, nồng độ hợp dịp +2 (phụ +1),
  nhóm hương hợp không khí dịp +1, đúng giới tính +1, còn hàng +1, điểm đánh giá ≥ 4 +1. Dịp → nồng độ: hằng ngày EDT (EDC, EDP),
  hẹn hò EDP (Parfum, EDT), tiệc tối Parfum / EDP, ngày nóng EDC / EDT. Trả ≤ 12 sản phẩm kèm lý do. Từ khóa nằm trong enum `MuiHuong` –
  nhóm hương nhập mới lạ (không có trong từ khóa) thì thêm vào enum. Câu trả lời nằm trên URL `/goi-y?…&xong=1` để gửi lại được.
- (Lát 10) Dữ liệu thử để lại: khách `khach.thu.lat10.a*@example.com`, `khach.thu.lat10.b*@example.com`, 2 đơn tại quầy đã giao (mỗi đơn 1 chai
  sản phẩm thử lát 7, tồn giảm 2). Đánh giá, banner, bài viết thử đã xóa; sản phẩm thử lát 7 được bật bán tạm rồi ẩn lại (nhóm hương, mô tả trả như cũ).

- (Lát 11) **Người dùng (UC14, S13)**: chỉ `CHU_CUA_HANG`. Tạo được tài khoản NV bán hàng / NV kho / chủ cửa hàng; tài khoản khách chỉ do khách tự
  đăng ký (khách muốn làm nhân viên → đổi vai trò tài khoản đó, email trùng báo hướng dẫn này). Chủ cửa hàng **nhập mật khẩu ban đầu**, đưa trực tiếp;
  email S13 chỉ báo email đăng nhập + vai trò + link đăng nhập (không gửi mật khẩu qua thư). Đổi vai trò được giữa mọi vai trò (kể cả thêm / bớt chủ
  cửa hàng khác), gửi email báo nếu tài khoản đang hoạt động. **Không tự khóa / tự đổi vai trò** (403) nên luôn còn ít nhất 1 chủ cửa hàng hoạt động.
  Khóa: gọi `DanhGiaService.truocKhiDoiTrangThaiTaiKhoan` trước (R18), token bị chặn ngay; **không hủy đơn đang xử lý** (chỉ lưu ý), đơn / lịch sử giữ (R10).
  Chưa làm: chủ cửa hàng sửa họ tên / SĐT hộ, đặt lại mật khẩu hộ (nhân viên dùng Quên mật khẩu), ghi lý do khóa, email báo bị khóa, nhật ký thao tác (chỉ log backend).
- (Lát 11) **Báo cáo (UC16, S15)**: chỉ `CHU_CUA_HANG`. **Doanh thu thực = tiền đã về − tiền đã hoàn**: tiền về = ThanhToan DA_THANH_TOAN / DA_DOI_SOAT
  / HOAN_TIEN (đã nhận rồi mới hoàn), bỏ đơn 0 ₫, ghi vào **ngày nhận tiền của khách** `thoiGianTT` (chuyển khoản: lúc NV xác nhận; COD: lúc giao xong /
  thu tại quầy – nhưng chỉ tính khi đã đối soát); tiền hoàn trừ vào **đúng ngày hoàn từng lần**: đổi trả lấy từng YeuCauDoiTra HOAN_TAT (`soTienHoan`, `ngayHoanTat`)
  – một đơn trả nhiều lần thì mỗi lần một ngày; phần còn lại của `ThanhToan.soTienHoan` (đơn hủy đã trả tiền, chỉ hoàn 1 lần) lấy theo `thoiGianHoan`. COD đã thu chưa đối soát báo riêng (`choThuHo`), không tính. Kỳ so sánh = kỳ dài
  bằng ngay trước đó. Đơn hàng, sản phẩm bán chạy tính theo **ngày đặt** trong kỳ; bán chạy = chai của đơn DA_GIAO / HOAN_TAT trừ chai trả lại
  (yêu cầu đổi trả HOAN_TAT), hai doanh số, đều đã trừ chai trả: **niêm yết** = chai × `donGia` lúc đặt; **thực tế** = sau khi chia tiền mã giảm giá của
  đơn cho từng dòng theo tỉ lệ giá trị (floor(tiền dòng × (tạm tính − giảm) / tạm tính), cùng cách `giaTriHangTra` tính tiền hoàn), chưa tính phí giao;
  chỉ trừ khi đơn có mã (đơn đổi hàng ghi `giamGia` = giá trị hàng trả được khấu trừ, không phải khuyến mãi, nên tính đủ giá); xếp hạng theo chai giữ lại
  rồi doanh số thực tế. Khách mua = tài khoản
  khác nhau có đơn chưa hủy (khách lẻ tại quầy không tính). Tồn kho, giá trị tồn (tồn thực × giá niêm yết, chưa có giá vốn) là số hiện tại.
  Cộng số trong Java (dữ liệu nhỏ, chạy trên máy cá nhân). Tải CSV làm ở trình duyệt (có BOM để Excel đọc tiếng Việt). Chưa có: lợi nhuận / giá vốn,
  báo cáo theo nhân viên, xuất Excel / PDF.
- (Lát 11 nâng cấp 2026-11-26, người dùng yêu cầu) **Chi phí cửa hàng tự chịu** `BaoCaoResponse.chiPhi` – khoản chủ cửa hàng trả trực tiếp,
  **báo riêng, không trừ vào doanh thu thực / tiền hoàn** (không đổi `tien`, `bieuDo`, `kyTruoc`); không so với kỳ trước. Ba khoản:
  1. **Chai hỏng do khách trả** = Σ `MucDoiTra.soHong` × `MucDonHang.donGia` (giá bán trên đơn, chưa trừ mã – chưa có giá vốn), theo
     `YeuCauDoiTra.ngayKiemTra` trong kỳ, bỏ yêu cầu TU_CHOI; số chai hỏng sửa sau ("Sửa kết quả kiểm tra") lấy số hiện tại.
  2. **Phí ship hàng trả về** = Σ `YeuCauDoiTra.phiShipHoanVe` theo `ngayKiemTra` (kể cả yêu cầu bị từ chối sau kiểm tra – cước đã trả);
     `soKien` = số yêu cầu phí > 0, `soChuaNhap` = đã kiểm tra mà phí `null` (trước nâng cấp lát 9 ngày 2026-11-26) – không cộng tiền, thẻ hiện cam nhắc kho bổ sung.
  3. **Phí ship đơn miễn phí giao** = Σ `VanDon.phiShip` (phí thật trả đơn vị vận chuyển) của vận đơn tạo trong kỳ (`VanDon.ngayTao`) mà
     `DonHang.phiShip = 0` (đơn từ `app.order.mien-phi-ship-tu` hoặc NV nhập 0 ở đơn tại quầy giao tận nơi), bỏ đơn đổi hàng (`YeuCauDoiTra.donDoi`, không
     phải chính sách miễn phí ship); tính cả đơn sau đó hoàn về / hủy (cước vẫn trả). Đơn khách tự trả ship không tính (kể cả khi phí thật cao hơn).
  Chưa tính: phí ship đơn đổi hàng, cước chiều về của đơn giao thất bại (hệ thống không ghi), hàng hỏng trong kho không do khách trả.
  `chiPhi {tong, hangHong {soChai, tien}, shipHoanVe {soKien, tien, soChuaNhap}, shipMienPhi {soDon, tien}}`.
- (Lát 11) Dữ liệu thử để lại: `nv.thu.lat11.*@example.com` (2), `nvkho.thu.lat11.*@example.com` (tất cả đã khóa), khách `khach.thu.lat11.134601@example.com`
  với đơn tại quầy HL2611084BU2 (đã giao, 1 chai sản phẩm thử lát 7) và HL261109U95Y (3 chai, mã `THU11HOAN*` giảm 10 %, đã đối soát, 2 yêu cầu
  trả 1 chai đã hoàn 450.000 ₫ mỗi lần; 2 chai đã nhập lại kho). Đánh giá thử đã xóa; sản phẩm thử lát 7 (cả biến thể) bật bán tạm rồi trả như cũ.
- (Lát 12) **Hạn thanh toán VNPay = `app.order.hold-minutes` (30 phút)** như chuyển khoản: link VNPay có `vnp_ExpireDate`
  cùng hạn; quá hạn thì tự hủy, nhả hàng (bỏ bước hỏi cổng lần cuối 2026-12-02).
  Thanh toán thất bại / bỏ dở: khách bấm "Thanh toán lại" (mã tham chiếu mới; link cũ nếu khách vẫn trả thì vẫn được ghi nhận).
- (Lát 12) Return URL `app.vnpay.return-url`
  = `http://localhost:3000/thanh-toan/ket-qua` (trình duyệt của khách mở nên để localhost được); chỉ IPN cần ngrok. VNPay: khai báo IPN URL
  `https://<tên miền ngrok>/api/thanh-toan/vnpay/ipn` một lần ở trang quản lý merchant sandbox (không bật ngrok thì IPN không tới, đơn không tự cập nhật).
- (Lát 12) Đơn VNPay **trả thành công thì tự xác nhận** (như chuyển khoản đã đối soát), lịch sử ghi "Hệ thống"; không đối soát tay
  (trang Đối soát đã loại). **Tiền về sau khi đơn đã hủy** (quá hạn / khách hủy): ThanhToan vẫn DA_THANH_TOAN, đơn giữ DA_HUY, email "cửa hàng sẽ
  hoàn tiền", trang quản trị hiện nút Hoàn tiền (nhân viên liên hệ khách lấy số tài khoản, chuyển khoản trả rồi ghi nhận). Khách trả hai lần cho cùng đơn (hai link) – lần sau chỉ ghi log, chưa tự hoàn.
- (Lát 12, **bỏ 2026-12-02**) Hoàn tiền qua API VNPay (refund 02 / 03) và tra cứu (querydr) – **lỗi do môi trường sandbox của VNPay**: API `merchant_webapi` (querydr / refund) luôn lỗi – tra cứu trả 99 "Unexpected error" với mọi yêu cầu, hoàn tiền trả HTTP 500.
  Đơn VNPay giờ hoàn tay như chuyển khoản: form hoàn tiền giống COD / chuyển khoản, khách đổi trả phải nhập tài khoản nhận tiền.
  Bỏ luôn API `POST /api/don-hang/{maDon}/kiem-tra-thanh-toan` (trang kết quả / nút "kiểm tra lại" chỉ đọc lại đơn) và cấu hình `app.vnpay.api-url`.
- (Lát 12) Khóa thật đặt trong `application-local.properties` (`app.vnpay.tmn-code`, `hash-secret`). Thiếu khóa thì VNPay bị khóa ở trang đặt hàng.
- (Lát 12) Dữ liệu thử nằm ở CSDL riêng **`halu_test`** (không đụng `halu_perfume`), xóa được bằng `DROP DATABASE halu_test`.
- (Lát 12, **2026-12-01**) **Bỏ MoMo, chỉ giữ VNPay** (người dùng chốt, để đơn giản: một cổng, một chỗ khai IPN). Đã gỡ `MoMoClient`,
  `PhuongThuc.MOMO`, IPN `/api/thanh-toan/momo/ipn`, cấu hình `app.momo.*` và `app.public-base-url` (chỉ MoMo dùng); trang đặt hàng còn COD,
  chuyển khoản QR, VNPay. Trước khi gỡ đã kiểm CSDL `halu_perfume`: không có đơn MoMo nào. Cột `thanh_toan.phuong_thuc` có thể còn giá trị
  `MOMO` trong `enum(...)` (Hibernate không tự bỏ), vô hại. "MoMo (ví)" trong danh sách nơi khách **nhận tiền hoàn** (đổi trả) vẫn giữ – đó là
  tài khoản của khách, không phải cổng thanh toán.

- (Lát 13) **Không cần `ALTER TABLE` tay**: Hibernate 7 (`ddl-auto=update`) tự thêm `XUAT_CHIET`, `NHAP_CHIET` vào cột `enum(...)` `bien_dong_kho.loai`
  (đã kiểm trên `halu_perfume` sau khi backend tự khởi động lại). Quyết định lát 3 "phải ALTER tay" không còn đúng với bản Hibernate hiện tại;
  nếu một lúc nào đó thiếu giá trị thì chạy: `ALTER TABLE bien_dong_kho MODIFY loai enum('BAN','DIEU_CHINH','GIU_HANG','HONG','NHAP','NHAP_CHIET','NHAP_TRA','NHA_GIU','XUAT_CHIET') NOT NULL;`
- (Lát 13) `DanhMuc.choPhepDoiTra`, `MucDonHang.doiTraDuoc` là `boolean NOT NULL` có `@ColumnDefault("1")` (khác ý "để trống coi là true" ở kế hoạch):
  danh mục và dòng đơn có trước lát 13 tự nhận 1 = được đổi trả. Cờ chép trong hàm khởi tạo `MucDonHang` nên đơn web, tại quầy, đơn đổi hàng đều có.
- (Lát 13) **Mã phiếu chiết** `CH` + `yyMMdd` + 4 ký tự ngẫu nhiên (bỏ O/0/I/1) như mã đơn, vd. `CH261117K7QD` (kế hoạch ghi số thứ tự `0001`;
  dùng ngẫu nhiên để hai phiếu cùng lúc không trùng). Ghi chú mỗi dòng lịch sử: "Phiếu chiết CH…: −1 × 100 ml A13-100 → +9 × 10 ml · Ghi chú: …";
  lịch sử kho bấm vào mã phiếu để lọc `?maPhieu=`.
- (Lát 13) Thêm `GET /api/quan-tri/kho/chai-nguon` (không có trong kế hoạch) để ô chọn chai nguồn của phiếu chiết chỉ hiện chai đã có cỡ chiết.
  Phiếu chiết mở bằng nút "Lập phiếu chiết" ở đầu trang Tồn kho, hoặc nút loại phiếu "Chiết hàng" khi đang mở phiếu của một dòng (dòng là chai nguồn
  hoặc hàng chiết thì chọn sẵn chai nguồn). Số ống gợi ý = max(1, ml nguồn ÷ ml chiết − 1) × số chai, chỉ điền sẵn khi có đúng 1 cỡ chiết.
- (Lát 13) Ràng buộc ô "Chiết từ" (lỗi ở ô `bienThe[i].bienTheNguonId`): nguồn tồn tại, không phải chính nó, không phải hàng chiết, dung tích lớn hơn;
  biến thể đang là nguồn của cỡ chiết khác thì không được gắn nguồn (chỉ 1 tầng). Chai nguồn cùng sản phẩm thì xét theo form đang lưu.
  Xóa biến thể / sản phẩm đang là chai nguồn → các cỡ chiết tự bỏ liên kết. Cột "Chiết từ" ở form sản phẩm chỉ hiện khi danh mục đang chọn
  không cho đổi trả hoặc đã có biến thể gắn nguồn; tìm chai theo tên / SKU qua `GET /api/quan-tri/kho?tuKhoa`.
- (Lát 13) Báo cáo không phải sửa: doanh số / bán chạy tính từ đơn hàng, không đọc `BienDongKho`, nên `XUAT_CHIET` vốn không tính là bán hay hỏng.
- (Lát 13) Đổi trả: lý do "Hàng chiết không áp dụng đổi trả" được xét **trước** các lý do khác (chưa giao, hết hạn…) vì đó là điều kiện cố định của đơn.
  Danh mục "Nước hoa chiết" (id 5) trong `halu_perfume` đã đặt `cho_phep_doi_tra = 0` (2026-11-17, theo yêu cầu người dùng).
- (Lát 13) Đã thử API trên CSDL riêng `halu_test` (backend thứ hai ở cổng 8081, tắt email; 33 kiểm tra đạt, xóa CSDL sau khi thử): ràng buộc ô "Chiết từ",
  gợi ý 100 ml → 9 ống 10 ml / 4 ống 20 ml, phiếu chiết 1 chai → 9 ống (tồn, lịch sử, mã phiếu), chặn vượt dung tích / vượt số chai / sai cỡ / 0 ống /
  nguồn là hàng chiết, khách hủy đơn chiết khi CHO_XAC_NHAN, đơn chai + chiết đã giao chỉ đổi trả được phần chai, đơn toàn chiết không đổi trả,
  xóa chai nguồn bỏ liên kết. Chụp màn hình trang Tồn kho (phiếu chiết, 1280 / 390 px), Lịch sử kho, form sản phẩm, chi tiết sản phẩm (390 px) – không tràn ngang.
- (Lát 3 bổ sung, 2026-11-17) **Phiếu nhập kho theo chứng từ NCC** – người dùng chốt: làm luôn trong lát kho (không mở lát mới), vừa sức đồ án,
  **chỉ quản lý số lượng**; gộp "phiếu nhập kho nội bộ" và "đối chiếu theo hóa đơn / chứng từ NCC" thành một phiếu dáng mẫu 01-VT bỏ cột tiền.
  - **Mã phiếu** `PN` + `yyMMdd` + 4 ký tự ngẫu nhiên (bỏ O/0/I/1), cùng cách sinh với mã phiếu chiết (`taoMaPhieu(tienTo, …)` dùng chung).
    Hiển thị kèm chứng từ: `PN261117K7QD · theo chứng từ 0001234 ngày 15/11/2026 – Công ty ABC`; mã phiếu và số chứng từ là **hai cột riêng**.
  - **Không ảnh chứng từ** (người dùng bỏ), không danh mục NCC (gõ tên, gợi ý từ tên đã dùng), không giá nhập / giá vốn / thuế / công nợ,
    không số lô / hạn dùng, không nháp / duyệt / sửa / hủy phiếu. Nhập sai thì sửa bằng phiếu **Kiểm kê** ghi lý do "sửa phiếu PN…".
  - **Một phiếu nhiều sản phẩm, nhiều dung tích:** trang lập phiếu tìm sản phẩm (dùng lại `GET /api/quan-tri/kho?tuKhoa`), kết quả gom theo
    sản phẩm, thêm từng dung tích hoặc "Thêm cả N dung tích"; dòng cùng sản phẩm xếp liền nhau; dòng để trống số lượng thì frontend bỏ qua khi gửi.
    Phải tick "Đã đếm và kiểm hàng so với chứng từ" mới lưu (chỉ ở giao diện).
  - **Chống nhập trùng:** cùng NCC + cùng số chứng từ → 400; so sánh sau khi bỏ khoảng trắng thừa, không phân biệt hoa thường (collation MySQL);
    CSDL có thêm ràng buộc duy nhất `uk_phieu_nhap_chung_tu (nhaCungCap, soChungTu)` (NULL không tính trùng) chặn khi hai người lưu cùng lúc (409).
  - Không có số chứng từ thì **ghi chú bắt buộc** (nguồn hàng); có ngày chứng từ thì phải có số. **Hàng chiết không nhập kho được** (cửa hàng tự chiết,
    dùng phiếu chiết) – nút "Nhập" ở dòng hàng chiết bị khóa.
  - Mỗi dòng ghi 1 `BienDongKho` loại `NHAP` có `phieuNhap` (R27) + `maPhieu`; ghi chú dòng "Phiếu nhập PN… – NCC, chứng từ … ngày …".
    `PhieuNhap.soDong`, `tongSoLuong` tính sẵn khi lập (phiếu không sửa) để danh sách khỏi đếm lại. Cả phiếu một giao dịch, khóa biến thể theo id tăng dần.
  - Phiếu 1 biến thể (`/api/quan-tri/kho/phieu`) chỉ còn HANG_HONG, KIEM_KE; nút "Nhập" ở trang Tồn kho / nút loại "Nhập kho" trong form phiếu
    chuyển sang trang lập phiếu nhập (chọn sẵn biến thể). Dòng NHAP cũ (trước bổ sung) không có phiếu, vẫn hiện bình thường ở lịch sử kho.
  - Lịch sử kho: mã `PN…` bấm sang trang chi tiết phiếu, `CH…` vẫn lọc lịch sử. Menu quản trị thêm "Phiếu nhập" (CHU_CUA_HANG, NV_KHO);
    mục "Tồn kho" chỉ sáng ở đúng `/quan-tri/kho` (`end`) để không sáng cùng lúc với "Phiếu nhập".
  - In phiếu: in trình duyệt (`.phieu-in` như phiếu đóng gói lát 6): tiêu đề "PHIẾU NHẬP KHO", ngày, số, NCC, "Theo chứng từ số … ngày …",
    bảng STT / tên hàng / SKU / dung tích / đơn vị / số lượng thực nhập, dòng Cộng, ô ký Người lập phiếu · Người giao hàng · Thủ kho.
  - Bảng `phieu_nhap` và cột `bien_dong_kho.phieu_nhap_id` tự thêm nhờ `ddl-auto=update`, **đã vào CSDL thật** khi backend 8080 của người dùng
    tự khởi động lại sau lần biên dịch.
  - Đã thử API trên CSDL riêng `halu_test` (cổng 8081, tắt email; 32 kiểm tra đạt, xóa CSDL sau khi thử): phiếu 2 sản phẩm / 4 dung tích (tồn, tonSau,
    lịch sử cùng mã), trùng chứng từ khác hoa thường / khoảng trắng bị chặn, cùng số khác NCC được, không chứng từ cần ghi chú, ngày tương lai,
    dòng lỗi (không có / trùng / SL 0 / hàng chiết) không lưu gì, danh sách / tìm / chi tiết / 404 / gợi ý NCC, loại NHAP_KHO cũ bị từ chối,
    kiểm kê và hàng hỏng vẫn chạy. **Chưa bấm thử giao diện trên trình duyệt** (chỉ `npm run build`).

- (2026-11-19) **Gỡ toàn bộ lát 12b (GHN)** theo yêu cầu người dùng – lý do ở "Lát 12b – GHN: đã bỏ" cuối mục 6. Đã xóa: `GhnClient`,
  `DiaGioiService` / `DiaGioiController` (`/api/dia-gioi`), `VanChuyenService`, `KhoiLuongMacDinh` (`/api/quan-tri/san-pham/khoi-luong-mac-dinh`),
  4 API vận đơn GHN, các trường GHN trong DTO; frontend `ChonKhuVuc`, `utils/diaGioi.js`, cột cân nặng ở form sản phẩm, nút GHN ở chi tiết đơn,
  chọn khu vực ở tạo đơn tại quầy / hoàn tất đổi hàng, nhãn "Cần cập nhật khu vực". Cấu hình `app.ghn.*`, `app.van-chuyen.*` đã bỏ khỏi
  `application*.properties`.
  - CSDL thật `halu_perfume`: trước khi bỏ cột, gộp `dia_chi.quan_huyen` vào `phuong_xa` ("Xã Nga Bạch, Huyện Nga Sơn") để địa chỉ không
    mất phần huyện; rồi `DROP COLUMN` `dia_chi.quan_huyen / ma_tinh_ghn / ma_quan_ghn / ma_phuong_ghn`, `don_hang.ma_tinh_ghn / ma_quan_ghn /
    ma_phuong_ghn`, `bien_the.khoi_luong_gram`, `van_don.qua_ghn / trang_thai_ghn / ngay_tra_ghn`. Bản dump 4 bảng trước khi xóa ở thư mục sao lưu.
  - Đơn HL261119WEPW (Thanh Hóa) đang đóng gói: kho nhập vận đơn tay như mọi đơn.
  - Đã thử lại luồng cơ bản trên `halu_test` (cổng 8081, xóa CSDL sau khi thử): 15 kiểm tra đạt (sản phẩm không còn cân nặng, địa chỉ gõ tay
    + lỗi từng ô, phí 30.000 / miễn phí từ 1 triệu, đặt COD, nhập vận đơn tay → bàn giao → Đã giao, đơn Zalo gõ địa chỉ, đổi hàng tới địa chỉ
    gõ tay); `npm run build` đạt. **Chưa bấm thử giao diện trên trình duyệt.**

- (2026-11-20, bổ sung lát 7) **Khách bấm "Đã nhận được hàng"** (người dùng yêu cầu): đơn DANG_GIAO và vận đơn DANG_GIAO (chưa ghi hoàn về)
  → nút ở trang chi tiết đơn và ở thẻ đơn "Đơn hàng của tôi"; bấm là hiện hộp hỏi lại rồi ghi nhận ngay tại chỗ (thẻ đơn không chuyển trang,
  tải lại danh sách). Thanh tiến trình 5 bước: bước đã tới (kể cả bước hiện tại) đều có dấu tích, bước 5 "Đã nhận hàng" tích khi đơn DA_GIAO. Kết quả giống NV kho chọn "Đã giao" (`DonHangService.ghiDaGiao`,
  dùng chung): vận đơn + đơn DA_GIAO, COD chưa trả → CHO_THU_HO (chờ đối soát), bắt đầu tính 7 ngày đổi trả; lịch sử ghi "Khách xác nhận đã nhận
  hàng trên website" với tên khách. Không gửi email (khách vừa tự bấm). Trang quản trị: hết nút "Đã giao thành công" / "Hoàn về", hiện dòng
  "Khách đã tự xác nhận nhận hàng trên website lúc …". Ban đầu giữ nút "Đã giao thành công" của NV kho, **sau đó bỏ** (mục dưới).
  - Đã thử API trên `halu_test` (cổng 8081, tắt email, xóa CSDL sau khi thử): 26 kiểm tra đạt (chưa giao / hoàn về / đã giao → 409, khách khác
    404, chưa đăng nhập bị chặn, COD chờ đối soát rồi đối soát được, đổi trả mở được, kho vẫn tự ghi giao như cũ). `npm run build` đạt.
    **Chưa bấm thử giao diện trên trình duyệt.**
- (2026-11-20) **Bỏ nút "Đã giao thành công" của NV kho** (người dùng yêu cầu: xác nhận nhận hàng là việc của khách). Đơn sang DA_GIAO chỉ khi:
  khách bấm "Đã nhận được hàng", hoặc **hệ thống tự xác nhận** khi đã bàn giao shipper quá `app.order.tu-xac-nhan-nhan-ngay` (5) ngày mà khách
  chưa bấm (kiểu Shopee; cần cho khách quên bấm và đơn Zalo / Facebook khách lẻ không có tài khoản, nếu không đơn kẹt ở Đang giao và COD không
  đối soát được). Tác vụ `TuXacNhanNhanScheduler` quét mỗi `app.order.quet-da-nhan-ms` (1 giờ), mỗi đơn một giao dịch, bỏ qua vận đơn đã ghi
  hoàn về; lịch sử ghi "Hệ thống tự xác nhận đã nhận hàng (…)" người = "Hệ thống", email khách. NV kho chỉ còn "Giao thất bại / hoàn về"
  (shipper báo thì phải bấm trước khi hết 5 ngày); `ThaoTac.GIAO_XONG` bỏ; `/ket-qua-giao` gửi DA_GIAO → 400. Trang quản trị đơn đang giao
  có lưu ý "Đang chờ khách bấm … tự xác nhận sau 5 ngày" (đơn khách lẻ ghi thêm khách không bấm được); đơn đã nhận hiện dòng xanh khách / hệ thống
  xác nhận lúc nào.
  - Đã thử API trên `halu_test` (cổng 8081, quét 3 giây, lùi giờ bàn giao 6 ngày bằng SQL; xóa CSDL sau khi thử): 18 kiểm tra đạt (kho không
    còn ghi Đã giao, khách bấm vẫn chạy, quá hạn tự DA_GIAO, chưa tới hạn giữ nguyên, hoàn về không bị tự xác nhận, đơn Zalo khách lẻ tự
    xác nhận rồi đối soát COD được, khách bấm sau đó → 409). `npm run build` đạt. **Chưa bấm thử giao diện trên trình duyệt.**
- (2026-11-20) **Biết khách lẻ đã nhận hàng** (đơn Zalo / Facebook không tài khoản – người dùng chọn làm cả 2 cách):
  - **A. Nhân viên ghi "Khách báo đã nhận"** (`ThaoTac.KHACH_DA_NHAN`; NV bán hàng, **NV kho** – kho tra vận đơn, sửa cùng ngày vì NV kho chỉ thấy lưu ý mà không có nút – và chủ): chỉ đơn **không gắn tài khoản**, DANG_GIAO, vận đơn
    DANG_GIAO. Chọn căn cứ: khách nhắn Zalo / Facebook, khách gọi điện, tra mã vận đơn thấy đã giao; ghi chú tùy chọn. Kết quả như khách tự bấm
    (`ghiDaGiao`); lịch sử ghi "Khách báo đã nhận hàng qua Zalo (nhân viên ghi): …" hoặc "Trang đơn vị vận chuyển báo đã giao <mã vận đơn> (…)",
    người = nhân viên. Đơn khách có tài khoản không có nút (khách tự bấm).
  - **B. Đối soát COD khi đơn còn đang giao**: tiền thu hộ về = shipper đã giao. Đơn COD chưa thu, đơn + vận đơn DANG_GIAO (mọi đơn, kể cả
    khách có tài khoản quên bấm) có trong danh sách / tổng COD chờ đối soát (trang Đối soát ghi "Đang giao, khách chưa xác nhận"), nút đối soát ở
    chi tiết đơn. Khớp tiền → `ghiDaGiao` ("Đã nhận tiền thu hộ từ <đơn vị> (đối soát COD) – hàng đã giao tới khách", email khách) rồi
    DA_DOI_SOAT; lệch → không đổi gì. Vận đơn hoàn về / chưa bàn giao → không đối soát được, báo lý do.
  - Trang quản trị: đơn đang giao có lưu ý theo loại khách (khách lẻ → bấm "Khách báo đã nhận"; COD → tiền về thì đối soát luôn; quá 5 ngày tự
    xác nhận); đơn đã nhận hiện dòng xanh "Đã nhận hàng: <căn cứ> – lúc …" (lấy ghi chú lịch sử DA_GIAO).
  - Đã thử API trên `halu_test` (cổng 8081, tắt email, xóa CSDL sau khi thử): 25 kiểm tra đạt (A: thiếu / sai nguồn → 400, Zalo / tra vận đơn ghi
    đúng lịch sử, ghi lần 2 → 409, đơn có tài khoản không có nút / 409; B: đơn đang giao có trong danh sách + tổng, lệch tiền giữ nguyên, khớp →
    DA_GIAO + DA_DOI_SOAT, đối soát cả lượt 2 đơn, khách bấm sau → 409, hoàn về / chưa bàn giao báo lý do). `npm run build` đạt.
    **Chưa bấm thử giao diện trên trình duyệt.**

- (Lát 5 / 6 / 10 nâng cấp, 2026-11-20) **Quảng bá và gợi ý mã giảm giá** – người dùng yêu cầu: quảng cáo mã ở banner, mã đủ điều kiện còn hiệu lực thì
  gợi ý ngay lúc mua (khách và NV bán hàng tạo đơn tại quầy). Làm như nâng cấp của các lát cũ, **không thêm lát mới**.
  - **Mã công khai / mã riêng:** `MaGiamGia.congKhai` (ô "Gợi ý cho khách"). Chỉ mã công khai được gắn banner và gợi ý; mã riêng chỉ người được báo
    mới gõ được. Mã có sẵn trước nâng cấp = mã riêng (cột thêm với giá trị 0) – chủ cửa hàng tự bật mã muốn quảng bá.
  - **Gợi ý** (`MaGiamGiaService.goiY`, API công khai): chỉ mã công khai đang trong hạn và còn lượt. Mã đủ điều kiện xếp trước theo số tiền giảm
    (mã đầu đánh dấu "Tiết kiệm nhất"), rồi mã chưa đạt đơn tối thiểu theo số tiền còn thiếu; tối đa 5. **Không tự áp mã** – bấm "Dùng" thì đi qua
    kiểm tra mã như khi gõ tay. Hiện ở: giỏ hàng (1 dòng, cả khách vãng lai), trang đặt hàng (danh sách dưới ô mã), form đơn tại quầy.
  - **Banner gắn mã (R28):** chỉ chọn được mã công khai (`/cho-banner` gồm cả mã sắp bắt đầu). Banner tự ẩn khi mã hết hạn / hết lượt / chưa tới ngày /
    thôi công khai (`Banner.lyDoAn`), không xóa; sửa banner mà giữ nguyên mã đang gắn thì không bị chặn dù mã đã hết hiệu lực. Xóa mã (chỉ khi chưa có đơn)
    thì banner bỏ gắn mã. Trên điện thoại thẻ mã nằm dưới ảnh, chấm chuyển banner lên trên.
  - Không làm: gửi email mã hàng loạt, mã dành riêng cho từng khách, giới hạn mỗi khách một lần, tự áp mã tốt nhất.
  - Cột `ma_giam_gia.cong_khai` và `banner.ma_giam_gia_id` tự thêm nhờ `ddl-auto=update` – **đã vào CSDL thật** khi backend 8080 tự khởi động lại.
  - Đã thử API trên CSDL riêng `halu_test` (cổng 8081, tắt email, xóa CSDL sau khi thử): 23 kiểm tra đạt (thứ tự gợi ý, số giảm / còn thiếu, không gợi ý mã
    riêng / chưa tới ngày / hết lượt, tối đa 5, banner chặn mã riêng, banner tự ẩn khi mã chưa tới ngày / thôi công khai / hết lượt sau một đơn, xóa mã bỏ gắn
    banner, phân quyền). **Chưa bấm thử giao diện trên trình duyệt** (chỉ `npm run build`).

## 9. Cách mở session mới

Nhắn: *"Đọc `halu-perfume-web/THIET-KE.md` rồi làm Lát N."*
Nếu trong lúc code phải đổi thiết kế (thêm thuộc tính, đổi tên API…), sửa luôn sơ đồ ở file này để các session sau dùng đúng.

## 10. Giao diện theo Figma (các lát UI)

**Nguồn:** file Figma Community "Local Face | Perfume store web UI" – https://www.figma.com/design/XxfycvLKULAcHYyfYDXcyR
(file key `XxfycvLKULAcHYyfYDXcyR`). Đây là thiết kế của tác giả khác trên Figma Community: dùng làm mẫu giao diện, **thay tên "Local Face"
bằng HALU Perfume, thay logo**, ghi nguồn thiết kế trong README; xem giấy phép trên trang Community của file trước khi đưa web lên mạng.

**Đọc thiết kế ở session mới** (không cần mở Figma):
- Ảnh toàn trang (bề ngang 1440px): `design/figma/01-trang-chu.png` … `07-dich-vu.png`. Đọc ảnh trước để nắm bố cục.
- Số liệu chính xác (màu, font, cỡ chữ, khoảng cách, id node): `design/figma/file.json` (bản tải về từ API, tải lại khi thiết kế đổi).
- Cần ảnh nét hơn một phần: `powershell -ExecutionPolicy Bypass -File design/figma/tai-frame.ps1 -Ids "<id node>" -Scale 2 -Ten <tên>`
  → lưu vào `design/figma/xuat/`. Id node lấy trong `file.json` (tìm theo `name`) hoặc từ link Figma `?node-id=12-34`.
  Token Figma nằm ở biến môi trường `FIGMA_TOKEN` của Windows (không ghi vào file).

### Frame ↔ trang HALU

| Frame Figma (id) | Ảnh | Trang HALU | Ghép dữ liệu |
|---|---|---|---|
| Home page (`36:14`) | `01-trang-chu.png` | `/` | Hero, "Year-End Sale" → **Banner** (lát 10); "Welcome", "Our Values" → nội dung giới thiệu ngắn; "Best selling products" → sản phẩm bán chạy / mới; "Our Collections" → **DanhMuc** (cần ảnh đại diện danh mục: dùng ảnh chính sản phẩm đầu tiên hoặc thêm `DanhMuc.anh`); "Latest Articles" → **BaiViet** tin tức |
| Products List page (`135:450`) | `02-danh-sach-san-pham.png` | `/san-pham` | Breadcrumb; thanh lọc: Collections → danh mục, Fragrance Families → nhóm hương, Gender → giới tính, Occasions → không có dữ liệu (đã thay bằng Thương hiệu, thêm Nồng độ · Khoảng giá · Còn hàng – UI-2); Sort by; lưới 4 cột thẻ sản phẩm (ảnh, tên, sao + số đánh giá, giá, dung tích); "Page 1 of 4" = phân trang; "Special Offers" → Banner |
| Product Detail page (`186:243`) | `03-chi-tiet-san-pham.png` | `/san-pham/:slug` | Ảnh + chấm chuyển ảnh, tên, mô tả ngắn, sao; **chọn dung tích bằng ảnh nhỏ** (BienThe); giá; số lượng; yêu thích; nút "Thêm vào giỏ"; bỏ khối "afterpay"; các đoạn mô tả = `SanPham.moTa`; "Key Notes" → **Tháp hương** từ `SanPham.huongDau / huongGiua / huongCuoi` (thêm ở UI-3); "Reviews" = khung đánh giá (lát 10); "Discover More" = sản phẩm cùng danh mục |
| About Us (`219:1244`) | `04-gioi-thieu.png` | `/gioi-thieu` (BaiViet slug `gioi-thieu`) | Đoạn mở → ảnh lớn; mục `## ` đầu → "Our Story"; ảnh tràn viền; ý con `### ` → cột "What Makes Us Unique"; sau `---` → lời kết (UI-4) |
| Blogs collection (`250:264`) | `05-danh-sach-blog.png` | `/tin-tuc` | BaiViet `TIN_TUC`; ảnh thẻ = `BaiViet.anhBia`; "Filter by Category" bỏ (tin tức không có danh mục) |
| Blog page (`289:414`) | `06-bai-blog.png` | `/bai-viet/:slug` | Ảnh lớn = ảnh bìa; ảnh xen trong bài của Figma không làm; Previous / Next = `baiTruoc` / `baiSau` |
| Our Services (`233:1821`) | `07-dich-vu.png` | `/dich-vu` (BaiViet slug `dich-vu`) | Mỗi ý con `### ` = một khối đánh số 01, 02… (UI-4) |

**Không có trong Figma** (tự dựng theo cùng bộ màu, font, thẻ, nút): đăng nhập, đăng ký, quên / đặt lại mật khẩu, giỏ hàng, đặt hàng,
kết quả thanh toán, đơn hàng của tôi, chi tiết đơn, đổi trả, tài khoản, sổ địa chỉ, yêu thích, gợi ý mùi hương, hỏi đáp, **toàn bộ trang quản trị**.

### Bộ giao diện

**Màu chủ đạo HALU: Trắng + Xanh Navy đậm + Bạc** (chốt ngày 2026-11-14, thay bộ đen / cam đồng của Figma).
Figma chỉ còn dùng để lấy **bố cục, cỡ chữ, khoảng cách**; màu lấy theo bảng dưới.

> **Trạng thái:** **đã áp vào code ở lát UI-M** (2026-11-14), cho cả trang khách và quản trị. Tên biến ghi trong ngoặc
> (bản đầy đủ ở đầu `frontend/src/index.css`).

| Nhóm | Giá trị (biến CSS đề xuất) |
|---|---|
| Trắng | nền trang, thẻ, ô nhập `#FFFFFF` (`--nen`, `--nen-the`); nền phụ trắng ánh bạc `#F3F5F8` (`--nen-nhat`); nền nhấn nhạt `#EEF2F7` (`--nen-nhan`) |
| Navy đậm | `#0B1F3A` (`--navy`, `--nhan`): nút chính, tiêu đề mục, giá, sao, đường kẻ nhấn; rê chuột `#1C3A66`; navy sâu `#071528` (`--navy-sau`) cuối chân trang; liên kết `#1C3F73` |
| Bạc | `#C0C7D0` (`--bac`): đường viền trên chân trang, sao trên nền navy, chi tiết kim loại; viền thường `#D5DAE1`, viền nhạt `#E6E9EE`, viền đậm `#B8C0CB`; **logo chữ ánh bạc** (gradient `#8E98A6 → #C9D0D8 → #F7F9FB → #AEB7C3`) |
| Chữ trên nền trắng | chính `#172235` (đen ngả navy), đoạn văn phụ `#3A4659` (`--chu-nhat`), chú thích `#5E6878` (`--chu-phu`, ≥ 4.5:1) |
| Dải navy | **đầu trang, chân trang, hero, lời chào, khối ưu đãi, ô bộ sưu tập, đầu trang gợi ý**: nền `#0B1F3A`, chữ trắng, chữ phụ bạc `#AEB8C6`, nhấn bạc `#D5DBE2`, nút chính nền bạc chữ navy, nút phụ viền bạc. Ảnh phủ màu navy (không phủ đen) |
| Trạng thái | lỗi `#B42318`, thành công `#1D7A46`, cảnh báo `#8A4B00` (giữ nguyên, không dùng bạc / navy để báo lỗi) |
| Nhấn ấm | **vàng champagne** `#C9A96E` (`--vang`), chữ champagne trên nền trắng `#8A6A2F` (`--vang-chu`) – dùng thật ít: nhãn "Khuyến mãi" / "-x%" (nền champagne chữ navy), sao đánh giá, vạch dưới tiêu đề mục, viền khi rê thẻ sản phẩm, chấm banner đang chọn, vạch trái thông báo nhỏ. **Không** dùng cho nút chính, giá, nền khối lớn, báo lỗi (UI-M nâng cấp 2026-11-24) |
| Font | Figma: **Satoshi** – **thiếu dấu tiếng Việt nên đã thay bằng Be Vietnam Pro** 300 / 400 / 500 / 700 (UI-0). Logo dùng font trang trí `DaniloCatalina` → thay bằng **Fraunces** 700, tô gradient bạc (UI-M). **Tiêu đề lớn trang khách**: **Playfair Display** 400 / 500 / 600 (`--font-tieu-de`, UI-M nâng cấp 2026-11-24); trang quản trị, chữ thường, nút, menu, form giữ Be Vietnam Pro |
| Cỡ chữ | hero 100 (300) / 55; tiêu đề mục 50 (500, màu nhấn) ở trang chủ, 32 ở trang trong; tên sản phẩm (chi tiết) 40; nội dung 16 / dòng 22; menu 16; chữ nhỏ 14, 12 |
| Bo góc | thẻ, nút, khối 10px; chi tiết nhỏ 8px, 4px |
| Nút | chính: nền navy, chữ trắng (trên dải navy: nền bạc, chữ navy), cao 40–50, bo 10; phụ: nền trong suốt, viền navy (trên dải navy: viền bạc, chữ trắng) |
| Bố cục | thiết kế rộng 1440px, lề hai bên ~100px → khung nội dung tối đa ~1240px; thẻ sản phẩm 4 cột |

Cách dùng: **chỉ dùng biến**, không ghi mã màu cứng. Khối nào cần nền navy thì thêm class `dai-navy` (hoặc thêm class của
khối vào nhóm "Dải navy" đầu `index.css`); nhóm này tự đổi biến sang bộ chữ trắng / nhấn bạc. Hộp bật lên ở đầu trang
(`.hop-bat-len`) tự đặt lại bộ nền trắng. Ảnh mẫu Figma (nền đen) vẫn dùng được: trên nền navy đặt `mix-blend-mode: lighten`
hoặc phủ lớp navy mờ.

**Bảng màu gốc Figma (lịch sử, dùng ở UI-0 … UI-2 trước UI-M):** nền `#000000`; thẻ `#1C1C1C`–`#242322`; chân trang `#1D1D1D`;
chữ `#FFFFFF` / `#909090`; nhấn `#AB572D` (chữ nhấn `#C8703F`); viền `#333333` / `#525252`; lỗi `#FF8282`; logo gradient đồng.

Quy tắc: chữ trên giao diện **bằng tiếng Việt**, tiền **VNĐ**; giữ nguyên chức năng và API đang có, chỉ đổi giao diện;
ảnh sản phẩm lấy từ CSDL (ảnh trong Figma chỉ để tham khảo); frontend vẫn phải xem được trên điện thoại.

### Kế hoạch lát UI (mỗi lát một session)

| Lát | Phạm vi |
|---|---|
| UI-0 | Nền tảng: biến màu / font / cỡ chữ trong `index.css`, tải font; **đầu trang** (logo HALU, menu Trang chủ · Sản phẩm · Giới thiệu · Dịch vụ · Tin tức, biểu tượng tìm, tài khoản, yêu thích, giỏ có số), **chân trang**; nút, ô nhập, breadcrumb, `TheSanPham`, `SoSao`, `PhanTrang` theo Figma; áp cho mọi trang khách (chưa sửa bố cục từng trang) |
| UI-1 | Trang chủ (frame Home) |
| UI-2 | Danh sách sản phẩm + trang gợi ý mùi hương |
| **UI-M** | **Đổi bộ màu sang Trắng + Navy đậm + Bạc** (làm **ngay sau UI-2, trước UI-3**, để các lát sau dựng thẳng trên màu mới). Chỉ đổi màu, không đổi bố cục. Chi tiết việc ở "Tiến độ UI". **Nâng cấp 2026-11-24** (đã làm): đồng bộ tông ảnh, nhấn vàng champagne, font tiêu đề có chân, thẻ sản phẩm, nhịp trang + chuyển động |
| UI-3 | Chi tiết sản phẩm + khung đánh giá (quyết định khối Key Notes) |
| UI-4 | Tin tức, bài viết, giới thiệu, dịch vụ, hỏi đáp |
| UI-5 | Trang khách không có trong Figma: đăng nhập / đăng ký / mật khẩu, giỏ, đặt hàng, kết quả thanh toán, đơn hàng, đổi trả, tài khoản, địa chỉ, yêu thích |
| UI-6 | Quản trị: dùng chung bộ màu trắng / navy / bạc (nền trắng, menu trái nền navy, bảng dễ đọc), menu trái, bảng, form, thẻ thống kê |

Cách làm mỗi lát UI: xem ảnh frame → so với trang đang có → dựng lại giao diện → chạy `npm run build` → chụp lại trang
(hoặc mô tả) để so với Figma → đánh dấu tiến độ dưới đây.

**Tiến độ UI**
- [x] **UI-M Đổi bộ màu: Trắng + Navy đậm + Bạc** (chốt và làm 2026-11-14). Đã làm đủ 7 việc dưới đây, chỉ sửa
  `frontend/src/index.css` và `index.html`:
  - `:root` = bộ trắng / navy / bạc (thêm `--navy`, `--navy-sau`, `--bac`, `--chu-nhat`), dùng chung cho khách và quản trị;
    `.giao-dien-khach` không còn bộ biến riêng. Nhóm "Dải navy" (`.dai-navy`, `.dau-trang`, `.chan-trang`, `.tc-hero`, `.tc-chao-mung`,
    `.tc-uu-dai`, `.tc-bst-o`, `.khoi-uu-dai`, `.gy-dau`) đổi biến sang chữ trắng / phụ `#AEB8C6` / nhấn `#D5DBE2`, nút chính nền bạc chữ navy.
  - Giá, sao, tiêu đề, nút chính, tab đang chọn, ô lọc đang chọn: navy. Sao rỗng = viền navy (nền trắng) / viền bạc (dải navy).
  - Nhãn trên ảnh: "Hết hàng" nền navy chữ trắng, "Khuyến mãi" nền bạc chữ navy (để hai nhãn khác nhau). Nút tim trên ảnh nền navy mờ, đã thích = tim đặc trắng.
  - Chân trang: viền trên bạc 2px, nền navy chuyển dần xuống navy sâu. Biểu đồ quản trị: cột navy.
  - Kiểm tra: `npm run build` qua; chụp trang chủ, danh sách, gợi ý, đăng nhập + chân trang (1440px). Trang quản trị chưa chụp
    (cần đăng nhập nhân viên), chỉ dùng biến nên tự đổi theo.
  Việc gốc:
  1. `:root`: thay bộ sáng be / nâu bằng bộ trắng / navy / bạc theo bảng "Bộ giao diện"; thêm biến `--navy`, `--navy-sau`, `--bac`, `--chu-nhat`.
     Áp luôn cho quản trị (UI-6 chỉ còn làm bố cục quản trị).
  2. `.giao-dien-khach`: bỏ bộ biến tối riêng (dùng chung `:root`), `color-scheme: light`; nền `html` / `body` → trắng.
  3. Thêm nhóm **"Dải navy"** (đổi biến sang chữ trắng / nhấn bạc) cho: `.dau-trang`, `.chan-trang`, `.tc-hero`, `.tc-chao-mung`,
     `.tc-uu-dai`, `.tc-bst-o`, `.khoi-uu-dai`, `.gy-dau`.
  4. Đổi màu cứng còn sót từ UI-0 … UI-2: nền đầu trang `rgba(0,0,0,.9)` → navy; menu gập `#0B0B0B`; chân trang `#1D1D1D` → navy
     + viền trên bạc; **logo gradient đồng → bạc**; nền hero `#000` + quầng sáng → navy + quầng bạc (ảnh chai `mix-blend-mode: lighten`);
     ảnh phủ đen (lời chào, khối ưu đãi, gợi ý, bộ sưu tập) → phủ navy; `.khoi-uu-dai` xanh đêm / nâu đồng → navy / navy ánh bạc;
     chữ xám cứng `#C9C9C9` / `#D6D6D6` / `#E6E6E6` → biến; `.gy-o` nền đen mờ → `--nen-the`; nhãn trên ảnh, nút tim trên ảnh nền đen → navy;
     bóng đổ / biểu đồ màu nâu (`rgba(60,40,10,…)`, `--bieu-do #A8711C`) → navy.
  5. `index.html`: `theme-color` `#000000` → `#0B1F3A`.
  6. Kiểm tra: `npm run build`; mở trang chủ, danh sách, gợi ý, giỏ, đặt hàng, quản trị xem tương phản chữ (≥ 4.5:1), sao, nút, ô nhập.
  7. Sửa ghi chú màu trong các mục UI-0 … UI-2 dưới đây thành "lịch sử", đánh dấu UI-M.
- [x] **UI-M nâng cấp 2026-11-24 – Đồng bộ tông ảnh, làm web sang hơn** (đã chốt cả 5 bước, **đã làm đủ 5 bước 2026-11-24**,
  bước 1 theo "cách nhanh"; kết quả và quyết định ở cuối mục này). Lý do: ảnh lấy từ Figma
  (`assets/trang-chu/`, `gioi-thieu/`, `dich-vu/`, `tin-tuc/`) nền tối, tông ấm hổ phách / đồng / tím, trong khi web là trắng / navy / bạc
  tông lạnh → đặt cạnh nhau trông như hai trang ghép lại. Chỉ đổi giao diện: **không đổi API / CSDL**, không dùng dịch vụ ngoài
  (chạy hoàn toàn trên local). Mỗi bước làm xong chạy `npm run build`, chụp 1440 / 390px (không tràn ngang), đánh dấu ở đây.
  1. **Ảnh cùng tông với web** (quan trọng nhất).
     - Cách nhanh (làm trước): mọi ảnh trang trí đặt trong khối có lớp `.anh-lanh` (hoặc thêm vào các lớp đang phủ navy: `.tc-hero`,
       `.tc-chao-mung`, `.tc-bst-o`, `.khoi-uu-dai`, `.gy-dau`, `.xt-anh`, đầu trang `.gt-*` / `.dv-*`, ảnh ghép `.tt-*`) → ảnh giảm độ rực
       (`filter: saturate(.55)` + hơi ngả lạnh) và phủ thêm lớp navy mờ (giữ các `linear-gradient(rgba(11,31,58,…))` đang có). Chữ trắng
       trên ảnh phải còn tương phản ≥ 4.5:1. Không đụng ảnh sản phẩm / ảnh bìa bài viết / banner lấy từ CSDL.
     - Cách đẹp nhất (khi người dùng gửi ảnh): thay từng file trong `assets/` bằng ảnh tông lạnh (chai thủy tinh trong, nắp bạc, nền
       trắng xám hoặc navy – Unsplash / Pexels miễn phí), **giữ nguyên tên file** để không sửa JSX; đổi sang WEBP, mỗi ảnh ≤ ~150KB;
       ghi nguồn ảnh mới trong README (bỏ dòng nguồn Figma của ảnh đã thay).
  2. **Một màu nhấn ấm, dùng thật ít: vàng champagne** `#C9A96E` (biến `--vang`; bản đậm cho chữ trên nền trắng `#8A6A2F` để đủ
     4.5:1, biến `--vang-chu`). Chỉ dùng cho: nhãn "Khuyến mãi" / "-x%", sao đánh giá (đặc), đường kẻ nhấn dưới tiêu đề mục, viền khi rê
     chuột thẻ sản phẩm, chấm đang chọn của banner. **Không** dùng cho nút chính, giá, nền khối lớn, báo lỗi (nút / giá vẫn navy).
     Cập nhật bảng "Bộ giao diện" thêm dòng "Nhấn ấm".
  3. **Font tiêu đề có chân**: thêm **Playfair Display** (có tiếng Việt, Google Fonts, 400 / 500 / 600 + 400 nghiêng) vào `index.html`,
     biến `--font-tieu-de`. Áp cho: chữ lớn hero, tiêu đề mục trang chủ (`.tc-tieu-de`), tiêu đề trang danh sách / tin tức / giới thiệu /
     dịch vụ, tên sản phẩm ở trang chi tiết, tiêu đề bài viết, tiêu đề khung đánh giá. Chữ thường, nút, menu, bảng, form, **toàn bộ trang
     quản trị** giữ Be Vietnam Pro. Logo giữ Fraunces. Kiểm tra dấu tiếng Việt (ạ, ậ, ữ, ỹ…) hiện đúng font, không rơi về font hệ thống.
     Nếu Playfair trông quá cứng thì thử Cormorant Garamond (cùng chỗ áp).
  4. **Thẻ sản phẩm đồng đều** (`TheSanPham`, `.the-san-pham`):
     - Khung ảnh nền trắng ánh bạc `--nen-nhat` cho mọi thẻ, ảnh `object-fit: contain` có lề trong, cùng tỉ lệ 3:4 → ảnh nền trắng /
       nền màu / ảnh vuông đặt cạnh nhau vẫn đều.
     - Rê chuột (đã có nâng thẻ + phóng ảnh): thêm **viền champagne** và **nút "Thêm vào giỏ" trượt lên đáy ảnh**. Bấm nút: sản phẩm
       có 1 dung tích còn hàng → thêm thẳng 1 cái vào giỏ (API giỏ đang có); nhiều dung tích / chưa đăng nhập → mở trang chi tiết như bấm
       thẻ. Hết hàng thì không hiện nút. Điện thoại không có rê chuột → không hiện nút (bấm thẻ như cũ).
     - Nhãn "Khuyến mãi" / "-x%" dùng màu nhấn ở bước 2; "Hết hàng" giữ nền navy.
  5. **Nhịp trang và chuyển động nhẹ**:
     - Trang chủ xen kẽ khối **trắng → navy → trắng ánh bạc**, khoảng cách giữa các khối rộng hơn (≈ 96–120px máy tính, 64px điện thoại).
     - Nội dung **hiện dần khi cuộn tới** (mờ → rõ, trượt lên 16px, 0,5 giây; một hook `useHienKhiCuon` dùng IntersectionObserver, chỉ chạy
       một lần mỗi khối). Tắt hẳn khi máy đặt `prefers-reduced-motion: reduce`.
     - **Khung xám nhấp nháy** (`KhungCho.jsx`: thẻ sản phẩm, dòng bảng, khối chữ) thay chữ "Đang tải…" ở các trang khách
       (danh sách, trang chủ, chi tiết, giỏ, đơn hàng, tin tức…). Trang quản trị giữ chữ "Đang tải…".
     - **Thông báo nhỏ góc màn hình** (`ThongBaoNhanh.jsx` + context, tự tắt sau ~3 giây, có nút ×): khi thêm vào giỏ (thẻ sản phẩm,
       trang chi tiết), thêm / bỏ yêu thích, áp mã giảm giá. Lỗi vẫn hiện tại chỗ như cũ.
  Thứ tự làm đề xuất: **1 (cách nhanh) → 2 → 3 → 4 → 5**; mỗi bước tách riêng được, làm bước nào đánh dấu bước đó ở đây.
  **Đã làm (2026-11-24)** – không đổi API / CSDL; CSS ở khối "UI-M nâng cấp 2026-11-24" cuối `index.css` + biến mới đầu file:
  - [x] 1. Ảnh nền trang trí (`--anh-nen`: lời chào, khối ưu đãi trang chủ, đầu trang gợi ý, ảnh trang đăng nhập, đầu trang giới thiệu / dịch vụ):
    thêm lớp `--loc-lanh` (xanh xám 50%, `background-blend-mode: color`) ngay trên ảnh → bớt rực, ngả lạnh; lớp phủ navy cũ giữ nguyên.
    Ảnh `<img>` trang trí có lớp `.anh-lanh` (`saturate(.55)`): chai hero, ảnh "Giá trị", ảnh bộ sưu tập **chỉ khi là ảnh minh họa Figma**
    (thêm phủ navy nhẹ), ảnh cửa hàng (giới thiệu), 6 ảnh dịch vụ, 4 ảnh ghép tin tức, ảnh khối mời gợi ý (danh sách).
    Ảnh sản phẩm, bìa bài viết, banner từ CSDL không đụng. *Cách đẹp nhất (thay file ảnh tông lạnh) chưa làm – chờ người dùng gửi ảnh.*
  - [x] 2. `--vang` / `--vang-chu`; sao (`--sao`, `--sao-nen`) đổi sang champagne ở cả nền trắng và dải navy (kể cả trang quản trị);
    nhãn "Khuyến mãi", "-x%" (`.ct-giam`, ô dung tích) nền champagne chữ navy; vạch 56×2px dưới `.tc-tieu-de`, `.nd-tieu-de-muc`;
    đường kẻ dưới tiêu đề trang danh sách / chi tiết đơn / tài khoản (`.dsp-dau`, `.ctd-dau`, `.tk-dau`) champagne; chấm banner đang chọn.
  - [x] 3. Playfair Display (cùng link Google Fonts với Be Vietnam Pro): mọi `h1` trang khách + `.tc-tieu-de`, `.nd-tieu-de-muc`,
    tiêu đề "Giá trị", khối ưu đãi, "Ưu đãi đặc biệt", mở đầu tin tức, mục trang chi tiết (`.ct-muc h2`). Chữ 300 cũ (hero, đầu gợi ý) → 400
    (Playfair không có nét 300). Đã chụp kiểm tra dấu tiếng Việt (ả, ẩ, ữ, ậ…) hiện đúng font.
  - [x] 4. `TheSanPham`: khung ảnh nền `--nen-nhat`, ảnh `contain` lề 8%; rê chuột cả ô `.o-san-pham` (nâng 3px, phóng ảnh, viền champagne)
    và nút **"Thêm vào giỏ"** (`.lop-anh-the` đè đúng vùng ảnh 3:4, nút nằm ngoài thẻ `<a>`) trượt lên đáy ảnh; bấm Tab tới nút cũng hiện.
    Đã đăng nhập + 1 dung tích → gọi `GET /api/san-pham/{slug}` (API đang có, vì thẻ tóm tắt không có mã dung tích) lấy dung tích còn hàng
    rồi thêm 1 cái vào giỏ; khác → mở trang chi tiết. Hết hàng không có nút; máy không rê chuột (`hover: none`) ẩn nút.
  - [x] 5. Trang chủ: "Sản phẩm nổi bật" và "Bài viết mới" thành dải tràn viền nền trắng ánh bạc (`.tc-nen-bac`), khoảng cách khối
    `clamp(64px, 8vw, 120px)`. `utils/useHienKhiCuon.js` (callback ref + IntersectionObserver, một lần; giảm chuyển động → hiện ngay) cho
    các khối trang chủ (trừ hero) và "Ưu đãi đặc biệt" trang danh sách. `components/KhungCho.jsx` (`kieu`: the / dai / dong / chu /
    chi-tiet) thay "Đang tải…" ở 16 chỗ trang khách (danh sách, trang chủ, chi tiết, khung đánh giá, giỏ, đặt hàng, đơn hàng, đổi trả,
    tin tức, đọc bài, giới thiệu, hỏi đáp, tài khoản, địa chỉ, yêu thích); chữ "Đang tải…" trên nút "Xem thêm" giữ nguyên.
    `store/ThongBaoNhanhContext.jsx` (bọc ngoài cùng trong `main.jsx`; `bao(noiDung, {loai, lienKet})`, tự tắt 3 giây, tối đa 3 cái,
    nút ×, `aria-live`): thêm vào giỏ (thẻ + trang chi tiết, kèm "Xem giỏ →"), thêm / bỏ yêu thích, áp mã thành công ở trang đặt hàng.
    Lỗi vẫn hiện tại chỗ (trang chi tiết dưới nút, mã giảm giá dưới ô mã); riêng nút nhanh trên thẻ không có chỗ nên lỗi hiện bằng thông báo nhỏ.
  - Kiểm tra: `npm run build` qua; chụp bằng server giả (dữ liệu mẫu, không đụng CSDL) trang chủ 1440 / 390, danh sách (rê chuột + bấm
    "Thêm vào giỏ" → thông báo), khung chờ danh sách / chi tiết / trang chủ, giới thiệu, dịch vụ, tin tức, gợi ý, đăng nhập – không tràn ngang.
- [x] UI-0 Nền tảng – *(ghi chú màu trong UI-0 … UI-2 là lịch sử: bộ tối / cam đồng đã thay bằng trắng / navy / bạc ở UI-M)*
  `index.css`: biến màu / bo góc / font ở `:root` (bộ sáng, quản trị giữ nguyên tới UI-6) và lớp
  `.giao-dien-khach` (bộ tối Figma, `KhachHangLayout` bọc mọi trang khách); mọi màu cứng của các lát trước đã đổi sang biến
  (`--nen`, `--nen-the`, `--nen-nhat`, `--nen-nhan`, `--nen-o-nhap`, `--vien*`, `--chu`, `--chu-phu`, `--nhan`, `--nhan-chu`, `--gia`, `--sao*`,
  `--loi`, `--dung`, `--*-canh-bao`…). Đầu trang mới (logo chữ gradient, menu Trang chủ · Sản phẩm · Giới thiệu · Dịch vụ · Tin tức,
  ô tìm bật lên → `/san-pham?tuKhoa=`, menu tài khoản: tài khoản / đơn hàng / đổi trả / sổ địa chỉ / quản trị / đăng xuất, yêu thích, giỏ có số;
  dưới 960px menu gập vào nút ☰), chân trang 4 cột (Danh mục từ API, Mua sắm, Chăm sóc khách hàng + bài CHINH_SACH, Về HALU + bài GIOI_THIEU).
  Thành phần: `BieuTuong.jsx` (icon SVG nét mảnh kiểu Phosphor), `DuongDan.jsx` (breadcrumb "Trang chủ / …", đã thay ở chi tiết sản phẩm,
  bài viết, đặt hàng, sổ địa chỉ, đơn hàng, đổi trả), `TheSanPham` (thẻ tối, ảnh dọc 3:4, chữ giữa, sao + số đánh giá, giá màu nhấn + nồng độ),
  `SoSao` / `ChonSao` (sao SVG viền + đặc), `PhanTrang` (mũi tên hai đầu, "Trang x / y"), `NutYeuThich` (icon SVG); lưới tối đa 4 cột.
  **Quyết định UI-0:**
  - Font: **Satoshi thiếu 48/51 chữ có dấu tiếng Việt** (đã kiểm tra bảng ký tự) → dùng **Be Vietnam Pro** 300/400/500/700 cho toàn trang;
    logo dùng **Fraunces** 700 (Google Fonts, chỉ tải các chữ "HALU Perfume") tô gradient đồng xấp xỉ gradient của logo Figma.
  - Chữ màu nhấn trên nền tối dùng `--nhan-chu` `#C8703F` (sáng hơn `#AB572D`) để đủ tương phản 4.5:1; nền nút, sao vẫn `#AB572D`.
  - Thẻ sản phẩm hiện **nồng độ** (EDP, EDT…) thay cho "100ml" của Figma vì `SanPhamTomTatResponse` không có dung tích (không đổi API).
  - Chân trang bỏ khối "Subscribe to Our Newsletter" và biểu tượng mạng xã hội (chưa có chức năng / địa chỉ thật) → lời giới thiệu + nút "Tìm mùi hương của bạn".
  - Menu "Giới thiệu" → `/gioi-thieu`, "Dịch vụ" → `/dich-vu`: hai route mới hiển thị `DocBaiViet` với slug cố định `gioi-thieu` / `dich-vu`
    → **quản trị cần tạo 2 bài loại GIOI_THIEU với đúng slug đó** (chưa có thì trang báo "Không tìm thấy bài viết"). Bố cục riêng làm ở UI-4.
  - "Gợi ý mùi hương" không còn trên menu chính (Figma chỉ có 5 mục): lối vào ở trang chủ và chân trang. "Đơn hàng", "Đăng xuất", "Quản trị" vào menu tài khoản.
  - Nút / font mới áp cả trang quản trị (bo 10px, chữ 500, Be Vietnam Pro), màu quản trị không đổi.
- [x] UI-1 Trang chủ – `TrangChu.jsx` dựng lại theo frame Home: **hero** (chữ lớn 300, nút "Mua ngay" → `/san-pham`,
  "Tìm mùi hương của bạn" → `/goi-y`, chai nước hoa bên phải mờ dần vào nền, nền đen có quầng sáng), **Chào mừng** (ảnh nền phủ đen 71%),
  **Giá trị của chúng tôi** (ảnh sát mép trái, nút → `/goi-y`), **Sản phẩm nổi bật** (3 tab Bán chạy · Mới về · Đánh giá cao, dải thẻ
  `TheSanPham` trượt ngang 4 / 3 / ~2 thẻ, mũi tên hai bên, "Xem tất cả" → `/san-pham?sapXep=<tab>`), **Bộ sưu tập** (≤ 7 danh mục,
  hàng 2 · 2 · 3 ô lệch độ rộng như Figma), **khối ưu đãi** (vị trí "Year-End Sale"), **Bài viết mới** (3 bài TIN_TUC).
  Lớp mới trong `index.css`: `.tran-vien` (khối tràn hết bề ngang trong `.noi-dung`; `.giao-dien-khach` thêm `overflow-x: clip`),
  `.nut-lon`, `.tc-*`. Mục tự ẩn khi không có dữ liệu (bộ sưu tập, bài viết); sản phẩm trống thì báo "Cửa hàng chưa có sản phẩm nào".
  **Quyết định UI-1:**
  - **API thêm `sapXep=BAN_CHAY`** cho `/api/san-pham` (và bản quản trị): tổng số chai của sản phẩm trong đơn `DA_GIAO` / `HOAN_TAT`,
    mọi thời gian, không trừ hàng trả; chưa bán thì mới trước (`SanPhamDieuKien.sapXepTheoBanChay`). Trang danh sách có thêm lựa chọn "Bán chạy".
  - "Best selling products" → "Sản phẩm nổi bật" có 3 tab, gộp mục "Sản phẩm mới" và "Được khách đánh giá cao" cũ (tab Đánh giá cao chỉ lấy sản phẩm đã có đánh giá).
  - Ảnh danh mục: ảnh chính của sản phẩm bán chạy nhất trong danh mục (gọi `/api/san-pham?danhMucId&sapXep=BAN_CHAY&kichThuoc=1`);
    danh mục chưa có ảnh thì dùng **ảnh minh họa của Figma** theo thứ tự. Không thêm `DanhMuc.anh`.
  - **Ảnh trang trí** (hero, chào mừng, giá trị, khối ưu đãi, 7 ảnh bộ sưu tập) tải từ Figma, đổi sang WEBP (~700KB tổng) trong
    `frontend/src/assets/trang-chu/`; ghi nguồn trong README. API `/v1/images` của Figma hay báo 429: tải ảnh gốc qua `/v1/files/<key>/images`
    (theo `imageRef` của ô ảnh trong `file.json`).
  - **(UI-1 nâng cấp 2026-11-25) Banner gộp với hero thành một khối đầu trang chủ** (người dùng chọn sau khi xem 3 phương án):
    - **Có banner đang hiện:** `HeroBanner` chạy vòng các banner, mỗi banner phủ kín khối đầu trang và thay hẳn hero cố định.
      - Ảnh banner làm **nền**, neo bên phải; phía trái tối dần sang navy.
      - `tieuDe` là chữ lớn.
      - Có mã gắn kèm thì hiện **dòng ưu đãi** `moTaMa` (vạch champagne bên trái) + "Mã giảm giá được gợi ý sẵn khi bạn đặt hàng".
        **Không hiện mã, không nút sao chép**: bước đặt hàng đã tự gợi ý mã.
      - Hai nút: "Mua ngay" → `lienKet` (trống = `/san-pham`) và "Tìm mùi hương của bạn" → `/goi-y`.
      - Chạy vòng: 5 giây một banner, ảnh nền mờ chéo; dừng khi rê chuột / đang chọn bằng phím; chấm chọn ở đáy khối.
    - **Không có banner:** hero cố định "Đánh thức cảm xúc…".
    - **Đang tải:** khối navy giữ chỗ, không nháy.
    - **Form quản trị banner:** ô "Tiêu đề (chữ lớn hiện trên banner ở trang chủ)"; ảnh nên 1920 × 800, không chèn chữ, để trống nửa trái.
    - **Đã bỏ:** `BangBanner`, `TheMaBanner`, lớp `.bang-banner`, `.the-ma-banner`; lớp mới `.tc-hero-banner`, `.tc-hb-*`.
    - Vị trí khối "Year-End Sale" của Figma (gần cuối trang) luôn là khối ảnh + "Chưa biết chọn mùi nào? Để HALU gợi ý cho bạn" → `/goi-y`.
  - **(UI-1 nâng cấp 2026-11-25) Khối "Giá trị của chúng tôi":** nền đen sát ảnh (`#040506`, lấy đúng màu đen của ảnh) nhạt dần sang xám `#6B6E74`
    ở mép phải (xếp dọc trên điện thoại: nhạt dần từ ảnh xuống), chữ trắng – `.tc-gia-tri` vào nhóm biến chữ sáng của dải navy.
  - Bài viết chưa có ảnh đại diện → thẻ bài viết chỉ có ngày, tiêu đề, tóm tắt, nút "Đọc tiếp" (thêm ảnh bài viết cân nhắc ở UI-4).
  - Lời chào / giá trị là chữ cố định trong code (không lấy từ BaiViet).
  - (Sửa 2026-11-26) Tiêu đề mục trên dải nền bạc (`.tc-nen-bac`: Sản phẩm nổi bật, Bài viết mới) bị dạt trái trên màn rộng vì quy tắc
    margin của `.tc-tieu-de` đè `margin-inline: auto` → thêm `.giao-dien-khach .noi-dung .tc-nen-bac > .tc-tieu-de { margin-inline: auto }`.
- [x] UI-2 Danh sách sản phẩm, gợi ý – `DanhSachSanPham.jsx` dựng lại theo frame Products List: breadcrumb, tiêu đề giữa màu nhấn
  ("Tất cả sản phẩm" / tên danh mục / `Kết quả cho “từ khóa”`) + **đường kẻ nhấn 1px**, thanh **"Lọc theo"** dạng chữ + mũi tên
  (Danh mục · Nhóm hương · Giới tính · Thương hiệu · Nồng độ · Khoảng giá · ô "Còn hàng"), **"Sắp xếp"** bên phải; hàng "N sản phẩm"
  + thẻ bộ lọc đang dùng (bấm × để bỏ, "Xóa tất cả" giữ cách sắp xếp); lưới 4 cột `TheSanPham`; `PhanTrang`; trống thì có nút
  "Xóa bộ lọc" và "Để HALU gợi ý mùi hương"; cuối trang **"Ưu đãi đặc biệt"**. Thành phần mới `HopLoc.jsx` (ô lọc thả xuống: Esc / bấm
  ngoài để đóng, mũi tên lên / xuống chọn). `GoiYMuiHuong.jsx` (không có trong Figma): breadcrumb, đầu trang có ảnh, 4 câu hỏi trong
  khung tối đánh số **01–04** (cùng kiểu trang Dịch vụ), ô lựa chọn viền nhấn khi chọn, "Đã trả lời x / 4 câu"; trang kết quả có tiêu đề
  + đường kẻ như danh sách, tiêu chí dạng thẻ, lý do gợi ý nằm trong khung nhấn dưới mỗi thẻ. CSS: phần "UI-2" cuối `index.css`
  (`.dsp-*`, `.thanh-loc`, `.hop-loc`, `.the-dang-loc`, `.khoi-uu-dai*`, `.gy-*`).
  **Quyết định UI-2:**
  - Bỏ ô tìm kiếm riêng của trang danh sách: tìm bằng ô tìm ở đầu trang (UI-0), từ khóa hiện ở tiêu đề + thẻ bộ lọc.
  - "Occasions" (không có dữ liệu) → **Thương hiệu**; thêm Nồng độ, Khoảng giá, Còn hàng vào cùng thanh (giữ đủ bộ lọc của lát 2). Không đổi API.
  - "Special Offers" → tối đa **2 banner**, xen kẽ ảnh trái / phải trên nền ngả xanh đêm / nâu đồng như Figma; ảnh banner giữ tỉ lệ
    16:5 (không cắt chữ có sẵn), bên cạnh là tiêu đề banner + nút "Xem ưu đãi" (khi có liên kết). Chưa có banner → một khối mời
    "Chưa biết chọn mùi nào?" → `/goi-y` (ảnh Figma `uu-dai.webp`).
  - Không lấy thêm ảnh Figma mới; trang gợi ý dùng lại `uu-dai.webp` cho đầu trang.
- [x] UI-3 Chi tiết sản phẩm, đánh giá (2026-11-14) – `ChiTietSanPham.jsx` dựng lại theo frame Product Detail: breadcrumb; **hai cột**
  532 / 608: ảnh lớn 2:3 (nền trắng ánh bạc, `object-fit: contain`, dính khi cuộn) + **chấm chuyển ảnh** và mũi tên hai bên (thay hàng ảnh nhỏ);
  bên phải thương hiệu, tên 40/500, **mô tả ngắn** (đoạn đầu của `moTa`, tối đa 4 dòng – *nâng cấp (4) ngày 2026-11-24 thay bằng slogan `khauHieu` nhập riêng*), sao + "(số)" + "Xem đánh giá" → `#danh-gia`,
  thẻ nồng độ / giới tính / nhóm hương, **chọn dung tích bằng ảnh nhỏ** 88×125 (ảnh chính sản phẩm) + "50 ml" gạch chân navy khi chọn,
  giá, còn hàng + SKU, hàng **"Số lượng [ − 1 + ]"** (khung bo 10 cao 48) + **"Yêu thích ♡"**, nút **"Thêm vào giỏ"** rộng 381.
  Dưới: **mục mô tả** (tiêu đề 32/500, đoạn 20/400), **Tháp hương** (3 cột, tên tầng + nốt hương + ảnh tròn 230; điện thoại: mỗi tầng một hàng,
  ảnh 96 bên trái), **Đánh giá** (`KhungDanhGia.jsx`), **Khám phá thêm** (dải trượt `TheSanPham`).
  `KhungDanhGia` theo khối Reviews: tiêu đề 50 giữa, trái **thanh % theo từng mức sao** (bấm để lọc như cũ), phải sao lớn + "x trên 5" +
  "N đánh giá" + **"+ Viết đánh giá"** (chưa đăng nhập → trang đăng nhập; đủ điều kiện → mở form; không đủ → hiện lý do); mỗi đánh giá:
  **ảnh đại diện tròn = chữ cái đầu của tên** (nền navy viền bạc), sao, nội dung dòng 32, tên + ngày + "✓ Đã mua hàng";
  **"Xem thêm đánh giá"** nối thêm 5 đánh giá mỗi lần (thay `PhanTrang`). Mở từ link `#danh-gia` (trang đơn hàng) thì form tự mở.
  Thành phần mới `DaiTruot.jsx` (tách từ `TrangChu.jsx`, dùng chung). CSS: phần "UI-3" cuối `index.css` (`.ct-*`, `.dg-*`, `.thanh-sao`,
  `.tong-danh-gia`, `.diem-lon`); đã bỏ CSS chi tiết cũ (`.chi-tiet-luoi`, `.anh-nho`, `.chon-dung-tich`, `.mo-ta`…).
  Kiểm tra: `mvnw compile` + `npm run build` qua; chụp 1440px và 390px (không tràn ngang) với 2 sản phẩm thử (có / không có tháp hương) trên
  backend thử cổng 8081, đã xóa sản phẩm thử sau khi chụp. Chưa chụp được danh sách đánh giá có nội dung và hàng "Số lượng" (CSDL thử
  không có đánh giá / tồn kho).
  **Quyết định UI-3:**
  - **Key Notes → thêm 3 thuộc tính `SanPham.huongDau`, `huongGiua`, `huongCuoi`** (chữ tự do ≤ 200 ký tự, có thể trống; CSDL tự thêm cột nhờ
    `ddl-auto=update`). Form sửa sản phẩm (quản trị) có mục "Tháp hương" 3 ô. Tầng nào trống thì ẩn cột đó, trống cả 3 thì ẩn khối.
    *(Đã bỏ ở nâng cấp (3) ngày 2026-11-24 – nay là dòng thời gian dọc bằng chữ.)* Ảnh minh họa 3 tầng (trái cây cam chanh / hoa hồng / bột hổ phách) lấy từ Figma, cắt tròn theo mặt nạ, WEBP trong
    `frontend/src/assets/chi-tiet/` (~124KB), **dùng chung cho mọi sản phẩm** (không có ảnh riêng theo nốt hương).
  - Các đoạn "The Golden Overture", "The Heart of Elegance"… của Figma: **dòng trong `moTa` bắt đầu bằng `## ` thành tiêu đề mục**
    (ghi chú ngay ở nhãn ô Mô tả của form quản trị); phần trước tiêu đề đầu tiên có tiêu đề "Thông tin sản phẩm". Không đổi API.
  - Bỏ khối "afterpay". "99% reviewers recommend" không có dữ liệu → thay bằng dòng "Chỉ khách đã mua và nhận hàng mới được đánh giá".
  - Thanh sao hiện **%** như Figma (số lượng xem khi rê chuột).
  - "Khám phá thêm": tối đa 8 sản phẩm cùng danh mục (bán chạy trước, trừ sản phẩm đang xem); danh mục có ≤ 4 sản phẩm khác thì thêm
    sản phẩm bán chạy của cả cửa hàng. Không có sản phẩm nào thì ẩn mục.
  - Hết hàng: ẩn hàng "Số lượng", nút đổi thành "Tạm hết hàng" (giữ như lát 4); dung tích hết hàng gạch chữ, ảnh mờ.
  **UI-3 nâng cấp 2026-11-24 – hiện đủ dữ liệu quản trị đã nhập** (chỉ sửa `ChiTietSanPham.jsx` + phần UI-3 của `index.css`;
  không đổi API / CSDL). Lý do: dữ liệu thật (mô tả dán từ web khác, logo + quốc gia thương hiệu, nhiều ảnh vuông) hiện sơ sài.
  - **Mô tả tự nhận dòng tiêu đề**: ngoài `## `, dòng ≤ 120 ký tự, ≤ 20 chữ, không kết thúc bằng dấu câu (`. ! ? … , ; : " ” ' ) ]`)
    và có dòng sau → tiêu đề mục (h2). Mô tả ngắn cạnh tên = đoạn văn đầu tiên (không lấy dòng tiêu đề).
  - **Thương hiệu**: logo (`ThuongHieu.logo`, lỗi ảnh thì hiện tên) + quốc gia (`quocGia`) phía trên tên, bấm → lọc theo thương hiệu.
    Thẻ nhóm hương bấm → `/san-pham?nhomHuong=`.
  - **Ảnh**: khung ảnh lớn vuông 1:1 (trước 2:3); **hàng ảnh nhỏ** 76px dưới ảnh lớn thay chấm chuyển ảnh.
  - **Dung tích**: "Dung tích: 100 ml" phía trên; mỗi ô có ảnh 96×96, dung tích, **giá của dung tích đó** (hoặc "Hết hàng"),
    nhãn **-x%** khi có giá khuyến mãi. Giá chính có nhãn -x% và dòng "Tiết kiệm …".
  - **Bảng "Thông tin chi tiết"** (bên phải mô tả, dính khi cuộn; điện thoại: nằm trên mô tả): thương hiệu, xuất xứ thương hiệu,
    danh mục, nồng độ, giới tính, nhóm hương, các dung tích, mã SKU đang chọn, đổi trả (theo `DanhMuc.choPhepDoiTra`:
    "Được đổi trả theo chính sách của HALU" / "Không áp dụng (hàng chiết)"). Hương đầu / giữa / cuối không lặp lại ở bảng (đã có khối Tháp hương).
  - Mô tả rộng tối đa ~820px, chữ 16–18 dòng 1.7 cho dễ đọc. Kiểm tra: `npm run build`; chụp 1440px (Dior Sauvage EDP) và 390px
    (Dior Sauvage EDP Chiết, không tràn ngang) trên dữ liệu thật, chỉ đọc API.
  **UI-3 nâng cấp 2026-11-24 (5) – Bớt nhập hồ sơ mùi hương** (người dùng thấy mỗi sản phẩm mới phải nhập lại mùi hương chính mệt):
  - **Hàng chiết tự mượn của chai nguồn** (chỉ khi xem, không chép vào CSDL): sản phẩm có biến thể chiết (`bienTheNguon`, lát 13) thì
    `SanPhamChiTietResponse.congKhai` lấy sản phẩm chứa chai nguồn của biến thể chiết đầu tiên (theo dung tích); **ô nào trống mới
    mượn ô đó** (danh sách mùi hương chính rỗng, từng số mùa / ngày / đêm / lưu / toả null, từng tầng tháp hương null) – `HoSoMuiHuongResponse.gop`.
    Sửa chai gốc thì bản chiết đổi theo. API quản trị (`quanTri`) chỉ trả dữ liệu riêng để form sửa đúng cái đã nhập; form có dòng nhắc
    khi sản phẩm có cỡ chiết. Ví dụ thật: Dior Sauvage EDP Chiết (đã nhập mùa, tháp hương, chưa có mùi hương chính) nay hiện 10 mùi
    hương chính của Dior Sauvage EDP, mùa / tháp hương vẫn là của bản chiết.
  - *(Đã bỏ ngày 2026-11-25)* Nút "Chép từ sản phẩm khác" (điền sẵn cả hồ sơ + tháp hương của chai khác): người dùng thấy không hợp
    lý vì mỗi chai có bộ mùi khác nhau → thay bằng danh mục mùi hương bên dưới.
  - **Danh mục mùi hương tự gom** (2026-11-25): không có bảng hay màn hình mới – danh mục = các tên mùi hương chính đã lưu ở mọi sản
    phẩm (`GET /api/quan-tri/san-pham/danh-muc-mui-huong` → `[{ten, soSanPham}]`, gộp theo collation MySQL nên không phân biệt hoa
    thường / dấu, dùng nhiều nhất lên đầu). Form: dưới danh sách mùi hiện các nút tên mùi (tô màu như thanh ở trang bán, bỏ tên đã có
    ở dòng trên, hiện 24 nút đầu + "Xem tất cả"), bấm → thêm dòng với tên đó (viết hoa chữ đầu), con trỏ nhảy sang ô độ mạnh; ô tên
    có gợi ý khi gõ (`datalist`); nút "+ Mùi mới (gõ tên)" cho tên chưa có. Tên mới tự vào danh mục sau khi lưu sản phẩm (form tải lại
    danh mục sau khi thêm / sửa). Độ mạnh vẫn nhập riêng từng chai.
  - Kiểm tra: `mvnw compile`, `npm run build`; đọc API công khai 8080 (bản chiết mượn đúng, chai gốc không đổi); đọc danh mục trên 8080
    (21 tên từ dữ liệu thật); bấm thử 2 nút mùi trên form Thêm sản phẩm (không lưu) → thêm 2 dòng, con trỏ ở ô độ mạnh, 2 nút đó ẩn khỏi danh mục.
  **UI-3 nâng cấp 2026-11-24 (4) – Slogan riêng dưới tên sản phẩm** (người dùng không muốn lấy đoạn đầu mô tả):
  - Thuộc tính mới `SanPham.khauHieu` (cột `khau_hieu` varchar(200), cho phép null; backend 8080 của người dùng đã tự thêm cột vào
    `halu_perfume`). Form quản trị có ô "Slogan" ngay trên ô Mô tả; bỏ trống / toàn khoảng trắng → null.
  - Trang chi tiết: dưới tên sản phẩm hiện slogan chữ nghiêng nét mảnh (Be Vietnam Pro 300 italic – đã thêm kiểu nghiêng vào link
    Google Fonts; Fraunces chỉ tải cho chữ logo nên không có dấu tiếng Việt). **Không có slogan thì không hiện gì**, không còn cắt
    đoạn đầu mô tả.
  - Kiểm tra: `mvnw compile`, `npm run build`; thử API trên 8081 + `halu_test` (tạo có slogan → đã cắt khoảng trắng, trang khách đọc
    được, 201 ký tự → 400 "Slogan tối đa 200 ký tự", sửa thành trống → null) rồi xóa `halu_test`; chụp 1440 / 390px với slogan chèn
    tạm trong trình duyệt.
  **UI-3 nâng cấp 2026-11-24 (3) – Tháp hương thành dòng thời gian dọc, bỏ ảnh minh họa** (người dùng thấy ảnh minh họa giống AI, muốn đơn giản):
  - Bỏ 3 ảnh tròn lấy từ Figma (đã xóa `frontend/src/assets/chi-tiet/` và dòng ghi nguồn trong README). Không đổi dữ liệu / API.
  - Thử hình tháp bậc chữ (dải navy rộng dần, chữ trắng) → người dùng thấy khó đọc, chọn **dòng thời gian dọc**: nền trắng, chữ
    navy, rộng tối đa 720px, canh trái; đường kẻ bạc bên trái nối 3 chấm (đầu: chấm rỗng, giữa: chấm bạc, cuối: chấm navy đặc).
    Mỗi tầng: tên + mốc thời gian cố định (5–15 phút / 20–60 phút / hơn 6 giờ – mốc chung của nước hoa, không đo riêng từng chai),
    dòng dưới là các nốt ngăn bằng " · " (dấu chấm dính vào nốt trước nên không rơi đầu dòng).
  - Nốt tự tách từ chữ quản trị đã nhập (`tachNot` trong `ChiTietSanPham.jsx`): theo dấu phẩy, chấm phẩy, "và", "&" **nằm ngoài
    ngoặc đơn** ("Long diên hương (Ambroxan, Ambergris)" giữ nguyên), viết hoa chữ đầu. Dưới tháp có 1 dòng giải thích 3 tầng.
  **UI-3 nâng cấp 2026-11-24 (2) – Hồ sơ mùi hương kiểu Fragrantica** (làm theo ảnh web tham khảo người dùng gửi):
  - **Không lấy tự động từ Fragrantica** (không có API công khai, web chặn máy tự vào lấy dữ liệu → không chạy ổn trên local) và
    **không có link sang Fragrantica** (bản đầu có ô link + nút "FRAGRANTICA ↗", người dùng bảo bỏ). Quản trị **nhập tay** ở mục
    "Hồ sơ mùi hương" của form sửa sản phẩm (có thể chép từ trang Fragrantica của chai): **mùi hương chính** (accord: tên tự gõ +
    độ mạnh 1–100 theo độ dài thanh, tối đa 12, có xem trước màu); mức hợp **Đông / Xuân / Hè / Thu / Ngày / Đêm** 0–100;
    **lưu hương** (giờ, 1–48); **toả hương** (mét, 0,1–20).
  - Dữ liệu: lớp nhúng `HoSoMuiHuong` (8 cột trong `san_pham`, đều cho phép null) + danh sách `MuiHuongChinh` (bảng
    `san_pham_mui_huong_chinh`, cột `thu_tu` giữ thứ tự nhập). Trống hết → `hoSoMuiHuong = null`. Tên mùi trùng (không phân biệt hoa
    thường, gộp khoảng trắng) chỉ giữ dòng đầu. Cột `link_fragrantica` của bản đầu đã xóa khỏi `halu_perfume`
    (2026-11-24, theo yêu cầu người dùng, kèm 1 link đã nhập).
  - Trang chi tiết: **thẻ dọc** (`components/HoSoMuiHuong.jsx`) là **cột thứ ba** cạnh phần mua (ảnh | thông tin | thẻ 260–290px):
    logo hãng trong khung, "MÙI HƯƠNG CHÍNH" + các thanh màu thẳng mép trái (xếp độ mạnh giảm dần, dài theo độ mạnh, tối thiểu 40%),
    lưới 4 cột **Đông · Xuân · Hè · Thu / Ngày · Đêm · Lưu · Toả** (biểu tượng + thanh màu; Lưu / Toả ghi "~12 giờ", "~2 mét", rê chuột
    thấy lời đọc). Có thẻ thì phần thông tin chỉ ghi tên hãng (logo nằm ở thẻ). 800–1200px: thẻ xuống hàng riêng, logo | mùi | lưới
    nằm ngang; điện thoại: thẻ nằm dưới nút "Thêm vào giỏ". Phần nào chưa nhập thì ẩn phần đó.
  - **Màu thanh** theo tên mùi (`utils/muiHuong.js`, bỏ dấu rồi so từ khóa Việt / Anh: cam chanh vàng, the mát / thơm mát xanh lá,
    hổ phách nâu cam, va-ni kem, oải hương / xạ hương / hương hồi tím nhạt, gỗ nâu…; không khớp → bạc `#D5DAE1`); chữ đậm hay trắng
    tùy độ sáng nền. Lời đọc: lưu ≤ 3 giờ Ngắn, ≤ 6 Vừa phải, ≤ 9 Lâu, > 9 Rất lâu; toả ≤ 0,5 m Gần da, ≤ 1,5 Vừa phải, ≤ 3 Xa, > 3 Rất xa.
  - Kiểm tra: `mvnw compile` (backend 8080 của người dùng tự khởi động lại, đã thêm cột / bảng vào `halu_perfume`); `npm run build`;
    thử API trên backend 8081 + CSDL `halu_test` (tạo, đọc công khai, lỗi nhập, sửa bớt mùi, xóa hết → null) rồi xóa `halu_test`;
    chụp trang chi tiết 1440 / 1024 / 390px (không tràn ngang) trên dữ liệu thật, mùi hương chính chèn tạm trong trình duyệt khi chụp.
- [x] UI-4 Tin tức, bài viết, giới thiệu, dịch vụ, hỏi đáp (2026-11-14) – theo 4 frame "Blogs collection", "Blog page", "About Us",
  "Our Services"; Hỏi đáp không có trong Figma, dựng cùng bộ giao diện.
  - `TinTuc.jsx`: breadcrumb, tiêu đề lớn giữa, **lời mở + ảnh ghép 4 ô** (ảnh Figma), **ô tìm** (từ khóa trên URL `?tuKhoa=`, thẻ bỏ tìm),
    **"Sắp xếp"** Mới nhất / Cũ nhất (`HopLoc`, `?sapXep=CU_NHAT`), **lưới 3 cột** thẻ `TheBaiViet` (ảnh vuông, ngày, tiêu đề 20/500,
    tóm tắt 5 dòng, nút "Đọc tiếp"), **"Xem thêm"** nối thêm 9 bài (thay `PhanTrang`).
  - `DocBaiViet.jsx`: ngày + loại giữa, tiêu đề 40–50/400 giữa, **ảnh bìa** 1236:628, nội dung rộng ≤ 960, cuối bài **Bài trước · Chia sẻ
    (Facebook, sao chép liên kết) · Bài sau**. Mở `/bai-viet/gioi-thieu` hoặc `/bai-viet/dich-vu` thì chuyển sang trang riêng.
  - `GioiThieu.jsx` (`/gioi-thieu`), `DichVu.jsx` (`/dich-vu`): đầu trang ảnh phủ navy + tiêu đề + đoạn mở; bố cục dựng từ nội dung bài
    theo quy ước mới (xem quyết định). Hỏi đáp `HoiDap.jsx`: tiêu đề lớn, ô lọc tại chỗ (không phân biệt dấu), danh sách mở / đóng có dấu
    + / −, khối cuối "Chưa tìm thấy câu trả lời?" → Gợi ý mùi hương / Dịch vụ.
  - Trang chủ "Bài viết mới" dùng chung thẻ `TheBaiViet` (có ảnh bìa). Quản trị `SuaBaiViet`: khối **Ảnh bìa** (chọn / đổi / xóa, lưu ngay,
    chỉ hiện khi bài đã tạo và không phải FAQ) + hướng dẫn `###`, `---` (và gợi ý riêng khi slug là `gioi-thieu` / `dich-vu`).
  - Mới: `components/TheBaiViet.jsx`, `utils/baiViet.js` (`tachKhoi`, `chiaMuc`, `useBaiViet`, `useBaiVietCoDinh`, `useTieuDeTab`),
    `utils/noiDungMacDinh.js`, biểu tượng `Facebook`, `LienKet`; ảnh WEBP (~500KB) trong `frontend/src/assets/gioi-thieu/`, `dich-vu/`, `tin-tuc/`.
    CSS: phần "UI-4" cuối `index.css` (`.the-bv`, `.luoi-bai-viet`, `.tt-*`, `.db-*`, `.nd-*`, `.gt-*`, `.dv-*`, `.hd-*`); đã bỏ CSS cũ
    `.trang-bai-viet`, `.ds-bai-viet`, `.the-bai-viet`, `.doc-bai`, `.tc-bai-viet`.
  - Kiểm tra: `mvnw compile` + `npm run build` qua; backend thử cổng 8081: 21 kiểm tra API đạt (tạo bài, đặt / thay / xóa ảnh bìa, ảnh sai
    định dạng → 400, file cũ bị xóa, sắp xếp, tìm trong nội dung, từ khóa có `%` `_`, bài trước / sau); chụp 1440px cả 5 trang + Tin tức
    ở 390px, các trang khác ở ~500px (Chrome headless không thu nhỏ hơn) – không tràn ngang. Bài thử "[Thử UI-4]" đã xóa (kèm file ảnh).
  **Quyết định UI-4:**
  - **Thêm `BaiViet.anhBia`** (đường dẫn `/uploads/bai-viet/…`, có thể trống; cột tự thêm nhờ `ddl-auto=update`) + `doiAnhBia()`; API
    riêng `POST / DELETE /api/quan-tri/bai-viet/{id}/anh-bia` (form tạo / sửa bài vẫn gửi JSON như cũ). Bài chưa có ảnh: ô navy chữ "HALU" ánh bạc.
  - **Quy ước nội dung thêm** (không đổi API): `### ` = tiêu đề nhỏ / ý con, dòng `---` = đường kẻ. Trang Giới thiệu / Dịch vụ đọc bài theo
    cấu trúc: đoạn trước `##` / `###` đầu tiên → chữ trên ảnh lớn; `## ` → mục (tiêu đề giữa); `### ` → cột (Giới thiệu) / khối đánh số
    01–06 ảnh xen kẽ trái phải (Dịch vụ, ảnh Figma dùng lần lượt, quá 6 thì lặp); chữ sau `---` → lời kết. Tóm tắt (`tomTat`) bỏ dòng `---`.
  - **Chưa có bài slug `gioi-thieu` / `dich-vu`** (hoặc đang ẩn) thì hiện **nội dung mặc định** viết sẵn trong `utils/noiDungMacDinh.js`
    (chỉ nói những gì web thật sự có: gợi ý mùi hương, nhiều dung tích, đánh giá của người đã mua, VNPay / QR / COD, giao hàng, đổi trả)
    thay cho thông báo "Không tìm thấy bài viết" của UI-0. Quản trị tạo bài loại GIOI_THIEU đúng slug là trang dùng bài đó.
  - API công khai `/api/bai-viet` thêm `tuKhoa` (tiêu đề + nội dung) và `sapXep=CU_NHAT`; thay truy vấn `dangHien` bằng Specification.
  - "Filter by Category" của Figma bỏ (tin tức không có danh mục). Ảnh xen giữa bài viết (frame Blog page) **chưa làm** – nội dung vẫn là
    chữ thường, chỉ có một ảnh bìa. Chia sẻ: Facebook + sao chép liên kết (bỏ Twitter / LinkedIn).
  - "Bài trước" = tin đăng ngay trước (cũ hơn), "Bài sau" = tin đăng ngay sau (mới hơn), chỉ trong loại TIN_TUC đang hiện.
  - (Sửa 2026-12-02, người dùng tải ảnh bìa cho bài Giới thiệu mà trang không đổi) **Ảnh bìa dùng cho 2 trang cố định**: bài slug `gioi-thieu`
    → ảnh tràn viền của trang Giới thiệu (sau mục `##` đầu tiên; bài chưa có mục `##` thì ngay sau đầu trang); bài slug `dich-vu` → ảnh nền
    đầu trang Dịch vụ. Chưa có ảnh bìa thì giữ ảnh mặc định trong `assets/`. Ảnh nền đầu trang Giới thiệu và 6 ảnh khối Dịch vụ vẫn cố định.
    Form quản trị ghi rõ ảnh bìa của 2 bài này hiện ở đâu. Chỉ sửa frontend, không đổi API.
- [x] UI-5 Các trang khách còn lại (2026-11-14) – không có trong Figma, dựng cùng bộ giao diện (tiêu đề navy + đường kẻ nhấn,
  số đánh mục 01–04 kiểu trang Dịch vụ, ô nhập cao 48 bo 10, khối nền trắng ánh bạc). Chỉ đổi giao diện, **không đổi API**.
  - **Đăng nhập / đăng ký / quên / đặt lại mật khẩu**: `KhungXacThuc.jsx` – thẻ hai nửa: trái dải navy có ảnh `chao-mung.webp` (logo,
    khẩu hiệu, 4 lợi ích khi có tài khoản), phải form; nút chính rộng hết, đường ngăn "Chưa có tài khoản?" + nút viền "Tạo tài khoản mới".
    Điện thoại: dải ảnh thu gọn (ẩn danh sách lợi ích) nằm trên form.
  - **Thanh bước mua hàng** `BuocMuaHang.jsx` (Giỏ hàng → Đặt hàng → Hoàn tất) ở giỏ hàng, đặt hàng và khối đặt / thanh toán thành công.
  - **Giỏ hàng**: tiêu đề giữa + đường kẻ, bảng 5 cột (ảnh 3:4 · tên, thương hiệu, dung tích, SKU, giá · ô số lượng một khung · thành tiền ·
    nút thùng rác), dưới bảng "← Tiếp tục mua sắm" + "Xóa hết giỏ hàng"; bên phải khung **Tóm tắt đơn hàng** (`.tom-tat-don`, dính khi cuộn).
    Giỏ trống: biểu tượng tròn + "Xem sản phẩm" / "Để HALU gợi ý mùi hương". Điện thoại: mỗi dòng 2 hàng (ảnh | tên, xóa / số lượng, tiền).
  - **Đặt hàng**: 3 mục **01 Địa chỉ · 02 Cách thanh toán (lưới 2 cột) · 03 Ghi chú**, ô lựa chọn viền navy khi chọn; khung đơn hàng bên phải
    có ảnh nhỏ + số lượng ở góc ảnh, ô mã giảm giá, tổng tiền lớn.
  - **Chi tiết đơn**: vừa đặt / vừa thanh toán xong → thanh bước (Hoàn tất) + khối thành công (dấu tích tròn, 2 nút); đầu trang "Đơn …" +
    nhãn trạng thái + đường kẻ; thanh tiến trình nền bạc nhạt; sản phẩm có ảnh nhỏ, "★ Viết đánh giá". **Kết quả thanh toán**: vòng xoay
    "Đang kiểm tra…" giữa trang.
  - **Khung tài khoản** `KhungTaiKhoan.jsx` cho Tài khoản, Đơn hàng của tôi, Đổi trả của tôi, Sổ địa chỉ, Yêu thích: breadcrumb, menu trái
    (ảnh đại diện chữ cái đầu của tên gọi, 5 mục có biểu tượng, Đăng xuất), tiêu đề + nút bên phải. Dưới 900px menu thành dải nút tròn trượt ngang.
    Tài khoản: dải Email · Loại tài khoản · Tham gia + 2 thẻ (Thông tin cá nhân | Đổi mật khẩu). Đơn hàng: tab gạch chân có số, thẻ đơn
    (mã, ngày, nhãn, ảnh nhỏ, tổng, nút). Sổ địa chỉ: lưới thẻ, thẻ mặc định viền navy, nút chữ Sửa · Đặt làm mặc định · Xóa. Yêu thích: lưới 3 cột.
  - **Gửi đổi trả / chi tiết đổi trả**: mục đánh số 01–04, lựa chọn hình thức / lý do lưới 2 cột, đầu trang như chi tiết đơn.
  - Mới: `components/KhungXacThuc.jsx`, `KhungTaiKhoan.jsx` (kèm `chuCaiDau`), `BuocMuaHang.jsx`; biểu tượng `GoiHang`, `DoiTra`, `GhimBanDo`,
    `DangXuat`, `DauTich`, `ThungRac`, `KhoaSo`. CSS: phần "UI-5" cuối `index.css` (`.xt-*`, `.buoc-mua`, `.gh-*`, `.tom-tat-don`, `.ds-sp-nho`,
    `.dh-*`, `.ctd-*`, `.dt-*`, `.tk-*`, `.don-*`, `.trang-trong`); `.xt-anh` thêm vào nhóm "Dải navy". Kiểu dùng chung (`.o-nhap`, `.o-chon`,
    `.khung`, `.dong-tien`, `.tien-trinh`, `.thong-bao`, `.nhan`) chỉ đổi trong `.giao-dien-khach` nên **trang quản trị không bị ảnh hưởng**.
    Đã bỏ CSS cũ không còn dùng (`.the-form`, `.dong-gio`, `.ds-gio`, `.the-don-khach`, `.ds-sp-don`, `.dat-thanh-cong`, `.the-dia-chi`…).
  - Kiểm tra: `npm run build` qua. CSDL đang chưa có sản phẩm nên chụp bằng **máy chủ giả** (phục vụ `dist`, trả dữ liệu mẫu cho các API cần
    đăng nhập, không ghi gì vào CSDL): 13 trang ở 1440px và 10 trang ở 390px, không trang nào tràn ngang.
  **Quyết định UI-5:**
  - Tổng tiền trong giỏ / đơn đổi từ màu đỏ lỗi sang **navy** (đỏ chỉ dùng báo lỗi, theo bảng "Bộ giao diện").
  - Đăng ký mở từ trang đăng nhập thì giữ "trang đang muốn vào": đăng ký xong quay về trang đó (trước đây luôn về trang chủ).
  - Giỏ hàng chỉ còn một dòng "Tạm tính" (bỏ dòng trùng); "Đặt hàng" → "Tiến hành đặt hàng". Nút "Xóa" từng dòng → biểu tượng thùng rác.
  - Trang Tài khoản không còn các liên kết "Đơn hàng của tôi →", "Sổ địa chỉ →" (đã có ở menu trái).
- [x] UI-6 Quản trị (2026-11-14) – không có trong Figma, dựng cùng bộ trắng / navy / bạc. Chỉ đổi giao diện, **không đổi API**.
  - `QuanTriLayout.jsx` dựng lại: **menu trái nền navy** (rộng 252, dính khi cuộn; logo "HALU" ánh bạc + chữ "QUẢN TRỊ"), mục chia **4 nhóm**
    Bán hàng (Tổng quan · Đơn hàng · Đổi trả · Đối soát) · Hàng hóa (Sản phẩm · Danh mục · Thương hiệu · Tồn kho) · Tiếp thị, nội dung
    (Mã giảm giá · Đánh giá · Banner · Bài viết) · Cửa hàng (Người dùng · Báo cáo), mỗi mục có biểu tượng, mục đang mở nền bạc mờ + vạch bạc trái;
    ẩn / hiện theo vai trò như cũ. Cuối menu: ảnh đại diện chữ cái đầu + tên + vai trò, Tài khoản, Về cửa hàng, Đăng xuất.
    **Thanh trên** trắng: "Quản trị / <mục đang mở>", ngày hôm nay, nút "Xem cửa hàng". Vùng nội dung nền trắng ánh bạc `--nen-nhat`, thẻ / bảng nền trắng.
    Dưới 960px menu thành **ngăn kéo** mở bằng nút ☰ (lớp phủ navy mờ, Esc / bấm ngoài / đổi trang thì đóng).
  - **Số việc đang chờ trên menu** (gọi lại khi đổi trang, dùng các API đếm sẵn có): Đơn hàng (chủ: chờ xác nhận + đã xác nhận; NV bán hàng: chờ xác nhận;
    NV kho: đã xác nhận), Đổi trả (chủ: 3 bước; NV bán hàng: chờ duyệt + chờ hoàn tất; NV kho: chờ kiểm tra), Đối soát (chuyển khoản + COD),
    Đánh giá (≤ 3 sao chưa trả lời – trước 2026-11-20 là "chờ duyệt"), Tồn kho (biến thể sắp hết).
  - **Tổng quan**: lời chào "Xin chào, <tên>" + vai trò; "30 ngày gần nhất", "Đơn cần xử lý" rộng hết; các khối nhỏ (đổi trả, đánh giá, đối soát,
    tồn kho, email) xếp lưới 2 cột (`.tq-luoi`).
  - Kiểu dùng chung trong `.quan-tri` (trang khách không đổi): tiêu đề trang 28/500 navy; `.khung` bo 10 viền nhạt, tiêu đề mục 17/500 navy,
    `h3` trong khung có đường kẻ trên; **bảng**: đầu bảng nền trắng ánh bạc chữ 13/600, ô 12×14 canh giữa dọc, rê chuột sáng dòng, ô thao tác
    (`td.nhom-nut`) giữ là ô bảng, nút một hàng canh phải; ô nhập / chọn cao 40 bo 8; tab trạng thái dạng viên thuốc, đang chọn nền navy;
    **thẻ số liệu** nền trắng, vạch trái bạc (cam = cần xử lý, đỏ = nguy hiểm), số 24/500 navy; thẻ nổi bật ở Báo cáo nền navy chữ trắng;
    thanh lưu (`.thanh-luu`) dính đáy tràn hết bề ngang vùng nội dung.
  - Mới: biểu tượng `LuoiO`, `HoaDon`, `TienMat`, `ChaiNuocHoa`, `ThuMuc`, `NhanHieu`, `NhaKho`, `VeGiamGia`, `BinhLuan`, `HinhAnh`, `TaiLieu`,
    `NhomNguoi`, `BieuDo`, `CuaHang` trong `BieuTuong.jsx`. CSS: phần "UI-6" cuối `index.css` (`.qt-*`, `.tq-*`); `.menu-quan-tri` thêm vào nhóm
    "Dải navy"; đã bỏ CSS menu quản trị cũ.
  - Kiểm tra: `npm run build` qua. Chụp bằng **máy chủ giả** (phục vụ `dist` + dữ liệu mẫu, không ghi CSDL) qua Chrome DevTools (giả lập bề ngang thật):
    Tổng quan (chủ cửa hàng, NV kho), Sản phẩm, Thêm sản phẩm, Đơn hàng, Báo cáo ở 1440px; Báo cáo 900px; Tổng quan, Đơn hàng, Thêm sản phẩm,
    Báo cáo, menu ngăn kéo ở 390px – không trang nào tràn ngang. Trang chủ khách chụp lại: không đổi.
  **Quyết định UI-6:**
  - `dinhDangTien` dùng **khoảng trắng không ngắt** trước "₫" (cả trang khách): số tiền không còn bị rơi chữ "₫" xuống dòng.
  - Trang quản trị không có breadcrumb chung: thanh trên chỉ ghi tên mục; các trang chi tiết vẫn giữ `DuongDan` riêng như cũ.
  - Số trên menu chỉ đếm việc **đúng vai trò** người đang đăng nhập (giống ô cam ở trang Tổng quan), quá 99 hiện "99+".
