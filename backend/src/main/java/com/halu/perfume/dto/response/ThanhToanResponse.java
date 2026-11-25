package com.halu.perfume.dto.response;

import com.halu.perfume.model.entity.ThanhToan;
import com.halu.perfume.model.enums.PhuongThuc;
import com.halu.perfume.model.enums.TrangThaiTT;

import java.time.LocalDateTime;

/**
 * Tình trạng tiền của đơn. hanThanhToan chỉ có với cách trả trước (chuyển khoản, VNPay, MoMo).
 * Lát 9: soTienHoan (cộng dồn), thoiGianHoan, ghiChuHoan (mã giao dịch hoàn) khi cửa hàng đã trả lại tiền.
 * Lát 12: maGiaoDich (mã giao dịch của cổng / ngân hàng), ketQuaCong (lý do lần trả VNPay / MoMo gần nhất không thành công).
 */
public record ThanhToanResponse(
        PhuongThuc phuongThuc,
        TrangThaiTT trangThai,
        long soTien,
        String noiDungCK,
        LocalDateTime hanThanhToan,
        LocalDateTime thoiGianTT,
        long soTienHoan,
        LocalDateTime thoiGianHoan,
        String ghiChuHoan,
        String maGiaoDich,
        String ketQuaCong
) {
    public static ThanhToanResponse tu(ThanhToan tt) {
        return new ThanhToanResponse(tt.getPhuongThuc(), tt.getTrangThai(), tt.getSoTien(), tt.getNoiDungCK(),
                tt.getHanThanhToan(), tt.getThoiGianTT(), tt.getSoTienHoan(), tt.getThoiGianHoan(), tt.getGhiChuHoan(),
                tt.getMaGiaoDich(), tt.getKetQuaCong());
    }
}
