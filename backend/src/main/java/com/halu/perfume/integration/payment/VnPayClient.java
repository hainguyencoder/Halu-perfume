package com.halu.perfume.integration.payment;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Map;
import java.util.StringJoiner;
import java.util.TreeMap;

/**
 * Lát 12 – cổng VNPay (bản 2.1.0, sơ đồ S8, S18):
 * <ul>
 *   <li>taoLink: dựng link trang thanh toán (ký HMAC-SHA512), khách được chuyển sang VNPay;</li>
 *   <li>chuKyHopLe / docKetQua: kiểm chữ ký và đọc kết quả IPN (VNPay gọi GET vào /api/thanh-toan/vnpay/ipn);</li>
 * </ul>
 * (Bỏ 2026-12-02: tra cứu giao dịch (querydr) và hoàn tiền (refund) qua API merchant_webapi – ở môi trường SANDBOX
 * API này luôn lỗi: querydr trả 99 "Unexpected error" với mọi yêu cầu, refund trả HTTP 500; không thử được trên máy cá nhân.)
 * Khóa đọc từ app.vnpay.* (application-local.properties). Địa chỉ IPN khai báo ở trang quản lý merchant của VNPay
 * (không gửi kèm link): https://&lt;tên miền ngrok&gt;/api/thanh-toan/vnpay/ipn.
 * Thời gian theo giờ Việt Nam (GMT+7, máy chủ chạy múi giờ Asia/Ho_Chi_Minh).
 */
@Slf4j
@Component
public class VnPayClient {

    public static final DateTimeFormatter NGAY_GIO = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final String PHIEN_BAN = "2.1.0";

    @Value("${app.vnpay.tmn-code:}")
    private String tmnCode;

    @Value("${app.vnpay.hash-secret:}")
    private String hashSecret;

    @Value("${app.vnpay.pay-url:https://sandbox.vnpayment.vn/paymentv2/vpcpay.html}")
    private String payUrl;

    @Value("${app.vnpay.return-url:}")
    private String returnUrl;

    public boolean daCauHinh() {
        return !tmnCode.isBlank() && !hashSecret.isBlank() && !returnUrl.isBlank();
    }

    /**
     * @param maThamChieu vnp_TxnRef – mỗi lần tạo link một mã mới (VNPay không nhận mã trùng)
     * @param taoLuc      vnp_CreateDate, cũng là "ngày giao dịch" khi tra cứu / hoàn tiền
     * @param hetHan      vnp_ExpireDate = hạn thanh toán của đơn: quá hạn VNPay không cho trả nữa
     */
    public String taoLink(String maThamChieu, long soTien, String moTa, String ipKhach,
                          LocalDateTime taoLuc, LocalDateTime hetHan) {
        Map<String, String> p = new TreeMap<>();
        p.put("vnp_Version", PHIEN_BAN);
        p.put("vnp_Command", "pay");
        p.put("vnp_TmnCode", tmnCode.trim());
        p.put("vnp_Amount", String.valueOf(soTien * 100));
        p.put("vnp_CurrCode", "VND");
        p.put("vnp_TxnRef", maThamChieu);
        p.put("vnp_OrderInfo", moTa);
        p.put("vnp_OrderType", "other");
        p.put("vnp_Locale", "vn");
        p.put("vnp_ReturnUrl", returnUrl.trim());
        p.put("vnp_IpAddr", ipKhach == null || ipKhach.isBlank() ? "127.0.0.1" : ipKhach);
        p.put("vnp_CreateDate", taoLuc.format(NGAY_GIO));
        if (hetHan != null) {
            p.put("vnp_ExpireDate", hetHan.format(NGAY_GIO));
        }
        String duLieu = maHoa(p);
        return payUrl.trim() + "?" + duLieu + "&vnp_SecureHash=" + CongChung.hmac("HmacSHA512", hashSecret.trim(), duLieu);
    }

    /** Chữ ký IPN / Return URL: mọi tham số vnp_* (trừ chính chữ ký), sắp theo tên, mã hóa như lúc tạo link. */
    public boolean chuKyHopLe(Map<String, String> thamSo) {
        if (!daCauHinh()) {
            return false;
        }
        Map<String, String> p = new TreeMap<>();
        thamSo.forEach((k, v) -> {
            if (k.startsWith("vnp_") && !k.equals("vnp_SecureHash") && !k.equals("vnp_SecureHashType")) {
                p.put(k, v);
            }
        });
        String tinh = CongChung.hmac("HmacSHA512", hashSecret.trim(), maHoa(p));
        return CongChung.khop(tinh, thamSo.get("vnp_SecureHash"));
    }

    /** Đọc kết quả từ tham số IPN (đã kiểm chữ ký). */
    public KetQuaCong docKetQua(Map<String, String> p) {
        String ma = p.getOrDefault("vnp_ResponseCode", "");
        boolean ok = "00".equals(ma) && "00".equals(p.getOrDefault("vnp_TransactionStatus", ""));
        return new KetQuaCong(ok ? KetQuaCong.TinhTrang.THANH_CONG : KetQuaCong.TinhTrang.THAT_BAI,
                rong(p.get("vnp_TransactionNo")), CongChung.so(p.get("vnp_Amount")) / 100,
                docNgay(p.get("vnp_PayDate")), ok ? "Thanh toán VNPay thành công" : moTaLoi(ma));
    }

    /** key=value&… theo thứ tự tên, giá trị mã hóa URL kiểu US-ASCII (đúng mẫu code của VNPay); bỏ giá trị rỗng. */
    private static String maHoa(Map<String, String> p) {
        StringJoiner j = new StringJoiner("&");
        p.forEach((k, v) -> {
            if (v != null && !v.isEmpty()) {
                j.add(URLEncoder.encode(k, StandardCharsets.US_ASCII) + "=" + URLEncoder.encode(v, StandardCharsets.US_ASCII));
            }
        });
        return j.toString();
    }

    private static LocalDateTime docNgay(String s) {
        if (s == null || s.isBlank()) {
            return null;
        }
        try {
            return LocalDateTime.parse(s.trim(), NGAY_GIO);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private static String rong(String s) {
        return s == null || s.isBlank() || "0".equals(s.trim()) ? null : s.trim();
    }

    /** Mô tả mã kết quả thanh toán của VNPay (vnp_ResponseCode) cho khách đọc. */
    static String moTaLoi(String ma) {
        return switch (ma) {
            case "07" -> "Giao dịch bị nghi ngờ gian lận, VNPay đang kiểm tra";
            case "09" -> "Thẻ / tài khoản chưa đăng ký dịch vụ Internet Banking";
            case "10" -> "Xác thực thông tin thẻ / tài khoản sai quá 3 lần";
            case "11" -> "Đã hết thời gian chờ thanh toán";
            case "12" -> "Thẻ / tài khoản bị khóa";
            case "13" -> "Nhập sai mã OTP";
            case "24" -> "Bạn đã hủy giao dịch";
            case "51" -> "Tài khoản không đủ số dư";
            case "65" -> "Tài khoản đã vượt hạn mức giao dịch trong ngày";
            case "75" -> "Ngân hàng thanh toán đang bảo trì";
            case "79" -> "Nhập sai mật khẩu thanh toán quá số lần quy định";
            default -> "Thanh toán VNPay không thành công (mã " + ma + ")";
        };
    }
}
