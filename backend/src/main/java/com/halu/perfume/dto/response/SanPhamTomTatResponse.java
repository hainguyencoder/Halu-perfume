package com.halu.perfume.dto.response;

import com.halu.perfume.model.entity.BienThe;
import com.halu.perfume.model.entity.HinhAnh;
import com.halu.perfume.model.entity.SanPham;
import com.halu.perfume.model.enums.GioiTinh;
import com.halu.perfume.model.enums.NongDo;

import java.util.Optional;

/**
 * Một ô sản phẩm trong danh sách: ảnh chính, giá "từ …" (biến thể rẻ nhất đang bán),
 * giaGoc là giá trước khuyến mãi của biến thể đó (null nếu không khuyến mãi).
 * (Lát 10) diemTrungBinh null = chưa có đánh giá.
 */
public record SanPhamTomTatResponse(
        Long id,
        String ten,
        String slug,
        String thuongHieu,
        String danhMuc,
        NongDo nongDo,
        GioiTinh gioiTinh,
        String nhomHuong,
        String anhChinh,
        Long giaThapNhat,
        Long giaGoc,
        boolean conHang,
        boolean dangBan,
        int soBienThe,
        Double diemTrungBinh,
        int soDanhGia
) {
    public static SanPhamTomTatResponse tu(SanPham sp) {
        Optional<BienThe> reNhat = sp.bienTheReNhat();
        return new SanPhamTomTatResponse(
                sp.getId(), sp.getTen(), sp.getSlug(),
                sp.getThuongHieu().getTen(), sp.getDanhMuc().getTen(),
                sp.getNongDo(), sp.getGioiTinh(), sp.getNhomHuong(),
                sp.anhChinh().map(HinhAnh::getUrl).orElse(null),
                reNhat.map(BienThe::giaHienTai).orElse(null),
                reNhat.filter(BienThe::dangKhuyenMai).map(BienThe::getGia).orElse(null),
                sp.conHang(), sp.isDangBan(), sp.getDanhSachBienThe().size(),
                sp.diemTrungBinh(), sp.getSoDanhGia());
    }
}
