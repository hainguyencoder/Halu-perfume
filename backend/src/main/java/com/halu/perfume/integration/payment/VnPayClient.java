package com.halu.perfume.integration.payment;

import com.halu.perfume.exception.NghiepVuException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.StringJoiner;
import java.util.TreeMap;
import java.util.UUID;

/**
 * Lát 12 – cổng VNPay (bản 2.1.0, sơ đồ S8, S18):
 * <ul>
 *   <li>taoLink: dựng link trang thanh toán (ký HMAC-SHA512), khách được chuyển sang VNPay;</li>
 *   <li>chuKyHopLe / docKetQua: kiểm chữ ký và đọc kết quả IPN (VNPay gọi GET vào /api/thanh-toan/vnpay/ipn);</li>
 *   <li>truyVan (querydr): hỏi VNPay kết quả giao dịch khi IPN chưa về (chạy localhost không có ngrok);</li>
 *   <li>hoanTien (refund): hoàn toàn bộ hoặc một phần.</li>
 * </ul>
 * Khóa đọc từ app.vnpay.* (application-local.properties). Địa chỉ IPN khai báo ở trang quản lý merchant của VNPay
 * (không gửi kèm link): https://&lt;app.public-base-url&gt;/api/thanh-toan/vnpay/ipn.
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

    @Value("${app.vnpay.api-url:https://sandbox.vnpayment.vn/merchant_webapi/api/transaction}")
    private String apiUrl;

    @Value("${app.vnpay.return-url:}")
    private String returnUrl;

    private final RestClient http = CongChung.taoHttp();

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

    /**
     * Tra cứu kết quả giao dịch (querydr). Trả null khi VNPay chưa có giao dịch này (khách chưa vào trang thanh toán).
     * Kết quả đi thẳng từ VNPay qua HTTPS nên không kiểm lại chữ ký phản hồi.
     */
    public KetQuaCong truyVan(String maThamChieu, LocalDateTime taoLuc) {
        String requestId = maYeuCau();
        String bayGio = LocalDateTime.now().format(NGAY_GIO);
        String ip = "127.0.0.1";
        String moTa = "Tra cuu " + maThamChieu;
        String ky = noi(requestId, PHIEN_BAN, "querydr", tmnCode.trim(), maThamChieu, taoLuc.format(NGAY_GIO),
                bayGio, ip, moTa);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("vnp_RequestId", requestId);
        body.put("vnp_Version", PHIEN_BAN);
        body.put("vnp_Command", "querydr");
        body.put("vnp_TmnCode", tmnCode.trim());
        body.put("vnp_TxnRef", maThamChieu);
        body.put("vnp_OrderInfo", moTa);
        body.put("vnp_TransactionDate", taoLuc.format(NGAY_GIO));
        body.put("vnp_CreateDate", bayGio);
        body.put("vnp_IpAddr", ip);
        body.put("vnp_SecureHash", CongChung.hmac("HmacSHA512", hashSecret.trim(), ky));
        Map<String, Object> kq = goi(body);
        String ma = CongChung.chuoi(kq.get("vnp_ResponseCode"));
        if ("91".equals(ma)) {
            return null;
        }
        if (!"00".equals(ma)) {
            throw NghiepVuException.xungDot("VNPay không tra cứu được giao dịch: " + CongChung.chuoi(kq.get("vnp_Message"))
                    + " (mã " + ma + ")");
        }
        String trangThai = CongChung.chuoi(kq.get("vnp_TransactionStatus"));
        KetQuaCong.TinhTrang tinhTrang = switch (trangThai) {
            case "00" -> KetQuaCong.TinhTrang.THANH_CONG;
            case "01" -> KetQuaCong.TinhTrang.CHUA_XONG;
            default -> KetQuaCong.TinhTrang.THAT_BAI;
        };
        return new KetQuaCong(tinhTrang, rong(CongChung.chuoi(kq.get("vnp_TransactionNo"))),
                CongChung.so(kq.get("vnp_Amount")) / 100, docNgay(CongChung.chuoi(kq.get("vnp_PayDate"))),
                tinhTrang == KetQuaCong.TinhTrang.THANH_CONG ? "Thanh toán VNPay thành công"
                        : tinhTrang == KetQuaCong.TinhTrang.CHUA_XONG ? "Giao dịch VNPay chưa hoàn tất"
                        : "Giao dịch VNPay không thành công");
    }

    /**
     * Hoàn tiền (refund). toanBo = hoàn đủ số tiền đã trả (loại 02), còn lại hoàn một phần (03).
     * Thành công trả mã giao dịch hoàn của VNPay; lỗi thì ném 409 kèm lý do VNPay trả về.
     */
    public String hoanTien(String maThamChieu, String maGiaoDich, LocalDateTime taoLuc, long soTien, boolean toanBo,
                           String moTa, String nguoiTao) {
        String requestId = maYeuCau();
        String bayGio = LocalDateTime.now().format(NGAY_GIO);
        String ip = "127.0.0.1";
        String loai = toanBo ? "02" : "03";
        String tien = String.valueOf(soTien * 100);
        String ky = noi(requestId, PHIEN_BAN, "refund", tmnCode.trim(), loai, maThamChieu, tien, maGiaoDich,
                taoLuc.format(NGAY_GIO), nguoiTao, bayGio, ip, moTa);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("vnp_RequestId", requestId);
        body.put("vnp_Version", PHIEN_BAN);
        body.put("vnp_Command", "refund");
        body.put("vnp_TmnCode", tmnCode.trim());
        body.put("vnp_TransactionType", loai);
        body.put("vnp_TxnRef", maThamChieu);
        body.put("vnp_Amount", tien);
        body.put("vnp_OrderInfo", moTa);
        body.put("vnp_TransactionNo", maGiaoDich);
        body.put("vnp_TransactionDate", taoLuc.format(NGAY_GIO));
        body.put("vnp_CreateBy", nguoiTao);
        body.put("vnp_CreateDate", bayGio);
        body.put("vnp_IpAddr", ip);
        body.put("vnp_SecureHash", CongChung.hmac("HmacSHA512", hashSecret.trim(), ky));
        Map<String, Object> kq = goi(body);
        String ma = CongChung.chuoi(kq.get("vnp_ResponseCode"));
        if (!"00".equals(ma)) {
            throw NghiepVuException.xungDot("VNPay từ chối hoàn tiền: " + CongChung.chuoi(kq.get("vnp_Message"))
                    + " (mã " + ma + "). Chưa ghi nhận hoàn tiền.");
        }
        String maHoan = CongChung.chuoi(kq.get("vnp_TransactionNo"));
        return maHoan.isBlank() ? requestId : maHoan;
    }

    private Map<String, Object> goi(Map<String, Object> body) {
        if (!daCauHinh()) {
            throw NghiepVuException.xungDot("Cửa hàng chưa cấu hình VNPay");
        }
        try {
            Map<String, Object> kq = http.post().uri(apiUrl.trim()).contentType(MediaType.APPLICATION_JSON).body(body)
                    .retrieve().body(new ParameterizedTypeReference<Map<String, Object>>() {
                    });
            if (kq == null) {
                throw NghiepVuException.xungDot("VNPay không trả kết quả, vui lòng thử lại sau");
            }
            return kq;
        } catch (RestClientException e) {
            log.warn("Gọi API VNPay ({}) lỗi: {}", body.get("vnp_Command"), e.getMessage());
            throw NghiepVuException.xungDot("Không kết nối được VNPay, vui lòng thử lại sau");
        }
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

    private static String noi(String... phan) {
        return String.join("|", phan);
    }

    private static String maYeuCau() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 20);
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
