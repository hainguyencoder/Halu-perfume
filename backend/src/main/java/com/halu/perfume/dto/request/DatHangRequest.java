package com.halu.perfume.dto.request;

import com.halu.perfume.model.enums.PhuongThuc;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Khách bấm Đặt hàng (UC10, sơ đồ S7): đơn lấy toàn bộ giỏ hàng hiện tại.
 * tongTienDuKien: tổng tiền khách đang thấy trên màn hình; nếu khác số backend tính lại (giá / mã vừa đổi)
 * thì không đặt mà báo 409 để khách xem lại. Bỏ trống thì không so.
 */
public record DatHangRequest(
        @NotNull(message = "Vui lòng chọn địa chỉ giao hàng")
        Long diaChiId,

        @NotNull(message = "Vui lòng chọn cách thanh toán")
        PhuongThuc phuongThuc,

        @Size(max = 40, message = "Mã giảm giá không hợp lệ")
        String maGiamGia,

        @Size(max = 500, message = "Ghi chú tối đa 500 ký tự")
        String ghiChu,

        Long tongTienDuKien
) {
}
