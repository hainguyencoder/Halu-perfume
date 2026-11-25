package com.halu.perfume.dto.request;

import com.halu.perfume.model.enums.GioiTinh;
import com.halu.perfume.model.enums.NongDo;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Form thêm / sửa sản phẩm (sơ đồ hoạt động 2.4): thông tin chung + danh sách biến thể lưu cùng một lần.
 * Khi sửa: biến thể có id được cập nhật, không có id là thêm mới, biến thể cũ không còn trong danh sách là xóa.
 * Ảnh cũng gửi cả danh sách (thay toàn bộ ảnh cũ).
 */
public record SanPhamRequest(
        @NotBlank(message = "Vui lòng nhập tên sản phẩm")
        @Size(max = 200, message = "Tên sản phẩm tối đa 200 ký tự")
        String ten,

        @Size(max = 220, message = "Slug tối đa 220 ký tự")
        String slug,

        @Size(max = 10000, message = "Mô tả tối đa 10000 ký tự")
        String moTa,

        @Size(max = 200, message = "Slogan tối đa 200 ký tự")
        String khauHieu,

        @NotNull(message = "Vui lòng chọn danh mục")
        Long danhMucId,

        @NotNull(message = "Vui lòng chọn thương hiệu")
        Long thuongHieuId,

        @NotNull(message = "Vui lòng chọn nồng độ")
        NongDo nongDo,

        @NotNull(message = "Vui lòng chọn giới tính")
        GioiTinh gioiTinh,

        @Size(max = 100, message = "Nhóm hương tối đa 100 ký tự")
        String nhomHuong,

        @Size(max = 200, message = "Hương đầu tối đa 200 ký tự")
        String huongDau,

        @Size(max = 200, message = "Hương giữa tối đa 200 ký tự")
        String huongGiua,

        @Size(max = 200, message = "Hương cuối tối đa 200 ký tự")
        String huongCuoi,

        Boolean dangBan,

        /** (UI-3 nâng cấp 2026-11-24) Hồ sơ mùi hương kiểu Fragrantica; null = xóa hồ sơ. */
        @Valid
        HoSoMuiHuongRequest hoSoMuiHuong,

        /** Link ảnh trên web, 1–4 ảnh; ảnh đầu tiên là ảnh chính. */
        @NotEmpty(message = "Sản phẩm phải có ít nhất 1 ảnh")
        @Size(max = 4, message = "Mỗi sản phẩm tối đa 4 ảnh")
        List<@NotNull(message = "Vui lòng nhập link ảnh hoặc xóa dòng này")
             @Size(max = 255, message = "Link ảnh tối đa 255 ký tự") String> hinhAnh,

        @NotEmpty(message = "Sản phẩm phải có ít nhất 1 biến thể")
        @Size(max = 20, message = "Tối đa 20 biến thể")
        List<@Valid @NotNull(message = "Biến thể không hợp lệ") BienTheRequest> bienThe
) {
}
