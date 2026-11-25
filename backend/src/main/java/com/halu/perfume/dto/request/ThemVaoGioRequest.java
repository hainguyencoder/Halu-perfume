package com.halu.perfume.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Thêm một biến thể vào giỏ (cộng dồn nếu đã có). Cũng là một dòng của giỏ tạm khi gộp / xem giỏ tạm. */
public record ThemVaoGioRequest(
        @NotNull(message = "Vui lòng chọn dung tích")
        Long bienTheId,

        @NotNull(message = "Vui lòng nhập số lượng")
        @Min(value = 1, message = "Số lượng ít nhất là 1")
        @Max(value = 99, message = "Số lượng tối đa 99")
        Integer soLuong
) {
}
