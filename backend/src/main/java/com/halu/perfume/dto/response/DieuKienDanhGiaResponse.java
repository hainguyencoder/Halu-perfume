package com.halu.perfume.dto.response;

/**
 * Khách đang xem có viết đánh giá cho sản phẩm này được không (S11: đã mua và đã nhận hàng),
 * lyDo khi không được, và đánh giá đã gửi trước đó (null = chưa gửi).
 */
public record DieuKienDanhGiaResponse(
        boolean duocDanhGia,
        String lyDo,
        DanhGiaCuaToiResponse danhGia
) {
}
