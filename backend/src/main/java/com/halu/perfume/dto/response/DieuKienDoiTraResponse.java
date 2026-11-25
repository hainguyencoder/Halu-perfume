package com.halu.perfume.dto.response;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Lát 9 – đơn của khách có đổi trả được không (S10: đơn đã giao, còn hạn), hạn đổi trả, mỗi dòng còn trả được
 * bao nhiêu chai (đã mua − đã yêu cầu ở các yêu cầu chưa bị từ chối), và các yêu cầu đã gửi cho đơn.
 * lyDoKhongDuoc = null khi coTheYeuCau.
 * (Lát 9 nâng cấp 2026-11-20) canTaiKhoanHoan: đơn COD / chuyển khoản – chọn hoàn tiền thì khách phải nhập tài khoản
 * nhận tiền (hoặc ảnh QR); đơn VNPay / MoMo hoàn qua cổng nên false.
 * (Lát 13) Dòng doiTraDuoc = false (hàng chiết) có conTraDuoc = 0, hiện "Không áp dụng đổi trả".
 */
public record DieuKienDoiTraResponse(
        boolean coTheYeuCau,
        String lyDoKhongDuoc,
        int soNgayDoiTra,
        LocalDateTime ngayNhanHang,
        LocalDateTime hanDoiTra,
        List<Dong> muc,
        List<YeuCauDoiTraTomTatResponse> yeuCau,
        boolean canTaiKhoanHoan
) {
    public record Dong(
            Long mucDonHangId,
            String tenSanPham,
            int dungTichMl,
            String anh,
            long donGia,
            int daMua,
            int daYeuCau,
            int conTraDuoc,
            boolean doiTraDuoc
    ) {
    }
}
