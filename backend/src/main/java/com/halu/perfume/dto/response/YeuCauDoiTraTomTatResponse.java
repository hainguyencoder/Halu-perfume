package com.halu.perfume.dto.response;

import com.halu.perfume.model.entity.DonHang;
import com.halu.perfume.model.entity.YeuCauDoiTra;
import com.halu.perfume.model.enums.BuocDoiTra;
import com.halu.perfume.model.enums.HinhThucDT;
import com.halu.perfume.model.enums.TrangThaiDT;

import java.time.LocalDateTime;

/** Lát 9 – một dòng trong danh sách yêu cầu đổi trả (của khách hoặc trang quản trị). soSanPham = tổng số chai trả. */
public record YeuCauDoiTraTomTatResponse(
        Long id,
        Long donHangId,
        String maDon,
        String nguoiNhan,
        String sdtNhan,
        HinhThucDT hinhThuc,
        TrangThaiDT trangThai,
        BuocDoiTra buoc,
        String lyDo,
        int soSanPham,
        long giaTriHangTra,
        long soTienHoan,
        String maDonDoi,
        LocalDateTime ngayTao
) {
    public static YeuCauDoiTraTomTatResponse tu(YeuCauDoiTra y) {
        DonHang d = y.getDonHang();
        String lyDo = y.getLyDo().length() > 120 ? y.getLyDo().substring(0, 117) + "..." : y.getLyDo();
        return new YeuCauDoiTraTomTatResponse(y.getId(), d.getId(), d.getMaDon(), d.getNguoiNhan(), d.getSdtNhan(),
                y.getHinhThuc(), y.getTrangThai(), y.buoc(), lyDo, y.tongSoLuong(), y.giaTriHangTra(),
                y.getSoTienHoan(), y.getDonDoi() == null ? null : y.getDonDoi().getMaDon(), y.getNgayTao());
    }
}
