package com.halu.perfume.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Thêm / sửa danh mục. Bỏ trống slug thì tự tạo từ tên. choPhepDoiTra bỏ trống = true (lát 13). */
public record DanhMucRequest(
        @NotBlank(message = "Vui lòng nhập tên danh mục")
        @Size(max = 100, message = "Tên danh mục tối đa 100 ký tự")
        String ten,

        @Size(max = 120, message = "Slug tối đa 120 ký tự")
        String slug,

        @Min(value = 0, message = "Thứ tự không được âm")
        @Max(value = 9999, message = "Thứ tự tối đa 9999")
        Integer thuTu,

        Boolean choPhepDoiTra
) {
}
