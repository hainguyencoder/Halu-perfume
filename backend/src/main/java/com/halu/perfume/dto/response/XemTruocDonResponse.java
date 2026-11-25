package com.halu.perfume.dto.response;

/**
 * Số tiền dự kiến của đơn nếu đặt ngay từ giỏ hiện tại (trang đặt hàng).
 * Mã giảm giá không dùng được thì không báo lỗi mà trả loiMaGiamGia (giamGia = 0) để hiện cạnh ô nhập mã.
 * phiShipChuan, mienPhiShipTu để hiện câu "Miễn phí giao hàng cho đơn từ …"; hanThanhToanPhut = thời hạn chuyển khoản / thanh toán online.
 * Lát 12: thanhToanOnline = các cổng cửa hàng đã cấu hình (VNPAY, MOMO); cổng chưa cấu hình thì trang đặt hàng khóa lại.
 */
public record XemTruocDonResponse(
        GioHangResponse gioHang,
        long tamTinh,
        long phiShip,
        long giamGia,
        long tongTien,
        String maGiamGia,
        String moTaGiam,
        String loiMaGiamGia,
        long phiShipChuan,
        long mienPhiShipTu,
        int hanThanhToanPhut,
        java.util.List<com.halu.perfume.model.enums.PhuongThuc> thanhToanOnline
) {
}
