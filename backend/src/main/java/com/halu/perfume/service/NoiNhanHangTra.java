package com.halu.perfume.service;

import com.halu.perfume.dto.response.NoiNhanHangTraResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * (Lát 9 nâng cấp 2026-11-20) Nơi nhận hàng khách gửi trả, đọc từ application-local.properties
 * (app.doi-tra.nhan-hang.nguoi-nhan / so-dien-thoai / dia-chi; tên và SĐT là thông tin cá nhân nên không để trong git).
 * Dùng cho email duyệt đổi trả và trang đổi trả của khách.
 */
@Component
public class NoiNhanHangTra {

    private final NoiNhanHangTraResponse thongTin;

    public NoiNhanHangTra(@Value("${app.doi-tra.nhan-hang.nguoi-nhan:}") String nguoiNhan,
                          @Value("${app.doi-tra.nhan-hang.so-dien-thoai:}") String soDienThoai,
                          @Value("${app.doi-tra.nhan-hang.dia-chi:}") String diaChi) {
        String ten = nguoiNhan.trim();
        String sdt = soDienThoai.trim();
        String dc = diaChi.trim();
        boolean du = !ten.isEmpty() && !sdt.isEmpty() && !dc.isEmpty();
        this.thongTin = new NoiNhanHangTraResponse(du, du ? ten : null, du ? sdt : null, du ? dc : null);
    }

    public NoiNhanHangTraResponse thongTin() {
        return thongTin;
    }
}
