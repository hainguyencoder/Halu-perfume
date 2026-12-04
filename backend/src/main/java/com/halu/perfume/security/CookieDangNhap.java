package com.halu.perfume.security;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * Lát 1 nâng cấp bảo mật: token đăng nhập nằm trong cookie HttpOnly – script chạy trên trang không đọc được.
 * {@code halu_token=<JWT>; HttpOnly; SameSite=Lax; Path=/api; Max-Age = app.jwt.expiration-minutes}.
 * Chạy http trên máy nên mặc định chưa bật Secure; có HTTPS thì đặt app.bao-mat.cookie-secure=true.
 */
@Component
public class CookieDangNhap {

    public static final String TEN = "halu_token";

    private final Duration thoiHan;
    private final boolean secure;

    public CookieDangNhap(@Value("${app.jwt.expiration-minutes:1440}") long soPhut,
                          @Value("${app.bao-mat.cookie-secure:false}") boolean secure) {
        this.thoiHan = Duration.ofMinutes(soPhut);
        this.secure = secure;
    }

    /** Gửi token mới cho trình duyệt (đăng nhập, đăng ký, đổi mật khẩu). */
    public void ghi(HttpServletResponse response, String token) {
        response.addHeader(HttpHeaders.SET_COOKIE, tao(token, thoiHan).toString());
    }

    /** Bảo trình duyệt xóa cookie (đăng xuất, token bị từ chối). */
    public void xoa(HttpServletResponse response) {
        response.addHeader(HttpHeaders.SET_COOKIE, tao("", Duration.ZERO).toString());
    }

    /** Token trong cookie của yêu cầu, không có thì null. */
    public String doc(HttpServletRequest request) {
        Cookie[] ds = request.getCookies();
        if (ds == null) {
            return null;
        }
        for (Cookie c : ds) {
            if (TEN.equals(c.getName()) && c.getValue() != null && !c.getValue().isBlank()) {
                return c.getValue();
            }
        }
        return null;
    }

    private ResponseCookie tao(String giaTri, Duration maxAge) {
        return ResponseCookie.from(TEN, giaTri)
                .httpOnly(true)
                .secure(secure)
                .sameSite("Lax")
                .path("/api")
                .maxAge(maxAge)
                .build();
    }
}
