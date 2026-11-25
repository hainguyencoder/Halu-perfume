package com.halu.perfume.dto.response;

/** Đổi mật khẩu xong: token cũ hết hiệu lực nên trả token mới để thiết bị đang dùng không bị đăng xuất. */
public record DoiMatKhauResponse(String thongBao, String token) {
}
