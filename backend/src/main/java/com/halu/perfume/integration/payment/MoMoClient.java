package com.halu.perfume.integration.payment;

import com.halu.perfume.exception.NghiepVuException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Lát 12 – ví MoMo (API v2, sơ đồ S8, S18). Chỉ nhận trả bằng ví MoMo (requestType captureWallet: quét QR / mở app).
 * <ul>
 *   <li>taoLink: gọi API create, nhận payUrl để chuyển khách sang MoMo; địa chỉ IPN gửi kèm từng lần;</li>
 *   <li>chuKyIpnHopLe / docKetQua: IPN MoMo POST JSON vào /api/thanh-toan/momo/ipn (trả 204);</li>
 *   <li>truyVan: hỏi kết quả khi IPN chưa về; hoanTien: hoàn toàn bộ hoặc một phần.</li>
 * </ul>
 * Chữ ký HMAC-SHA256 trên chuỗi "khóa=giá trị&…" theo thứ tự chữ cái do MoMo quy định cho từng API.
 * Khóa đọc từ app.momo.*; app.momo.endpoint là địa chỉ API create, các API khác cùng thư mục (…/query, …/refund).
 */
@Slf4j
@Component
public class MoMoClient {

    private static final ZoneId VN = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final String LOAI_YEU_CAU = "captureWallet";

    @Value("${app.momo.partner-code:}")
    private String partnerCode;

    @Value("${app.momo.access-key:}")
    private String accessKey;

    @Value("${app.momo.secret-key:}")
    private String secretKey;

    @Value("${app.momo.endpoint:https://test-payment.momo.vn/v2/gateway/api/create}")
    private String endpoint;

    @Value("${app.momo.return-url:}")
    private String returnUrl;

    private final RestClient http = CongChung.taoHttp();

    public boolean daCauHinh() {
        return !partnerCode.isBlank() && !accessKey.isBlank() && !secretKey.isBlank() && !returnUrl.isBlank();
    }

    /**
     * @param maThamChieu orderId (cũng dùng làm requestId) – mỗi lần tạo link một mã mới
     * @param soPhutConLai số phút còn lại tới hạn thanh toán của đơn: link MoMo hết hạn cùng lúc
     */
    public String taoLink(String maThamChieu, long soTien, String moTa, String ipnUrl, long soPhutConLai) {
        String extraData = "";
        String ky = "accessKey=" + accessKey.trim() + "&amount=" + soTien + "&extraData=" + extraData
                + "&ipnUrl=" + ipnUrl + "&orderId=" + maThamChieu + "&orderInfo=" + moTa
                + "&partnerCode=" + partnerCode.trim() + "&redirectUrl=" + returnUrl.trim()
                + "&requestId=" + maThamChieu + "&requestType=" + LOAI_YEU_CAU;
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("partnerCode", partnerCode.trim());
        body.put("partnerName", "HALU Perfume");
        body.put("storeId", "HALU");
        body.put("requestId", maThamChieu);
        body.put("amount", soTien);
        body.put("orderId", maThamChieu);
        body.put("orderInfo", moTa);
        body.put("redirectUrl", returnUrl.trim());
        body.put("ipnUrl", ipnUrl);
        body.put("requestType", LOAI_YEU_CAU);
        body.put("extraData", extraData);
        body.put("autoCapture", true);
        body.put("lang", "vi");
        body.put("orderExpireTime", Math.max(1, soPhutConLai));
        body.put("signature", CongChung.hmac("HmacSHA256", secretKey.trim(), ky));
        Map<String, Object> kq = goi("create", body);
        long ma = CongChung.so(kq.get("resultCode"));
        String link = CongChung.chuoi(kq.get("payUrl"));
        if (ma != 0 || link.isBlank()) {
            throw NghiepVuException.xungDot("MoMo chưa tạo được thanh toán: " + CongChung.chuoi(kq.get("message"))
                    + " (mã " + ma + ")");
        }
        return link;
    }

    /** Chữ ký IPN theo thứ tự MoMo quy định. */
    public boolean chuKyIpnHopLe(Map<String, Object> b) {
        if (!daCauHinh()) {
            return false;
        }
        String ky = "accessKey=" + accessKey.trim() + "&amount=" + c(b, "amount") + "&extraData=" + c(b, "extraData")
                + "&message=" + c(b, "message") + "&orderId=" + c(b, "orderId") + "&orderInfo=" + c(b, "orderInfo")
                + "&orderType=" + c(b, "orderType") + "&partnerCode=" + c(b, "partnerCode") + "&payType=" + c(b, "payType")
                + "&requestId=" + c(b, "requestId") + "&responseTime=" + c(b, "responseTime")
                + "&resultCode=" + c(b, "resultCode") + "&transId=" + c(b, "transId");
        return partnerCode.trim().equals(c(b, "partnerCode"))
                && CongChung.khop(CongChung.hmac("HmacSHA256", secretKey.trim(), ky), c(b, "signature"));
    }

    /** Kết quả từ IPN hoặc từ API tra cứu (cùng tên trường). */
    public KetQuaCong docKetQua(Map<String, Object> b) {
        long ma = CongChung.so(b.get("resultCode"));
        KetQuaCong.TinhTrang tinhTrang = ma == 0 || ma == 9000 ? KetQuaCong.TinhTrang.THANH_CONG
                // 1000: đã tạo, chờ khách xác nhận; 7000 / 7002: đang xử lý; 42 (tra cứu): MoMo chưa có giao dịch này
                : ma == 1000 || ma == 7000 || ma == 7002 || ma == 42 ? KetQuaCong.TinhTrang.CHUA_XONG
                : KetQuaCong.TinhTrang.THAT_BAI;
        long transId = CongChung.so(b.get("transId"));
        long thoiGian = CongChung.so(b.get("responseTime"));
        LocalDateTime luc = thoiGian > 0 ? LocalDateTime.ofInstant(Instant.ofEpochMilli(thoiGian), VN) : null;
        String thongBao = switch (tinhTrang) {
            case THANH_CONG -> "Thanh toán MoMo thành công";
            case CHUA_XONG -> "Giao dịch MoMo chưa hoàn tất";
            case THAT_BAI -> moTaLoi(ma, c(b, "message"));
        };
        return new KetQuaCong(tinhTrang, transId > 0 ? String.valueOf(transId) : null, CongChung.so(b.get("amount")),
                luc, thongBao);
    }

    /** Tra cứu giao dịch theo orderId. */
    public KetQuaCong truyVan(String maThamChieu) {
        String requestId = maYeuCau();
        String ky = "accessKey=" + accessKey.trim() + "&orderId=" + maThamChieu + "&partnerCode=" + partnerCode.trim()
                + "&requestId=" + requestId;
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("partnerCode", partnerCode.trim());
        body.put("requestId", requestId);
        body.put("orderId", maThamChieu);
        body.put("lang", "vi");
        body.put("signature", CongChung.hmac("HmacSHA256", secretKey.trim(), ky));
        return docKetQua(goi("query", body));
    }

    /**
     * Hoàn tiền giao dịch transId. maHoan: orderId mới cho lần hoàn (không trùng orderId nào đã gửi MoMo).
     * Thành công trả mã giao dịch hoàn của MoMo; lỗi ném 409.
     */
    public String hoanTien(String maHoan, String transId, long soTien, String moTa) {
        String requestId = maYeuCau();
        String ky = "accessKey=" + accessKey.trim() + "&amount=" + soTien + "&description=" + moTa
                + "&orderId=" + maHoan + "&partnerCode=" + partnerCode.trim() + "&requestId=" + requestId
                + "&transId=" + transId;
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("partnerCode", partnerCode.trim());
        body.put("orderId", maHoan);
        body.put("requestId", requestId);
        body.put("amount", soTien);
        body.put("transId", Long.parseLong(transId));
        body.put("lang", "vi");
        body.put("description", moTa);
        body.put("signature", CongChung.hmac("HmacSHA256", secretKey.trim(), ky));
        Map<String, Object> kq = goi("refund", body);
        long ma = CongChung.so(kq.get("resultCode"));
        if (ma != 0) {
            throw NghiepVuException.xungDot("MoMo từ chối hoàn tiền: " + CongChung.chuoi(kq.get("message"))
                    + " (mã " + ma + "). Chưa ghi nhận hoàn tiền.");
        }
        long maGD = CongChung.so(kq.get("transId"));
        return maGD > 0 ? String.valueOf(maGD) : maHoan;
    }

    private Map<String, Object> goi(String api, Map<String, Object> body) {
        if (!daCauHinh()) {
            throw NghiepVuException.xungDot("Cửa hàng chưa cấu hình MoMo");
        }
        String goc = endpoint.trim();
        String url = goc.endsWith("/create") ? goc.substring(0, goc.length() - "create".length()) + api : goc;
        try {
            Map<String, Object> kq = http.post().uri(url).contentType(MediaType.APPLICATION_JSON).body(body)
                    .retrieve()
                    // MoMo trả lỗi nghiệp vụ kèm HTTP 4xx nhưng thân vẫn là JSON có resultCode, message
                    .onStatus(s -> s.is4xxClientError(), (req, res) -> {
                    })
                    .body(new ParameterizedTypeReference<Map<String, Object>>() {
                    });
            if (kq == null) {
                throw NghiepVuException.xungDot("MoMo không trả kết quả, vui lòng thử lại sau");
            }
            return kq;
        } catch (RestClientException e) {
            log.warn("Gọi API MoMo {} lỗi: {}", api, e.getMessage());
            throw NghiepVuException.xungDot("Không kết nối được MoMo, vui lòng thử lại sau");
        }
    }

    private static String c(Map<String, Object> b, String k) {
        return CongChung.chuoi(b.get(k));
    }

    private static String maYeuCau() {
        return UUID.randomUUID().toString();
    }

    private static String moTaLoi(long ma, String message) {
        String moTa = switch ((int) ma) {
            case 1001 -> "Tài khoản ví MoMo không đủ tiền";
            case 1002 -> "Giao dịch bị nhà phát hành từ chối";
            case 1003 -> "Giao dịch đã bị hủy";
            case 1004 -> "Số tiền vượt hạn mức thanh toán của ví";
            case 1005 -> "Link / mã QR thanh toán đã hết hạn";
            case 1006 -> "Bạn đã từ chối xác nhận thanh toán";
            case 1007 -> "Tài khoản ví MoMo đang bị tạm khóa";
            default -> null;
        };
        if (moTa != null) {
            return moTa;
        }
        return "Thanh toán MoMo không thành công" + (message == null || message.isBlank() ? "" : ": " + message)
                + " (mã " + ma + ")";
    }
}
