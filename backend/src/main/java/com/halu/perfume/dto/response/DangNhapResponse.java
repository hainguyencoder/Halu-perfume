package com.halu.perfume.dto.response;

import com.halu.perfume.model.enums.VaiTro;

/** Lát 1 nâng cấp bảo mật: token không còn trong JSON, backend gửi qua cookie HttpOnly halu_token. */
public record DangNhapResponse(String hoTen, VaiTro vaiTro) {
}
