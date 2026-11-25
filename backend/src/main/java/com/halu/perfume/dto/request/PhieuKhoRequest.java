package com.halu.perfume.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/**
 * Phiếu kho do NV kho lập (sơ đồ hoạt động 2.5).
 * soLuong: HANG_HONG là số chai hỏng (> 0); KIEM_KE là số chai đếm được trên kệ (≥ 0).
 * lyDo bắt buộc với HANG_HONG và với KIEM_KE khi có lệch.
 * Nhập kho dùng phiếu nhập nhiều dòng theo chứng từ NCC (PhieuNhapRequest), không đi qua đây.
 */
public record PhieuKhoRequest(
        @NotNull(message = "Vui lòng chọn biến thể")
        Long bienTheId,

        @NotNull(message = "Vui lòng chọn loại phiếu")
        LoaiPhieu loai,

        @NotNull(message = "Vui lòng nhập số lượng")
        @PositiveOrZero(message = "Số lượng không được âm")
        @Max(value = 100_000, message = "Số lượng tối đa 100.000")
        Integer soLuong,

        @Size(max = 500, message = "Lý do tối đa 500 ký tự")
        String lyDo
) {
    public enum LoaiPhieu {
        HANG_HONG,
        KIEM_KE
    }
}
