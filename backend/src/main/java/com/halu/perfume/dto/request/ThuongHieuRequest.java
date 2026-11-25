package com.halu.perfume.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Thêm / sửa thương hiệu. Logo là link ảnh trên web (http / https), bỏ trống = không có logo. */
public record ThuongHieuRequest(
        @NotBlank(message = "Vui lòng nhập tên thương hiệu")
        @Size(max = 100, message = "Tên thương hiệu tối đa 100 ký tự")
        String ten,

        @Size(max = 60, message = "Quốc gia tối đa 60 ký tự")
        String quocGia,

        @Size(max = 255, message = "Link logo tối đa 255 ký tự")
        String logo
) {
}
