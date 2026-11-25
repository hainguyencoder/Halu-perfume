package com.halu.perfume.dto.request;

import jakarta.validation.constraints.Size;

/** Tính trước số tiền của đơn từ giỏ hiện tại (trang đặt hàng), có thể kèm mã giảm giá muốn thử. */
public record XemTruocDonRequest(
        @Size(max = 40, message = "Mã giảm giá không hợp lệ")
        String maGiamGia
) {
}
