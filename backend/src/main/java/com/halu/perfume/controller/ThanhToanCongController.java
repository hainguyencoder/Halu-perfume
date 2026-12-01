package com.halu.perfume.controller;

import com.halu.perfume.service.ThanhToanOnlineService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Lát 12 – IPN: cổng thanh toán gọi thẳng vào máy chủ báo kết quả (S8, "máy chủ gọi máy chủ"), công khai, không token.
 * An toàn nhờ kiểm chữ ký bằng khóa bí mật của cửa hàng. Chạy localhost thì cần ngrok; IPN URL khai một lần ở trang quản lý merchant VNPay
 * (https://<tên miền ngrok>/api/thanh-toan/vnpay/ipn).
 */
@Slf4j
@RestController
@RequestMapping("/api/thanh-toan")
@RequiredArgsConstructor
public class ThanhToanCongController {

    private final ThanhToanOnlineService thanhToanOnline;

    /** VNPay gọi GET kèm tham số vnp_*; luôn trả JSON {RspCode, Message} để VNPay biết đã nhận. */
    @GetMapping("/vnpay/ipn")
    public Map<String, String> ipnVnPay(@RequestParam Map<String, String> thamSo) {
        try {
            return thanhToanOnline.ipnVnPay(thamSo);
        } catch (RuntimeException e) {
            log.error("Lỗi xử lý IPN VNPay {}", thamSo.get("vnp_TxnRef"), e);
            return Map.of("RspCode", "99", "Message", "Unknown error");
        }
    }
}
