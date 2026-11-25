package com.halu.perfume.dto.response;

import com.halu.perfume.model.entity.PhieuNhap;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** Một dòng trong danh sách phiếu nhập. */
public record PhieuNhapTomTatResponse(
        Long id,
        String maPhieu,
        String nhaCungCap,
        String soChungTu,
        LocalDate ngayChungTu,
        int soDong,
        int tongSoLuong,
        String nguoiLap,
        LocalDateTime thoiGian
) {
    public static PhieuNhapTomTatResponse tu(PhieuNhap p) {
        return new PhieuNhapTomTatResponse(p.getId(), p.getMaPhieu(), p.getNhaCungCap(), p.getSoChungTu(),
                p.getNgayChungTu(), p.getSoDong(), p.getTongSoLuong(), p.getNguoiLap(), p.getThoiGian());
    }
}
