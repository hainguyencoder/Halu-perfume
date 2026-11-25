package com.halu.perfume.dto.response;

import com.halu.perfume.model.entity.DiaChi;

/** Một địa chỉ trong sổ địa chỉ; chuoiDayDu là địa chỉ ghép sẵn để hiện. */
public record DiaChiResponse(
        Long id,
        String nguoiNhan,
        String soDienThoai,
        String tinhThanh,
        String phuongXa,
        String diaChiChiTiet,
        boolean macDinh,
        String chuoiDayDu
) {
    public static DiaChiResponse tu(DiaChi dc) {
        return new DiaChiResponse(dc.getId(), dc.getNguoiNhan(), dc.getSoDienThoai(), dc.getTinhThanh(),
                dc.getPhuongXa(), dc.getDiaChiChiTiet(), dc.isMacDinh(), dc.chuoiDayDu());
    }
}
