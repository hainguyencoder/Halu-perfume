package com.halu.perfume.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Một dòng hàng nhân viên chọn cho đơn tại quầy. Giới hạn số lượng kiểm ở service (app.gio-hang.so-luong-toi-da). */
public record MucDatRequest(
        @NotNull(message = "Vui lòng chọn sản phẩm")
        Long bienTheId,

        @NotNull(message = "Vui lòng nhập số lượng")
        @Min(value = 1, message = "Số lượng ít nhất là 1")
        Integer soLuong
) {
}
