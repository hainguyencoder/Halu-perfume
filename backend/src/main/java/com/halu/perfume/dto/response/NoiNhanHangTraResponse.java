package com.halu.perfume.dto.response;

/**
 * (Lát 9 nâng cấp 2026-11-20) Nơi khách gửi hàng trả về: người nhận, số điện thoại, địa chỉ cửa hàng
 * (cấu hình app.doi-tra.nhan-hang.*). daCauHinh = false khi thiếu một trong ba – web báo khách liên hệ cửa hàng.
 * Phí gửi về: khách chọn "người nhận trả cước", cửa hàng trả khi nhận kiện (không ghi vào hệ thống).
 */
public record NoiNhanHangTraResponse(
        boolean daCauHinh,
        String nguoiNhan,
        String soDienThoai,
        String diaChi
) {
}
