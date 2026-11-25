package com.halu.perfume.integration.payment;

import com.halu.perfume.dto.response.ChuyenKhoanResponse;
import com.halu.perfume.model.entity.ThanhToan;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * Tạo mã VietQR cho chuyển khoản (S7): không qua cổng thanh toán nào, chỉ là ảnh QR chứa
 * số tài khoản cửa hàng + số tiền + nội dung (= mã đơn). Ảnh do dịch vụ công khai img.vietqr.io vẽ.
 * Tài khoản đọc từ app.bank.bin (mã BIN ngân hàng, ví dụ 970436 = Vietcombank), app.bank.account-number,
 * app.bank.account-name, app.bank.name (tên ngân hàng để hiện, tùy chọn) trong application-local.properties.
 */
@Component
public class VietQR {

    private static final String MAU_ANH = "https://img.vietqr.io/image/%s-%s-compact2.png?amount=%d&addInfo=%s&accountName=%s";

    @Value("${app.bank.bin:}")
    private String maNganHang;

    @Value("${app.bank.account-number:}")
    private String soTaiKhoan;

    @Value("${app.bank.account-name:}")
    private String chuTaiKhoan;

    @Value("${app.bank.name:}")
    private String tenNganHang;

    public boolean daCauHinh() {
        return !maNganHang.isBlank() && !soTaiKhoan.isBlank();
    }

    public ChuyenKhoanResponse taoThongTin(ThanhToan tt) {
        long soTien = tt.getSoTien();
        String noiDung = tt.getNoiDungCK();
        if (!daCauHinh()) {
            return new ChuyenKhoanResponse(false, null, null, null, soTien, noiDung, null, tt.getHanThanhToan());
        }
        String qr = MAU_ANH.formatted(maNganHang.trim(), soTaiKhoan.trim(), soTien, ma(noiDung), ma(chuTaiKhoan.trim()));
        String nganHang = tenNganHang.isBlank() ? "Mã ngân hàng " + maNganHang.trim() : tenNganHang.trim();
        return new ChuyenKhoanResponse(true, nganHang, soTaiKhoan.trim(), chuTaiKhoan.trim(), soTien, noiDung, qr,
                tt.getHanThanhToan());
    }

    private static String ma(String s) {
        return URLEncoder.encode(s == null ? "" : s, StandardCharsets.UTF_8).replace("+", "%20");
    }
}
