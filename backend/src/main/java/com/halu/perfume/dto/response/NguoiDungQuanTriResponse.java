package com.halu.perfume.dto.response;

import com.halu.perfume.model.entity.NguoiDung;
import com.halu.perfume.model.enums.VaiTro;

import java.time.LocalDateTime;

/** Lát 11 – một dòng ở trang Người dùng (UC14). laToi = tài khoản của chính người đang xem. */
public record NguoiDungQuanTriResponse(
        Long id,
        String hoTen,
        String email,
        String soDienThoai,
        VaiTro vaiTro,
        boolean dangHoatDong,
        LocalDateTime ngayTao,
        long soDon,
        boolean laToi
) {
    public static NguoiDungQuanTriResponse tu(NguoiDung nd, long soDon, Long nguoiXemId) {
        return new NguoiDungQuanTriResponse(nd.getId(), nd.getHoTen(), nd.getEmail(), nd.getSoDienThoai(), nd.getVaiTro(),
                nd.isDangHoatDong(), nd.getNgayTao(), soDon, nd.getId().equals(nguoiXemId));
    }
}
