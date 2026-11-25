package com.halu.perfume.dto.response;

import com.halu.perfume.model.entity.HoSoMuiHuong;
import com.halu.perfume.model.entity.SanPham;

import java.util.List;

/**
 * (UI-3 nâng cấp 2026-11-24) Hồ sơ mùi hương kiểu Fragrantica ở trang chi tiết.
 * null khi sản phẩm chưa có mùi hương chính và chưa nhập ô nào.
 */
public record HoSoMuiHuongResponse(
        List<MuiHuong> muiHuongChinh,
        Integer muaDong,
        Integer muaXuan,
        Integer muaHe,
        Integer muaThu,
        Integer banNgay,
        Integer banDem,
        Integer luuHuongGio,
        Double toaHuongMet
) {
    public record MuiHuong(String ten, int doManh) {
    }

    public static HoSoMuiHuongResponse tu(SanPham sp) {
        HoSoMuiHuong h = sp.getHoSoMuiHuong();
        List<MuiHuong> mui = sp.getMuiHuongChinh().stream().map(m -> new MuiHuong(m.getTen(), m.getDoManh())).toList();
        if (h == null && mui.isEmpty()) {
            return null;
        }
        if (h == null) {
            return new HoSoMuiHuongResponse(mui, null, null, null, null, null, null, null, null);
        }
        return new HoSoMuiHuongResponse(mui, h.getMuaDong(), h.getMuaXuan(), h.getMuaHe(),
                h.getMuaThu(), h.getBanNgay(), h.getBanDem(), h.getLuuHuongGio(), h.getToaHuongMet());
    }

    /** Ô nào của hồ sơ riêng còn trống (danh sách mùi rỗng, số null) thì lấy ô đó của hồ sơ dự phòng (chai nguồn của hàng chiết). */
    public static HoSoMuiHuongResponse gop(HoSoMuiHuongResponse rieng, HoSoMuiHuongResponse duPhong) {
        if (rieng == null || duPhong == null) {
            return rieng != null ? rieng : duPhong;
        }
        return new HoSoMuiHuongResponse(
                rieng.muiHuongChinh().isEmpty() ? duPhong.muiHuongChinh() : rieng.muiHuongChinh(),
                hoac(rieng.muaDong(), duPhong.muaDong()), hoac(rieng.muaXuan(), duPhong.muaXuan()),
                hoac(rieng.muaHe(), duPhong.muaHe()), hoac(rieng.muaThu(), duPhong.muaThu()),
                hoac(rieng.banNgay(), duPhong.banNgay()), hoac(rieng.banDem(), duPhong.banDem()),
                hoac(rieng.luuHuongGio(), duPhong.luuHuongGio()), hoac(rieng.toaHuongMet(), duPhong.toaHuongMet()));
    }

    private static <T> T hoac(T a, T b) {
        return a != null ? a : b;
    }
}
