package com.halu.perfume.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * (Lát 13, S19b) Phiếu chiết hàng: mở soChai chai nguồn, làm ra số ống thực tế của từng cỡ chiết gắn với chai đó.
 * ghiChu: hao hụt, ghi chú khác (tùy chọn).
 */
public record PhieuChietRequest(
        @NotNull(message = "Vui lòng chọn chai nguồn")
        Long bienTheNguonId,

        @NotNull(message = "Vui lòng nhập số chai mở")
        @Min(value = 1, message = "Số chai mở phải từ 1 trở lên")
        @Max(value = 1000, message = "Số chai mở tối đa 1000")
        Integer soChai,

        @NotEmpty(message = "Phiếu chiết phải có ít nhất 1 cỡ chiết")
        @Size(max = 20, message = "Tối đa 20 cỡ chiết")
        List<@Valid @NotNull(message = "Dòng chiết không hợp lệ") MucChiet> muc,

        @Size(max = 500, message = "Ghi chú tối đa 500 ký tự")
        String ghiChu
) {
    public record MucChiet(
            @NotNull(message = "Vui lòng chọn cỡ chiết")
            Long bienTheId,

            @NotNull(message = "Vui lòng nhập số ống")
            @PositiveOrZero(message = "Số ống không được âm")
            @Max(value = 100_000, message = "Số ống tối đa 100.000")
            Integer soOng
    ) {
    }
}
