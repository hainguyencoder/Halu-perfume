package com.halu.perfume.integration.payment;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** Kiểm thử đơn vị DV-50: chữ ký VNPay (khóa giả, không gọi tới VNPay). */
class VnPayClientTest {

    private static VnPayClient client(String khoa) {
        VnPayClient c = new VnPayClient();
        ReflectionTestUtils.setField(c, "tmnCode", "TESTTMN1");
        ReflectionTestUtils.setField(c, "hashSecret", khoa);
        ReflectionTestUtils.setField(c, "payUrl", "https://sandbox.vnpayment.vn/paymentv2/vpcpay.html");
        ReflectionTestUtils.setField(c, "returnUrl", "http://localhost:3000/thanh-toan/ket-qua");
        return c;
    }

    /** Tách tham số của link thanh toán thành map (giải mã như VNPay gửi về). */
    private static Map<String, String> thamSo(String link) {
        Map<String, String> p = new HashMap<>();
        for (String cap : link.substring(link.indexOf('?') + 1).split("&")) {
            String[] kv = cap.split("=", 2);
            p.put(URLDecoder.decode(kv[0], StandardCharsets.US_ASCII), URLDecoder.decode(kv[1], StandardCharsets.US_ASCII));
        }
        return p;
    }

    @Test
    @DisplayName("DV-50 chữ ký VNPay: đúng thì hợp lệ; sửa số tiền hoặc sai khóa thì không hợp lệ")
    void chuKy() {
        VnPayClient c = client("KHOAGIA0123456789KHOAGIA0123456789");
        String link = c.taoLink("HL261202ABCD1", 1_500_000, "Thanh toan don HL261202ABCD", "127.0.0.1",
                LocalDateTime.of(2026, 12, 2, 10, 0), LocalDateTime.of(2026, 12, 2, 10, 30));
        Map<String, String> p = thamSo(link);
        assertThat(p.get("vnp_Amount")).isEqualTo("150000000");
        assertThat(c.chuKyHopLe(p)).isTrue();

        Map<String, String> sua = new HashMap<>(p);
        sua.put("vnp_Amount", "100000000");
        assertThat(c.chuKyHopLe(sua)).isFalse();

        assertThat(client("KHOAKHAC9876543210KHOAKHAC98765432").chuKyHopLe(p)).isFalse();
        assertThat(client("").chuKyHopLe(p)).isFalse();
    }
}
