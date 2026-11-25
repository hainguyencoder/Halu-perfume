package com.halu.perfume.dto.response;

/**
 * (Lát 5 nâng cấp 2026-11-20) Một mã công khai gợi ý cho đơn đang mua (giỏ hàng, trang đặt hàng, đơn tại quầy).
 * duDieuKien = tạm tính đã đạt đơn tối thiểu: giamDuKien là số tiền giảm nếu dùng, conThieu = 0.
 * Chưa đủ: giamDuKien = 0, conThieu = số tiền cần mua thêm. totNhat = mã đủ điều kiện giảm nhiều nhất.
 */
public record GoiYMaResponse(
        String ma,
        String moTa,
        boolean duDieuKien,
        long giamDuKien,
        long conThieu,
        boolean totNhat
) {
}
