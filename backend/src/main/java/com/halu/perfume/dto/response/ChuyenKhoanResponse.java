package com.halu.perfume.dto.response;

import java.time.LocalDateTime;

/**
 * Thông tin để khách tự chuyển khoản (S7, nhánh chuyển khoản QR).
 * qrUrl: ảnh VietQR đã điền sẵn số tài khoản, số tiền, nội dung = mã đơn; khách quét bằng app ngân hàng.
 * daCauHinh = false khi cửa hàng chưa khai báo tài khoản (app.bank.* trong application-local.properties):
 * khi đó không có QR, khách liên hệ cửa hàng.
 */
public record ChuyenKhoanResponse(
        boolean daCauHinh,
        String nganHang,
        String soTaiKhoan,
        String chuTaiKhoan,
        long soTien,
        String noiDung,
        String qrUrl,
        LocalDateTime hanThanhToan
) {
}
