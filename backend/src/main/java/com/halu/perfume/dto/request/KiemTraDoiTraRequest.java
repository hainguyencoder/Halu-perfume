package com.halu.perfume.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Lát 9 – NV kho nhận hàng khách gửi về, kiểm tra từng chai (hoạt động 2.3): mỗi dòng ghi số chai hỏng
 * (0 = nguyên vẹn hết). Chai nguyên vẹn nhập lại kho, chai hỏng ghi hàng hỏng.
 */
public record KiemTraDoiTraRequest(
        @Size(max = 500, message = "Ghi chú tối đa 500 ký tự")
        String ghiChu,

        @NotEmpty(message = "Vui lòng nhập kết quả từng dòng")
        List<@Valid DongKiemTra> muc
) {
    public record DongKiemTra(
            @NotNull(message = "Thiếu dòng đổi trả")
            Long mucDoiTraId,

            @NotNull(message = "Vui lòng nhập số chai hỏng (0 nếu nguyên vẹn)")
            Integer soHong
    ) {
    }
}
