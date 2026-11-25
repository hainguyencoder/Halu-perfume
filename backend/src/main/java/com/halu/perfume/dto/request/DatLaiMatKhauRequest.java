package com.halu.perfume.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DatLaiMatKhauRequest(
        @NotBlank(message = "Thiếu mã đặt lại mật khẩu")
        @Size(max = 100, message = "Mã đặt lại mật khẩu không hợp lệ")
        String ma,

        @NotBlank(message = "Vui lòng nhập mật khẩu mới")
        @Size(min = 8, max = 64, message = "Mật khẩu từ 8 đến 64 ký tự")
        String matKhauMoi
) {
}
