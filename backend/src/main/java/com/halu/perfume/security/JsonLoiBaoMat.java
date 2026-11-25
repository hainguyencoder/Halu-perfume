package com.halu.perfume.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * Trả lỗi 401 / 403 ở bộ lọc bảo mật theo cùng định dạng { "thongBao": "..." } như GlobalExceptionHandler.
 * 401: chưa đăng nhập, token sai / hết hạn, tài khoản bị khóa. 403: đã đăng nhập nhưng vai trò không đủ.
 */
@Component
public class JsonLoiBaoMat implements AuthenticationEntryPoint, AccessDeniedHandler {

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                         AuthenticationException loi) throws IOException {
        String thongBao;
        if (loi instanceof DisabledException) {
            thongBao = "Tài khoản đã bị khóa, vui lòng liên hệ cửa hàng";
        } else if (loi instanceof InvalidBearerTokenException) {
            thongBao = "Phiên đăng nhập đã hết hạn hoặc không hợp lệ, vui lòng đăng nhập lại";
        } else {
            thongBao = "Bạn cần đăng nhập";
        }
        ghi(response, HttpServletResponse.SC_UNAUTHORIZED, thongBao);
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
                       AccessDeniedException loi) throws IOException {
        ghi(response, HttpServletResponse.SC_FORBIDDEN, "Bạn không có quyền thực hiện thao tác này");
    }

    private void ghi(HttpServletResponse response, int maLoi, String thongBao) throws IOException {
        response.setStatus(maLoi);
        response.setCharacterEncoding("UTF-8");
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        // Thông báo là chuỗi cố định ở trên, không chứa dấu nháy kép nên ghép trực tiếp được
        response.getWriter().write("{\"thongBao\":\"" + thongBao + "\"}");
    }
}
