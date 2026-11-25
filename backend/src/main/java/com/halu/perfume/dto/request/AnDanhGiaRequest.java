package com.halu.perfume.dto.request;

import com.halu.perfume.model.enums.LyDoAnDanhGia;
import jakarta.validation.constraints.NotNull;

/** Ẩn đánh giá: bắt buộc chọn một lý do vi phạm quy định nội dung. */
public record AnDanhGiaRequest(
        @NotNull(message = "Vui lòng chọn lý do ẩn")
        LyDoAnDanhGia lyDo
) {
}
