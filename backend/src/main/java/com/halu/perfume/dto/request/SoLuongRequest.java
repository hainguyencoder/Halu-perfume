package com.halu.perfume.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Đổi số lượng một dòng giỏ hàng. */
public record SoLuongRequest(
        @NotNull(message = "Vui lòng nhập số lượng")
        @Min(value = 1, message = "Số lượng ít nhất là 1")
        @Max(value = 99, message = "Số lượng tối đa 99")
        Integer soLuong
) {
}
