package com.halu.perfume.dto.response;

import com.halu.perfume.model.enums.TrangThaiDon;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Lát 11 – báo cáo thống kê (UC16, S15) cho một kỳ [tuNgay, denNgay] (tính cả 2 ngày).
 * <ul>
 *   <li>Tiền: chỉ tính tiền đã về thật (đã thanh toán / đã đối soát), theo ngày nhận tiền; trừ tiền hoàn theo ngày hoàn.
 *       doanhThu = tienNhan − tienHoan. kyTruoc = kỳ dài bằng ngay trước đó, để so sánh.</li>
 *   <li>bieuDo: mỗi ngày (theo = NGAY) hoặc mỗi tháng (theo = THANG, kỳ dài hơn 62 ngày); moc = "yyyy-MM-dd" / "yyyy-MM".</li>
 *   <li>donHang: đơn đặt trong kỳ, theo trạng thái hiện tại.</li>
 *   <li>sanPhamBanChay: hàng của đơn đặt trong kỳ đã tới tay khách, trừ chai đã trả lại; tối đa 10 sản phẩm.</li>
 *   <li>tonKho, choThuHo: số hiện tại (không theo kỳ).</li>
 *   <li>chiPhi (lát 11 nâng cấp 2026-11-26): chi phí cửa hàng tự chịu trong kỳ, tính riêng – không trừ vào doanh thu thực.</li>
 * </ul>
 */
public record BaoCaoResponse(
        LocalDate tuNgay,
        LocalDate denNgay,
        String theo,
        Tien tien,
        Tien kyTruoc,
        List<Diem> bieuDo,
        List<Nhom> theoKenh,
        List<Nhom> theoPhuongThuc,
        DonHang donHang,
        List<SanPhamBanChay> sanPhamBanChay,
        Khach khachHang,
        TonKho tonKho,
        ChoThuHo choThuHo,
        ChiPhi chiPhi
) {
    /** soDonCoTien = số đơn có tiền về trong kỳ; giaTriTrungBinh = tienNhan / soDonCoTien. */
    public record Tien(LocalDate tuNgay, LocalDate denNgay, long tienNhan, long tienHoan, long doanhThu,
                       long soDonCoTien, long giaTriTrungBinh, long soDonDat) {
    }

    public record Diem(String moc, long tienNhan, long tienHoan, long doanhThu, long soDon) {
    }

    /** ma = KenhBan hoặc PhuongThuc; soDon = số đơn có tiền về trong kỳ. */
    public record Nhom(String ma, long soDon, long tienNhan, long tienHoan, long doanhThu) {
    }

    /** soDonDangXuLy = chưa giao xong (chờ xác nhận … đang giao); soDonThanhCong = đã giao / hoàn tất. */
    public record DonHang(long soDonDat, long soDonThanhCong, long soDonDangXuLy, long soDonHuy,
                          Map<TrangThaiDon, Long> theoTrangThai) {
    }

    /**
     * Chai giữ lại (bán − trả): doanhSoNiemYet = theo giá bán lúc đặt; giamGia = phần mã giảm giá chia cho sản phẩm;
     * doanhSoThuc = niêm yết − giảm giá (tiền thật khách trả cho sản phẩm này, chưa tính phí giao hàng).
     */
    public record SanPhamBanChay(Long sanPhamId, String ten, String slug, String thuongHieu, String anh, boolean dangBan,
                                 long soLuongBan, long soLuongTra, long soLuongThuc,
                                 long doanhSoNiemYet, long giamGia, long doanhSoThuc) {
    }

    /** khachMoi = tài khoản khách đăng ký trong kỳ; khachMua = tài khoản khác nhau có đơn (chưa hủy) đặt trong kỳ. */
    public record Khach(long khachMoi, long khachMua) {
    }

    /** giaTriTon = Σ tồn thực × giá niêm yết. */
    public record TonKho(int nguongCanhBao, long soBienTheDangBan, long soSapHet, long soHetHang,
                         long tongChai, long dangGiu, long giaTriTon) {
    }

    /** COD shipper / quầy đã thu nhưng chưa đối soát: chưa tính vào doanh thu. */
    public record ChoThuHo(long soDon, long soTien) {
    }

    /**
     * Chi phí cửa hàng tự chịu (chủ cửa hàng trả trực tiếp, không trừ vào doanh thu thực), tong = cộng 3 khoản:
     * hangHong = chai hỏng trong hàng khách trả (theo giá bán trên đơn, ngày kho kiểm tra);
     * shipHoanVe = phí ship kiện hàng khách gửi trả (kho nhập lúc kiểm tra; soChuaNhap = yêu cầu chưa nhập phí);
     * shipMienPhi = phí ship thật trả đơn vị vận chuyển cho đơn khách được miễn phí giao (ngày tạo vận đơn).
     */
    public record ChiPhi(long tong, HangHong hangHong, ShipHoanVe shipHoanVe, ShipMienPhi shipMienPhi) {
    }

    public record HangHong(long soChai, long tien) {
    }

    public record ShipHoanVe(long soKien, long tien, long soChuaNhap) {
    }

    public record ShipMienPhi(long soDon, long tien) {
    }
}
