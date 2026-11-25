package com.halu.perfume.dto.response;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Lát 11 – trang chi tiết một tài khoản (UC14): thông tin, số liệu mua hàng, 5 đơn gần nhất,
 * thaoTac = các nút chủ cửa hàng bấm được (DOI_VAI_TRO, KHOA, MO_KHOA), luuY = điều cần biết trước khi bấm.
 */
public record ChiTietNguoiDungResponse(
        NguoiDungQuanTriResponse nguoiDung,
        ThongKe thongKe,
        List<DonHangTomTatResponse> donGanDay,
        List<String> thaoTac,
        List<String> luuY
) {
    /** tongDaTra = tiền khách đã thật sự trả cửa hàng (đã nhận − đã hoàn). */
    public record ThongKe(long soDon, long soDonHuy, long soDonDaNhan, long soDonDangXuLy, LocalDateTime lanDatGanNhat,
                          long tongDaTra, long soDiaChi, long soDanhGia) {
    }
}
