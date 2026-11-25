package com.halu.perfume.dto.response;

import com.halu.perfume.model.entity.NguoiDung;

import java.util.List;

/** Tài khoản khách tìm được khi nhân viên tạo đơn tại quầy (UC18), kèm sổ địa chỉ để chọn nhanh. */
public record KhachHangResponse(
        Long id,
        String hoTen,
        String email,
        String soDienThoai,
        List<DiaChiResponse> diaChi
) {
    public static KhachHangResponse tu(NguoiDung nd, List<DiaChiResponse> diaChi) {
        return new KhachHangResponse(nd.getId(), nd.getHoTen(), nd.getEmail(), nd.getSoDienThoai(), diaChi);
    }
}
