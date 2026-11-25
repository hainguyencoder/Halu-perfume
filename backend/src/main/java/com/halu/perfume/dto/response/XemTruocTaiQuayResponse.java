package com.halu.perfume.dto.response;

/** Số tiền dự kiến của đơn tại quầy. Mã giảm giá không dùng được thì loiMaGiamGia có nội dung (không báo lỗi). */
public record XemTruocTaiQuayResponse(
        long tamTinh,
        long phiShip,
        long giamGia,
        long tongTien,
        String maGiamGia,
        String moTaGiam,
        String loiMaGiamGia
) {
}
