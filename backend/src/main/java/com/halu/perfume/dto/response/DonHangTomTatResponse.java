package com.halu.perfume.dto.response;

import com.halu.perfume.model.entity.DonHang;
import com.halu.perfume.model.entity.MucDonHang;
import com.halu.perfume.model.entity.ThanhToan;
import com.halu.perfume.model.entity.VanDon;
import com.halu.perfume.model.enums.KenhBan;
import com.halu.perfume.model.enums.PhuongThuc;
import com.halu.perfume.model.enums.TrangThaiDon;
import com.halu.perfume.model.enums.TrangThaiTT;
import com.halu.perfume.model.enums.TrangThaiVD;

import java.time.LocalDateTime;

/** Một dòng trong danh sách đơn ở trang quản trị. soSanPham = tổng số chai. */
public record DonHangTomTatResponse(
        Long id,
        String maDon,
        KenhBan kenh,
        TrangThaiDon trangThai,
        String nguoiNhan,
        String sdtNhan,
        long tongTien,
        PhuongThuc phuongThuc,
        TrangThaiTT trangThaiTT,
        LocalDateTime hanThanhToan,
        LocalDateTime ngayDat,
        int soSanPham,
        String maVanDon,
        TrangThaiVD trangThaiVD
) {
    public static DonHangTomTatResponse tu(DonHang d) {
        ThanhToan tt = d.getThanhToan();
        VanDon vd = d.getVanDon();
        return new DonHangTomTatResponse(d.getId(), d.getMaDon(), d.getKenh(), d.getTrangThai(), d.getNguoiNhan(),
                d.getSdtNhan(), d.getTongTien(), tt.getPhuongThuc(), tt.getTrangThai(), tt.getHanThanhToan(),
                d.getNgayDat(), d.getDanhSachMuc().stream().mapToInt(MucDonHang::getSoLuong).sum(),
                vd == null ? null : vd.getMaVanDon(), vd == null ? null : vd.getTrangThai());
    }
}
