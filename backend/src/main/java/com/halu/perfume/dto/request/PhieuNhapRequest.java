package com.halu.perfume.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

/**
 * Phiếu nhập kho theo chứng từ NCC (S19c). Mỗi dòng: biến thể + số chai thực nhận (đã đếm, đối chiếu chứng từ).
 * Không có số chứng từ thì ghiChu bắt buộc (ghi nguồn hàng) – kiểm tra ở KhoService.
 */
public record PhieuNhapRequest(
        @NotBlank(message = "Vui lòng nhập nhà cung cấp")
        @Size(max = 150, message = "Nhà cung cấp tối đa 150 ký tự")
        String nhaCungCap,

        @Size(max = 100, message = "Số chứng từ tối đa 100 ký tự")
        String soChungTu,

        @PastOrPresent(message = "Ngày chứng từ không được sau hôm nay")
        LocalDate ngayChungTu,

        @Size(max = 500, message = "Ghi chú tối đa 500 ký tự")
        String ghiChu,

        @NotEmpty(message = "Phiếu nhập phải có ít nhất 1 dòng hàng")
        @Size(max = 50, message = "Một phiếu tối đa 50 dòng hàng")
        List<@Valid @NotNull(message = "Dòng hàng không hợp lệ") MucNhap> muc
) {
    public record MucNhap(
            @NotNull(message = "Vui lòng chọn biến thể")
            Long bienTheId,

            @NotNull(message = "Vui lòng nhập số lượng")
            @Min(value = 1, message = "Số lượng nhập phải từ 1 trở lên")
            @Max(value = 100_000, message = "Số lượng tối đa 100.000")
            Integer soLuong
    ) {
    }
}
