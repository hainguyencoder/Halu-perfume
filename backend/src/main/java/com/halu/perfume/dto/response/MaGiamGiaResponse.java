package com.halu.perfume.dto.response;

import com.halu.perfume.model.entity.MaGiamGia;
import com.halu.perfume.model.enums.LoaiGiam;
import com.halu.perfume.service.DinhDangTien;

import java.time.LocalDate;

/**
 * Mã giảm giá ở trang quản trị. tinhTrang tính theo ngày hôm nay và số lượt; moTa là câu mô tả cho khách,
 * ví dụ "Giảm 10% (tối đa 100.000 ₫) cho đơn từ 500.000 ₫".
 */
public record MaGiamGiaResponse(
        Long id,
        String ma,
        LoaiGiam loai,
        long giaTri,
        long giamToiDa,
        long donToiThieu,
        LocalDate ngayBatDau,
        LocalDate ngayHetHan,
        int soLuot,
        int daDung,
        TinhTrang tinhTrang,
        String moTa,
        boolean congKhai
) {
    public enum TinhTrang {
        CHUA_BAT_DAU,
        DANG_AP_DUNG,
        HET_LUOT,
        HET_HAN
    }

    public static MaGiamGiaResponse tu(MaGiamGia m, LocalDate homNay) {
        TinhTrang tt;
        if (m.daHetHan(homNay)) {
            tt = TinhTrang.HET_HAN;
        } else if (m.hetLuot()) {
            tt = TinhTrang.HET_LUOT;
        } else if (m.chuaBatDau(homNay)) {
            tt = TinhTrang.CHUA_BAT_DAU;
        } else {
            tt = TinhTrang.DANG_AP_DUNG;
        }
        return new MaGiamGiaResponse(m.getId(), m.getMa(), m.getLoai(), m.getGiaTri(), m.getGiamToiDa(),
                m.getDonToiThieu(), m.getNgayBatDau(), m.getNgayHetHan(), m.getSoLuot(), m.getDaDung(), tt, moTa(m), m.isCongKhai());
    }

    public static String moTa(MaGiamGia m) {
        StringBuilder s = new StringBuilder("Giảm ");
        if (m.getLoai() == LoaiGiam.PHAN_TRAM) {
            s.append(m.getGiaTri()).append('%');
            if (m.getGiamToiDa() > 0) {
                s.append(" (tối đa ").append(DinhDangTien.tu(m.getGiamToiDa())).append(')');
            }
        } else {
            s.append(DinhDangTien.tu(m.getGiaTri()));
        }
        if (m.getDonToiThieu() > 0) {
            s.append(" cho đơn từ ").append(DinhDangTien.tu(m.getDonToiThieu()));
        }
        return s.toString();
    }
}
