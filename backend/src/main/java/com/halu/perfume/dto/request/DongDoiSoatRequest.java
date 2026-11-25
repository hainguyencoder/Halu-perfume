package com.halu.perfume.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/** Lát 7 – một dòng đối soát: số tiền thấy trên sao kê ngân hàng / bảng kê COD cho một đơn. */
public record DongDoiSoatRequest(
        @NotNull(message = "Thiếu đơn hàng")
        Long donHangId,
        @NotNull(message = "Vui lòng nhập số tiền đã nhận")
        @PositiveOrZero(message = "Số tiền không được âm")
        Long soTienNhan,
        @Size(max = 100, message = "Mã giao dịch tối đa 100 ký tự")
        String maGiaoDich
) {
}
