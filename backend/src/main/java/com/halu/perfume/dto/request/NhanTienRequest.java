package com.halu.perfume.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/** Lát 7 – đối soát ngay trên trang chi tiết đơn: số tiền đã nhận, mã giao dịch / mã bảng kê (tùy chọn). */
public record NhanTienRequest(
        @NotNull(message = "Vui lòng nhập số tiền đã nhận")
        @PositiveOrZero(message = "Số tiền không được âm")
        Long soTienNhan,
        @Size(max = 100, message = "Mã giao dịch tối đa 100 ký tự")
        String maGiaoDich
) {
}
