package com.halu.perfume.integration.payment;

import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.HexFormat;
import java.util.Locale;

/** Lát 12 – phần dùng chung của VnPayClient, MoMoClient: ký HMAC, so chữ ký, gọi HTTP có giới hạn thời gian chờ. */
final class CongChung {

    private CongChung() {
    }

    /** Không để cổng chậm làm treo giao dịch đang khóa đơn. */
    static RestClient taoHttp() {
        HttpClient hc = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
        JdkClientHttpRequestFactory f = new JdkClientHttpRequestFactory(hc);
        f.setReadTimeout(Duration.ofSeconds(25));
        return RestClient.builder().requestFactory(f).build();
    }

    static String hmac(String thuatToan, String khoa, String duLieu) {
        try {
            Mac mac = Mac.getInstance(thuatToan);
            mac.init(new SecretKeySpec(khoa.getBytes(StandardCharsets.UTF_8), thuatToan));
            return HexFormat.of().formatHex(mac.doFinal(duLieu.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Không ký được bằng " + thuatToan, e);
        }
    }

    /** So hai chữ ký hex, không phân biệt hoa thường, thời gian so không phụ thuộc chỗ khác nhau. */
    static boolean khop(String a, String b) {
        if (a == null || b == null) {
            return false;
        }
        return MessageDigest.isEqual(a.toLowerCase(Locale.ROOT).getBytes(StandardCharsets.US_ASCII),
                b.toLowerCase(Locale.ROOT).getBytes(StandardCharsets.US_ASCII));
    }

    static String chuoi(Object o) {
        return o == null ? "" : String.valueOf(o);
    }

    static long so(Object o) {
        if (o == null) {
            return 0;
        }
        if (o instanceof Number n) {
            return n.longValue();
        }
        try {
            return Long.parseLong(o.toString().trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
