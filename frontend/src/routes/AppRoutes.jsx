import { Routes, Route } from 'react-router-dom'
import KhachHangLayout from '../layouts/KhachHangLayout.jsx'
import QuanTriLayout from '../layouts/QuanTriLayout.jsx'
import YeuCauDangNhap from '../components/YeuCauDangNhap.jsx'
import { VAI_TRO_NHAN_VIEN } from '../store/AuthContext.jsx'
import TrangChu from '../pages/khach-hang/TrangChu.jsx'
import DangNhap from '../pages/khach-hang/DangNhap.jsx'
import DangKy from '../pages/khach-hang/DangKy.jsx'
import QuenMatKhau from '../pages/khach-hang/QuenMatKhau.jsx'
import DatLaiMatKhau from '../pages/khach-hang/DatLaiMatKhau.jsx'
import TaiKhoan from '../pages/khach-hang/TaiKhoan.jsx'
import DanhSachSanPham from '../pages/khach-hang/DanhSachSanPham.jsx'
import ChiTietSanPham from '../pages/khach-hang/ChiTietSanPham.jsx'
import GioHang from '../pages/khach-hang/GioHang.jsx'
import YeuThich from '../pages/khach-hang/YeuThich.jsx'
import SoDiaChi from '../pages/khach-hang/SoDiaChi.jsx'
import DatHang from '../pages/khach-hang/DatHang.jsx'
import ChiTietDonHang from '../pages/khach-hang/ChiTietDonHang.jsx'
import KetQuaThanhToan from '../pages/khach-hang/KetQuaThanhToan.jsx'
import DonHangCuaToi from '../pages/khach-hang/DonHangCuaToi.jsx'
import GuiDoiTra from '../pages/khach-hang/GuiDoiTra.jsx'
import DoiTraCuaToi from '../pages/khach-hang/DoiTraCuaToi.jsx'
import ChiTietDoiTra from '../pages/khach-hang/ChiTietDoiTra.jsx'
import GoiYMuiHuong from '../pages/khach-hang/GoiYMuiHuong.jsx'
import TinTuc from '../pages/khach-hang/TinTuc.jsx'
import DocBaiViet from '../pages/khach-hang/DocBaiViet.jsx'
import HoiDap from '../pages/khach-hang/HoiDap.jsx'
import GioiThieu from '../pages/khach-hang/GioiThieu.jsx'
import DichVu from '../pages/khach-hang/DichVu.jsx'
import QuanLyMaGiamGia from '../pages/quan-tri/QuanLyMaGiamGia.jsx'
import TongQuan from '../pages/quan-tri/TongQuan.jsx'
import QuanLySanPham from '../pages/quan-tri/QuanLySanPham.jsx'
import SuaSanPham from '../pages/quan-tri/SuaSanPham.jsx'
import QuanLyDanhMuc from '../pages/quan-tri/QuanLyDanhMuc.jsx'
import QuanLyThuongHieu from '../pages/quan-tri/QuanLyThuongHieu.jsx'
import QuanLyTonKho from '../pages/quan-tri/QuanLyTonKho.jsx'
import LichSuKho from '../pages/quan-tri/LichSuKho.jsx'
import DanhSachPhieuNhap from '../pages/quan-tri/DanhSachPhieuNhap.jsx'
import LapPhieuNhap from '../pages/quan-tri/LapPhieuNhap.jsx'
import ChiTietPhieuNhap from '../pages/quan-tri/ChiTietPhieuNhap.jsx'
import QuanLyDonHang from '../pages/quan-tri/QuanLyDonHang.jsx'
import ChiTietDonQuanTri from '../pages/quan-tri/ChiTietDonQuanTri.jsx'
import TaoDonTaiQuay from '../pages/quan-tri/TaoDonTaiQuay.jsx'
import DoiSoat from '../pages/quan-tri/DoiSoat.jsx'
import QuanLyDoiTra from '../pages/quan-tri/QuanLyDoiTra.jsx'
import ChiTietDoiTraQuanTri from '../pages/quan-tri/ChiTietDoiTraQuanTri.jsx'
import QuanLyDanhGia from '../pages/quan-tri/QuanLyDanhGia.jsx'
import QuanLyBanner from '../pages/quan-tri/QuanLyBanner.jsx'
import QuanLyBaiViet from '../pages/quan-tri/QuanLyBaiViet.jsx'
import SuaBaiViet from '../pages/quan-tri/SuaBaiViet.jsx'
import QuanLyNguoiDung from '../pages/quan-tri/QuanLyNguoiDung.jsx'
import ChiTietNguoiDung from '../pages/quan-tri/ChiTietNguoiDung.jsx'
import BaoCao from '../pages/quan-tri/BaoCao.jsx'

// Khai báo đường dẫn: phần khách hàng ở "/", phần quản trị ở "/quan-tri"
export default function AppRoutes() {
  return (
    <Routes>
      <Route element={<KhachHangLayout />}>
        <Route path="/" element={<TrangChu />} />
        <Route path="/san-pham" element={<DanhSachSanPham />} />
        <Route path="/san-pham/:slug" element={<ChiTietSanPham />} />
        {/* UC02, UC15 (lát 10): gợi ý mùi hương, tin tức, trang chính sách / giới thiệu, hỏi đáp */}
        <Route path="/goi-y" element={<GoiYMuiHuong />} />
        <Route path="/tin-tuc" element={<TinTuc />} />
        <Route path="/bai-viet/:slug" element={<DocBaiViet />} />
        <Route path="/hoi-dap" element={<HoiDap />} />
        {/* UI-0 / UI-4: "Giới thiệu", "Dịch vụ" = bài viết slug cố định (loại GIOI_THIEU), bố cục riêng; chưa có bài thì dùng nội dung mặc định */}
        <Route path="/gioi-thieu" element={<GioiThieu />} />
        <Route path="/dich-vu" element={<DichVu />} />
        <Route path="/dang-nhap" element={<DangNhap />} />
        <Route path="/dang-ky" element={<DangKy />} />
        {/* UC09: quên mật khẩu, mở link trong email để đặt mật khẩu mới */}
        <Route path="/quen-mat-khau" element={<QuenMatKhau />} />
        <Route path="/dat-lai-mat-khau" element={<DatLaiMatKhau />} />
        {/* Khách vãng lai cũng xem được (giỏ tạm trên trình duyệt) */}
        <Route path="/gio-hang" element={<GioHang />} />
        {/* Cần đăng nhập, mọi vai trò */}
        <Route element={<YeuCauDangNhap />}>
          <Route path="/tai-khoan" element={<TaiKhoan />} />
          <Route path="/yeu-thich" element={<YeuThich />} />
          <Route path="/tai-khoan/dia-chi" element={<SoDiaChi />} />
          <Route path="/dat-hang" element={<DatHang />} />
          <Route path="/don-hang" element={<DonHangCuaToi />} />
          <Route path="/don-hang/:maDon" element={<ChiTietDonHang />} />
          {/* UC11 (lát 12): VNPay / MoMo đưa khách về đây sau khi thanh toán */}
          <Route path="/thanh-toan/ket-qua" element={<KetQuaThanhToan />} />
          {/* UC06 (lát 9): đổi trả */}
          <Route path="/don-hang/:maDon/doi-tra" element={<GuiDoiTra />} />
          <Route path="/doi-tra" element={<DoiTraCuaToi />} />
          <Route path="/doi-tra/:id" element={<ChiTietDoiTra />} />
        </Route>
      </Route>

      {/* Chỉ nhân viên và chủ cửa hàng */}
      <Route element={<YeuCauDangNhap danhSachVaiTro={VAI_TRO_NHAN_VIEN} />}>
        <Route path="/quan-tri" element={<QuanTriLayout />}>
          <Route index element={<TongQuan />} />
          {/* UC17, UC22: mọi nhân viên xem đơn; nút xử lý theo vai trò do backend quyết định */}
          <Route path="don-hang" element={<QuanLyDonHang />} />
          <Route path="don-hang/:id" element={<ChiTietDonQuanTri />} />
          {/* UC20 (lát 9): mọi nhân viên xem; duyệt / hoàn tất NV bán hàng, kiểm tra hàng NV kho (backend quyết định nút) */}
          <Route path="doi-tra" element={<QuanLyDoiTra />} />
          <Route path="doi-tra/:id" element={<ChiTietDoiTraQuanTri />} />
          {/* UC18, UC19: NV bán hàng và chủ cửa hàng */}
          <Route element={<YeuCauDangNhap danhSachVaiTro={['CHU_CUA_HANG', 'NV_BAN_HANG']} />}>
            <Route path="don-hang/moi" element={<TaoDonTaiQuay />} />
            {/* UC19 */}
            <Route path="doi-soat" element={<DoiSoat />} />
          </Route>
          {/* UC12: chỉ chủ cửa hàng */}
          <Route element={<YeuCauDangNhap danhSachVaiTro={['CHU_CUA_HANG']} />}>
            <Route path="san-pham" element={<QuanLySanPham />} />
            <Route path="san-pham/moi" element={<SuaSanPham />} />
            <Route path="san-pham/:id" element={<SuaSanPham />} />
            <Route path="danh-muc" element={<QuanLyDanhMuc />} />
            <Route path="thuong-hieu" element={<QuanLyThuongHieu />} />
            {/* UC13 */}
            <Route path="ma-giam-gia" element={<QuanLyMaGiamGia />} />
            {/* UC15 (lát 10): duyệt đánh giá, banner, bài viết */}
            <Route path="danh-gia" element={<QuanLyDanhGia />} />
            <Route path="banner" element={<QuanLyBanner />} />
            <Route path="bai-viet" element={<QuanLyBaiViet />} />
            <Route path="bai-viet/moi" element={<SuaBaiViet />} />
            <Route path="bai-viet/:id" element={<SuaBaiViet />} />
            {/* UC14, UC16 (lát 11): người dùng, phân quyền, báo cáo */}
            <Route path="nguoi-dung" element={<QuanLyNguoiDung />} />
            <Route path="nguoi-dung/:id" element={<ChiTietNguoiDung />} />
            <Route path="bao-cao" element={<BaoCao />} />
          </Route>
          {/* UC21: NV kho và chủ cửa hàng */}
          <Route element={<YeuCauDangNhap danhSachVaiTro={['CHU_CUA_HANG', 'NV_KHO']} />}>
            <Route path="kho" element={<QuanLyTonKho />} />
            <Route path="kho/lich-su" element={<LichSuKho />} />
            {/* S19c: phiếu nhập kho theo chứng từ NCC */}
            <Route path="kho/phieu-nhap" element={<DanhSachPhieuNhap />} />
            <Route path="kho/phieu-nhap/moi" element={<LapPhieuNhap />} />
            <Route path="kho/phieu-nhap/:maPhieu" element={<ChiTietPhieuNhap />} />
          </Route>
        </Route>
      </Route>
    </Routes>
  )
}
