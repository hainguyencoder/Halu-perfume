package com.halu.perfume.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/**
 * Một dòng biến thể trong form sản phẩm. id = null là biến thể mới. SKU để trống thì tự tạo từ tên sản phẩm + dung tích.
 * Không có tồn kho: biến thể mới có tồn = 0, nhập kho ở chức năng Tồn kho.
 * (Lát 13) bienTheNguonId: chai nguồn nếu đây là cỡ chiết (R26); để trống = biến thể thường.
 */
public record BienTheRequest(
        Long id,

        /** Bỏ trống = tự tạo "ten-san-pham-khong-dau-<dung tích>" (ví dụ nuoc-hoa-viet-nam-edp-50). */
        @Size(max = 250, message = "SKU tối đa 250 ký tự")
        @Pattern(regexp = "^[A-Za-z0-9._-]*$", message = "SKU chỉ gồm chữ không dấu, số, dấu . _ -")
        String sku,

        @NotNull(message = "Vui lòng nhập dung tích")
        @Min(value = 1, message = "Dung tích phải lớn hơn 0")
        @Max(value = 1000, message = "Dung tích tối đa 1000 ml")
        Integer dungTichMl,

        @NotNull(message = "Vui lòng nhập giá")
        @Positive(message = "Giá phải lớn hơn 0")
        Long gia,

        @PositiveOrZero(message = "Giá khuyến mãi không được âm")
        Long giaKhuyenMai,

        Boolean dangBan,

        Long bienTheNguonId
) {
}
