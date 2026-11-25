package com.halu.perfume.dto.response;

import com.halu.perfume.model.entity.BienThe;
import com.halu.perfume.model.entity.SanPham;
import com.halu.perfume.model.enums.GioiTinh;
import com.halu.perfume.model.enums.NongDo;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/** Chi tiết sản phẩm: trang khách chỉ có biến thể đang bán; trang quản trị có tất cả kèm số liệu kho. */
public record SanPhamChiTietResponse(
        Long id,
        String ten,
        String slug,
        String moTa,
        String khauHieu,
        NongDo nongDo,
        GioiTinh gioiTinh,
        String nhomHuong,
        String huongDau,
        String huongGiua,
        String huongCuoi,
        HoSoMuiHuongResponse hoSoMuiHuong,
        boolean dangBan,
        LocalDateTime ngayTao,
        DanhMucResponse danhMuc,
        ThuongHieuResponse thuongHieu,
        Long giaThapNhat,
        boolean conHang,
        List<BienTheResponse> bienThe,
        List<HinhAnhResponse> hinhAnh,
        Double diemTrungBinh,
        int soDanhGia
) {
    /** Biến thể xếp theo dung tích tăng dần (kể cả biến thể vừa thêm, chưa nạp lại từ CSDL). */
    private static final Comparator<BienThe> THEO_DUNG_TICH =
            Comparator.comparingInt(BienThe::getDungTichMl).thenComparing(BienThe::getId, Comparator.nullsLast(Long::compareTo));

    /**
     * Trang khách. (UI-3 nâng cấp 2026-11-24) Hàng chiết: ô nào của hồ sơ mùi hương / tầng nào của tháp hương còn trống thì
     * mượn của sản phẩm chai nguồn; ô đã nhập giữ nguyên. Gọi trong giao dịch vì chai nguồn nạp lười.
     */
    public static SanPhamChiTietResponse congKhai(SanPham sp) {
        List<BienTheResponse> bienThe = sp.getDanhSachBienThe().stream().filter(BienThe::isDangBan)
                .sorted(THEO_DUNG_TICH).map(BienTheResponse::congKhai).toList();
        SanPham nguon = sanPhamChaiNguon(sp);
        if (nguon == null) {
            return tao(sp, bienThe, HoSoMuiHuongResponse.tu(sp), sp.getHuongDau(), sp.getHuongGiua(), sp.getHuongCuoi());
        }
        return tao(sp, bienThe, HoSoMuiHuongResponse.gop(HoSoMuiHuongResponse.tu(sp), HoSoMuiHuongResponse.tu(nguon)),
                hoac(sp.getHuongDau(), nguon.getHuongDau()), hoac(sp.getHuongGiua(), nguon.getHuongGiua()),
                hoac(sp.getHuongCuoi(), nguon.getHuongCuoi()));
    }

    /** Trang quản trị: chỉ dữ liệu của chính sản phẩm (không mượn của chai nguồn) để form sửa đúng cái đã nhập. */
    public static SanPhamChiTietResponse quanTri(SanPham sp) {
        return tao(sp, sp.getDanhSachBienThe().stream()
                .sorted(THEO_DUNG_TICH).map(BienTheResponse::quanTri).toList(), HoSoMuiHuongResponse.tu(sp),
                sp.getHuongDau(), sp.getHuongGiua(), sp.getHuongCuoi());
    }

    /** Sản phẩm chứa chai nguồn của biến thể chiết đầu tiên (theo dung tích), khác chính nó; không phải hàng chiết → null. */
    static SanPham sanPhamChaiNguon(SanPham sp) {
        return sp.getDanhSachBienThe().stream().sorted(THEO_DUNG_TICH)
                .map(BienThe::getBienTheNguon).filter(Objects::nonNull).map(BienThe::getSanPham)
                .filter(n -> !Objects.equals(n.getId(), sp.getId()))
                .findFirst().orElse(null);
    }

    private static String hoac(String a, String b) {
        return a != null ? a : b;
    }

    private static SanPhamChiTietResponse tao(SanPham sp, List<BienTheResponse> bienThe, HoSoMuiHuongResponse hoSo,
                                              String huongDau, String huongGiua, String huongCuoi) {
        return new SanPhamChiTietResponse(
                sp.getId(), sp.getTen(), sp.getSlug(), sp.getMoTa(), sp.getKhauHieu(), sp.getNongDo(), sp.getGioiTinh(),
                sp.getNhomHuong(), huongDau, huongGiua, huongCuoi, hoSo, sp.isDangBan(), sp.getNgayTao(),
                DanhMucResponse.tu(sp.getDanhMuc()), ThuongHieuResponse.tu(sp.getThuongHieu()),
                sp.giaThapNhat(), sp.conHang(), bienThe,
                sp.getDanhSachHinhAnh().stream().map(HinhAnhResponse::tu).toList(),
                sp.diemTrungBinh(), sp.getSoDanhGia());
    }
}
