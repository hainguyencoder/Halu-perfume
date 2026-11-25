package com.halu.perfume.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * (UI-3 nâng cấp 2026-11-24) Hồ sơ mùi hương kiểu Fragrantica trong form sản phẩm. Mọi ô có thể bỏ trống.
 * Mùa / ngày / đêm: 0–100 (độ dài thanh trên Fragrantica, thanh dài nhất = 100).
 */
public record HoSoMuiHuongRequest(
        @Min(value = 0, message = "Từ 0 đến 100") @Max(value = 100, message = "Từ 0 đến 100") Integer muaDong,
        @Min(value = 0, message = "Từ 0 đến 100") @Max(value = 100, message = "Từ 0 đến 100") Integer muaXuan,
        @Min(value = 0, message = "Từ 0 đến 100") @Max(value = 100, message = "Từ 0 đến 100") Integer muaHe,
        @Min(value = 0, message = "Từ 0 đến 100") @Max(value = 100, message = "Từ 0 đến 100") Integer muaThu,
        @Min(value = 0, message = "Từ 0 đến 100") @Max(value = 100, message = "Từ 0 đến 100") Integer banNgay,
        @Min(value = 0, message = "Từ 0 đến 100") @Max(value = 100, message = "Từ 0 đến 100") Integer banDem,

        @Min(value = 1, message = "Từ 1 đến 48 giờ") @Max(value = 48, message = "Từ 1 đến 48 giờ")
        Integer luuHuongGio,

        @DecimalMin(value = "0.1", message = "Từ 0,1 đến 20 mét") @DecimalMax(value = "20", message = "Từ 0,1 đến 20 mét")
        Double toaHuongMet,

        @Size(max = 12, message = "Tối đa 12 mùi hương chính")
        List<@Valid @NotNull(message = "Mùi hương không hợp lệ") MuiHuongChinhRequest> muiHuongChinh
) {
}
