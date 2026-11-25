package com.halu.perfume.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Mã trong link đặt lại mật khẩu (kiểm tra link còn dùng được không). */
public record MaDatLaiRequest(
        @NotBlank(message = "Thiếu mã đặt lại mật khẩu")
        @Size(max = 100, message = "Mã đặt lại mật khẩu không hợp lệ")
        String ma
) {
}
