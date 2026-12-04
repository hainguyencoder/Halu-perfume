package com.halu.perfume.security;

import org.springframework.security.core.AuthenticationException;

/**
 * Sửa lỗi L-03: token cấp trước lần đổi / đặt lại mật khẩu gần nhất.
 * Dùng lớp riêng thay cho InvalidBearerTokenException vì lớp đó chỉ nhận mô tả ASCII – câu tiếng Việt bị thay bằng
 * "Invalid token". JsonLoiBaoMat nhận ra lớp này và trả câu riêng cho người dùng.
 */
public class MatKhauDaDoiException extends AuthenticationException {

    public static final String THONG_BAO = "Mật khẩu đã được thay đổi, vui lòng đăng nhập lại";

    public MatKhauDaDoiException() {
        super(THONG_BAO);
    }
}
