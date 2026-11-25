package com.halu.perfume.dto.request;

import com.halu.perfume.model.enums.LoaiGiam;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;

import java.time.LocalDate;

/**
 * Chủ cửa hàng thêm / sửa mã giảm giá (UC13).
 * giaTri: % (1–100) với PHAN_TRAM, số VNĐ với SO_TIEN. giamToiDa chỉ dùng cho PHAN_TRAM (0 / trống = không giới hạn).
 * Ngày gửi dạng yyyy-MM-dd, tính cả ngày đầu và ngày cuối.
 */
public record MaGiamGiaRequest(
        @NotBlank(message = "Vui lòng nhập mã")
        @Pattern(regexp = "^\\s*[A-Za-z0-9_-]{3,30}\\s*$",
                message = "Mã gồm 3–30 ký tự: chữ không dấu, chữ số, dấu - hoặc _")
        String ma,

        @NotNull(message = "Vui lòng chọn loại giảm")
        LoaiGiam loai,

        @NotNull(message = "Vui lòng nhập giá trị giảm")
        @Min(value = 1, message = "Giá trị giảm phải lớn hơn 0")
        Long giaTri,

        @PositiveOrZero(message = "Giảm tối đa không được âm")
        Long giamToiDa,

        @PositiveOrZero(message = "Đơn tối thiểu không được âm")
        Long donToiThieu,

        @NotNull(message = "Vui lòng chọn ngày bắt đầu")
        LocalDate ngayBatDau,

        @NotNull(message = "Vui lòng chọn ngày hết hạn")
        LocalDate ngayHetHan,

        @NotNull(message = "Vui lòng nhập số lượt dùng")
        @Min(value = 1, message = "Số lượt ít nhất là 1")
        @Max(value = 1_000_000, message = "Số lượt tối đa 1.000.000")
        Integer soLuot,

        /** (Lát 5 nâng cấp) true = mã công khai: gắn banner, gợi ý lúc mua. Bỏ trống = mã riêng. */
        Boolean congKhai
) {
}
