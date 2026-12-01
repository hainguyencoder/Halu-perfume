package com.halu.perfume.dto.response;

import com.halu.perfume.model.entity.BienThe;
import com.halu.perfume.model.entity.HinhAnh;
import com.halu.perfume.model.entity.SanPham;
import com.halu.perfume.model.enums.GioiTinh;
import com.halu.perfume.model.enums.NongDo;

import java.util.Comparator;
import java.util.Optional;

/**
 * Một ô sản phẩm trong danh sách: ảnh chính, giá "từ …" (biến thể rẻ nhất đang bán),
 * giaGoc là giá trước khuyến mãi của biến thể đó (null nếu không khuyến mãi).
 * (Lát 10) diemTrungBinh null = chưa có đánh giá.
 * (Lát 2 nâng cấp 2026-11-26) dungTichNho / giaDungTichNho, dungTichLon / giaDungTichLon: dung tích nhỏ nhất và lớn nhất
 * đang bán kèm giá hiện tại – gợi ý ở ô tìm kiếm hiện "giá dung tích nhỏ – giá dung tích lớn"; null nếu không còn dung tích đang bán.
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
        int soDanhGia,
        Integer dungTichNho,
        Long giaDungTichNho,
        Integer dungTichLon,
        Long giaDungTichLon
) {
    public static SanPhamTomTatResponse tu(SanPham sp) {
        Optional<BienThe> reNhat = sp.bienTheReNhat();
        Comparator<BienThe> theoDungTich = Comparator.comparingInt(BienThe::getDungTichMl);
        Optional<BienThe> nhoNhat = sp.getDanhSachBienThe().stream().filter(BienThe::isDangBan).min(theoDungTich);
        Optional<BienThe> lonNhat = sp.getDanhSachBienThe().stream().filter(BienThe::isDangBan).max(theoDungTich);
        return new SanPhamTomTatResponse(
                sp.getId(), sp.getTen(), sp.getSlug(),
                sp.getThuongHieu().getTen(), sp.getDanhMuc().getTen(),
                sp.getNongDo(), sp.getGioiTinh(), sp.getNhomHuong(),
                sp.anhChinh().map(HinhAnh::getUrl).orElse(null),
                reNhat.map(BienThe::giaHienTai).orElse(null),
                reNhat.filter(BienThe::dangKhuyenMai).map(BienThe::getGia).orElse(null),
                sp.conHang(), sp.isDangBan(), sp.getDanhSachBienThe().size(),
                sp.diemTrungBinh(), sp.getSoDanhGia(),
                nhoNhat.map(BienThe::getDungTichMl).orElse(null), nhoNhat.map(BienThe::giaHienTai).orElse(null),
                lonNhat.map(BienThe::getDungTichMl).orElse(null), lonNhat.map(BienThe::giaHienTai).orElse(null));
    }
}
