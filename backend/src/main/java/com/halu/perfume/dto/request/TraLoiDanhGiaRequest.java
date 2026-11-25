package com.halu.perfume.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Cửa hàng trả lời (hoặc sửa câu trả lời) một đánh giá – hiện công khai dưới tên "HALU Perfume". */
public record TraLoiDanhGiaRequest(
        @NotBlank(message = "Vui lòng nhập câu trả lời")
        @Size(max = 1000, message = "Câu trả lời tối đa 1000 ký tự")
        String noiDung
) {
}
