package com.halu.perfume.security;

import jakarta.servlet.http.HttpServletRequest;

import java.util.Set;

/**
 * Địa chỉ máy gửi yêu cầu (IP), dùng để giới hạn số lần thử.
 * Trên máy cá nhân mọi yêu cầu đi qua proxy Vite (127.0.0.1); proxy bật xfwd nên thêm IP thật vào cuối
 * X-Forwarded-For. Chỉ tin header này khi yêu cầu đến từ chính máy này, và lấy phần tử cuối (do proxy thêm),
 * vì các phần tử phía trước trình duyệt tự ghi được.
 */
public final class DiaChiMay {

    private static final Set<String> MAY_NAY = Set.of("127.0.0.1", "0:0:0:0:0:0:0:1", "::1");

    private DiaChiMay() {
    }

    public static String cua(HttpServletRequest request) {
        String goc = request.getRemoteAddr();
        String xff = request.getHeader("X-Forwarded-For");
        if (MAY_NAY.contains(goc) && xff != null && !xff.isBlank()) {
            String[] phan = xff.split(",");
            String cuoi = phan[phan.length - 1].trim();
            if (!cuoi.isEmpty()) {
                return cuoi;
            }
        }
        return goc;
    }
}
