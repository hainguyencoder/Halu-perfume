package com.halu.perfume.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Thêm / sửa banner (ảnh gửi riêng ở ô "anh" của multipart). lienKet bỏ trống = banner không bấm được. */
public record BannerRequest(
        @NotBlank(message = "Vui lòng nhập tiêu đề banner")
        @Size(max = 150, message = "Tiêu đề tối đa 150 ký tự")
        String tieuDe,

        @Size(max = 500, message = "Liên kết tối đa 500 ký tự")
        String lienKet,

        @Min(value = 0, message = "Thứ tự không được âm")
        @Max(value = 9999, message = "Thứ tự tối đa 9999")
        Integer thuTu,

        Boolean hienThi,

        /** (Lát 10 nâng cấp) Mã giảm giá công khai quảng cáo trên banner; bỏ trống = banner thường. */
        Long maGiamGiaId
) {
}
