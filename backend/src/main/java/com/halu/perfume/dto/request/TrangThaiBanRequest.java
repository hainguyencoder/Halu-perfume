package com.halu.perfume.dto.request;

import jakarta.validation.constraints.NotNull;

/** Ẩn / hiện sản phẩm trên trang bán. */
public record TrangThaiBanRequest(
        @NotNull(message = "Vui lòng chọn trạng thái")
        Boolean dangBan
) {
}
