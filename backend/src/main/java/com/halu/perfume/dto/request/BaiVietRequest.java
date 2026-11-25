package com.halu.perfume.dto.request;

import com.halu.perfume.model.enums.LoaiBaiViet;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Thêm / sửa bài viết. Bỏ trống slug thì tự tạo từ tiêu đề. hienThi = false là bản nháp. */
public record BaiVietRequest(
        @NotBlank(message = "Vui lòng nhập tiêu đề")
        @Size(max = 200, message = "Tiêu đề tối đa 200 ký tự")
        String tieuDe,

        @Size(max = 200, message = "Slug tối đa 200 ký tự")
        String slug,

        @NotNull(message = "Vui lòng chọn loại bài viết")
        LoaiBaiViet loai,

        @NotBlank(message = "Vui lòng nhập nội dung")
        @Size(max = 100000, message = "Nội dung tối đa 100.000 ký tự")
        String noiDung,

        Boolean hienThi
) {
}
