package com.halu.perfume.dto.request;

import com.halu.perfume.model.enums.VaiTro;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Lát 11 (UC14, S13) – chủ cửa hàng tạo tài khoản nhân viên. matKhau là mật khẩu ban đầu chủ cửa hàng tự đưa cho nhân viên
 * (không gửi qua email); vaiTro là NV_BAN_HANG, NV_KHO hoặc CHU_CUA_HANG.
 */
public record TaoNhanVienRequest(
        @NotBlank(message = "Vui lòng nhập họ tên")
        @Size(max = 100, message = "Họ tên tối đa 100 ký tự")
        String hoTen,

        @NotBlank(message = "Vui lòng nhập email")
        @Email(message = "Email không hợp lệ")
        @Size(max = 150, message = "Email tối đa 150 ký tự")
        String email,

        @Pattern(regexp = "^(0\\d{9})?$", message = "Số điện thoại gồm 10 chữ số, bắt đầu bằng 0")
        String soDienThoai,

        @NotNull(message = "Vui lòng chọn vai trò")
        VaiTro vaiTro,

        @NotBlank(message = "Vui lòng nhập mật khẩu ban đầu")
        @Size(min = 8, max = 64, message = "Mật khẩu từ 8 đến 64 ký tự")
        String matKhau
) {
}
