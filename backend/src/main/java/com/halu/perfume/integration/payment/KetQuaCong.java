package com.halu.perfume.integration.payment;

import java.time.LocalDateTime;

/**
 * Lát 12 – kết quả một giao dịch do cổng (VNPay / MoMo) báo về, qua IPN hoặc qua API tra cứu.
 *
 * @param tinhTrang  thành công / thất bại / chưa xong (khách chưa trả, đang chờ xác nhận)
 * @param maGiaoDich mã giao dịch phía cổng (vnp_TransactionNo / transId của MoMo); dùng khi hoàn tiền
 * @param soTien     số tiền cổng ghi nhận (VNĐ)
 * @param luc        lúc khách trả xong (theo cổng); null thì lấy giờ hiện tại
 * @param thongBao   mô tả kết quả cho khách / nhân viên đọc (lý do thất bại)
 */
public record KetQuaCong(TinhTrang tinhTrang, String maGiaoDich, long soTien, LocalDateTime luc, String thongBao) {

    public enum TinhTrang { THANH_CONG, THAT_BAI, CHUA_XONG }

    public boolean thanhCong() {
        return tinhTrang == TinhTrang.THANH_CONG;
    }
}
