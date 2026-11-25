package com.halu.perfume.dto.response;

import com.halu.perfume.model.entity.DonHang;
import com.halu.perfume.model.entity.ThanhToan;
import com.halu.perfume.model.entity.VanDon;
import com.halu.perfume.model.enums.KenhBan;
import com.halu.perfume.model.enums.PhuongThuc;
import com.halu.perfume.model.enums.TrangThaiDon;

import java.time.LocalDateTime;

/**
 * Lát 7 – một đơn chờ đối soát (UC19, S17).
 * Chuyển khoản: soTien phải nhận, noiDungCK (= mã đơn) để dò sao kê, hanThanhToan.
 * COD: đơn vị vận chuyển + mã vận đơn (null = tiền mặt tại quầy), thoiGianThu = lúc shipper / quầy thu tiền.
 */
public record DoiSoatResponse(
        Long donHangId,
        String maDon,
        KenhBan kenh,
        TrangThaiDon trangThai,
        String nguoiNhan,
        String sdtNhan,
        PhuongThuc phuongThuc,
        long soTien,
        String noiDungCK,
        LocalDateTime hanThanhToan,
        LocalDateTime ngayDat,
        LocalDateTime thoiGianThu,
        String donVi,
        String maVanDon
) {
    public static DoiSoatResponse tu(DonHang d) {
        ThanhToan tt = d.getThanhToan();
        VanDon vd = d.getVanDon();
        return new DoiSoatResponse(d.getId(), d.getMaDon(), d.getKenh(), d.getTrangThai(), d.getNguoiNhan(),
                d.getSdtNhan(), tt.getPhuongThuc(), tt.getSoTien(), tt.getNoiDungCK(), tt.getHanThanhToan(),
                d.getNgayDat(), tt.getThoiGianTT(), vd == null ? null : vd.getDonVi(),
                vd == null ? null : vd.getMaVanDon());
    }
}
