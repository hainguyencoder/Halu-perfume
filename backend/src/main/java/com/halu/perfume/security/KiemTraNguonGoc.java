package com.halu.perfume.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Locale;
import java.util.Set;

/**
 * Lát 1 nâng cấp bảo mật – chống giả mạo yêu cầu (CSRF) khi token nằm trong cookie:
 * POST / PUT / PATCH / DELETE vào /api/** mà có header Origin khác địa chỉ frontend (app.frontend-url) → 403.
 * Trình duyệt luôn gửi Origin với các yêu cầu này nên trang lạ không giả được; công cụ như curl không gửi Origin
 * thì cho qua (không mang cookie của khách). GET không bị kiểm (IPN VNPay là GET, máy chủ gọi máy chủ).
 *
 * Không đánh dấu @Component để không bị đăng ký thêm lần nữa ngoài chuỗi bộ lọc bảo mật.
 */
public class KiemTraNguonGoc extends OncePerRequestFilter {

    private static final Set<String> CAN_KIEM = Set.of("POST", "PUT", "PATCH", "DELETE");

    private final String nguonHopLe;

    public KiemTraNguonGoc(String frontendUrl) {
        this.nguonHopLe = chuan(frontendUrl);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String origin = request.getHeader("Origin");
        if (origin != null
                && CAN_KIEM.contains(request.getMethod())
                && request.getRequestURI().startsWith("/api/")
                && !nguonHopLe.equals(chuan(origin))) {
            JsonLoiBaoMat.ghiLoi(response, HttpServletResponse.SC_FORBIDDEN,
                    "Yêu cầu không đến từ trang HALU Perfume nên bị từ chối");
            return;
        }
        chain.doFilter(request, response);
    }

    private static String chuan(String url) {
        String s = url.trim().toLowerCase(Locale.ROOT);
        return s.endsWith("/") ? s.substring(0, s.length() - 1) : s;
    }
}
