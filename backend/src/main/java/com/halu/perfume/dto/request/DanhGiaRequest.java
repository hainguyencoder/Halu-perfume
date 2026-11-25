package com.halu.perfume.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Khách gửi (hoặc sửa) đánh giá cho một sản phẩm đã mua (S11). */
public record DanhGiaRequest(
        @NotNull(message = "Thiếu sản phẩm")
        Long sanPhamId,

        @NotNull(message = "Vui lòng chọn số sao")
        @Min(value = 1, message = "Số sao từ 1 đến 5")
        @Max(value = 5, message = "Số sao từ 1 đến 5")
        Integer soSao,

        @NotBlank(message = "Vui lòng viết vài dòng nhận xét")
        @Size(min = 10, max = 1000, message = "Nhận xét từ 10 đến 1000 ký tự")
        String noiDung
) {
}
