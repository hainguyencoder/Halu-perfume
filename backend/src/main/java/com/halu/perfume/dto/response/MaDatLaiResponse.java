package com.halu.perfume.dto.response;

import java.time.LocalDateTime;

/** Link đặt lại mật khẩu còn dùng được: email (đã che bớt) để khách biết đang đặt cho tài khoản nào. */
public record MaDatLaiResponse(String email, LocalDateTime hetHan) {
}
