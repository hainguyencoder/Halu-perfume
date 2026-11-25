package com.halu.perfume.dto.response;

import com.halu.perfume.model.enums.VaiTro;

public record DangNhapResponse(String token, String hoTen, VaiTro vaiTro) {
}
