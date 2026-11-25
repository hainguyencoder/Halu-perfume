package com.halu.perfume.dto.response;

import com.halu.perfume.model.entity.NguoiDung;
import com.halu.perfume.model.enums.VaiTro;

import java.time.LocalDateTime;

/** Thông tin tài khoản trả ra API (không có mật khẩu). */
public record NguoiDungResponse(
        Long id,
        String hoTen,
        String email,
        String soDienThoai,
        VaiTro vaiTro,
        boolean dangHoatDong,
        LocalDateTime ngayTao
) {
    public static NguoiDungResponse tu(NguoiDung nd) {
        return new NguoiDungResponse(nd.getId(), nd.getHoTen(), nd.getEmail(), nd.getSoDienThoai(),
                nd.getVaiTro(), nd.isDangHoatDong(), nd.getNgayTao());
    }
}
