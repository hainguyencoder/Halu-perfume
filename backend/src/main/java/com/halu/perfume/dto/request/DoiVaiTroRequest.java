package com.halu.perfume.dto.request;

import com.halu.perfume.model.enums.VaiTro;
import jakarta.validation.constraints.NotNull;

/** Lát 11 – chủ cửa hàng đổi vai trò một tài khoản (không phải của chính mình). */
public record DoiVaiTroRequest(
        @NotNull(message = "Vui lòng chọn vai trò")
        VaiTro vaiTro
) {
}
