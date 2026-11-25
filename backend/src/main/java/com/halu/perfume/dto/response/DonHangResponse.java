package com.halu.perfume.dto.response;

import com.halu.perfume.model.entity.DonHang;
import com.halu.perfume.model.enums.KenhBan;
import com.halu.perfume.model.enums.TrangThaiDon;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Chi tiết một đơn hàng. chuyenKhoan chỉ có khi đơn chọn chuyển khoản, chưa nhận tiền và chưa bị hủy.
 * coTheHuy: khách còn tự hủy được (đơn chờ xác nhận) – nút hủy làm ở lát 7.
 * coTheXacNhanNhan: đơn đang giao, khách bấm "Đã nhận được hàng" được.
 */
public record DonHangResponse(
        Long id,
        String maDon,
        KenhBan kenh,
        TrangThaiDon trangThai,
        String nguoiNhan,
        String sdtNhan,
        String diaChiGiao,
        String ghiChu,
        long tamTinh,
        long phiShip,
        long giamGia,
        long tongTien,
        String maGiamGia,
        LocalDateTime ngayDat,
        boolean coTheHuy,
        boolean coTheXacNhanNhan,
        List<MucDonHangResponse> muc,
        ThanhToanResponse thanhToan,
        List<LichSuTrangThaiResponse> lichSu,
        ChuyenKhoanResponse chuyenKhoan,
        /** Có khi kho đã tạo vận đơn (lát 6); khách không thấy phí ship thật. */
        VanDonResponse vanDon
) {
    /**
     * @param hienNguoiDoi true ở trang quản trị (hiện nhân viên nào đổi trạng thái), false ở trang khách
     */
    public static DonHangResponse tu(DonHang d, boolean hienNguoiDoi, ChuyenKhoanResponse chuyenKhoan) {
        return new DonHangResponse(d.getId(), d.getMaDon(), d.getKenh(), d.getTrangThai(), d.getNguoiNhan(),
                d.getSdtNhan(), d.getDiaChiGiao(), d.getGhiChu(), d.getTamTinh(), d.getPhiShip(), d.getGiamGia(),
                d.getTongTien(), d.getMaGiamGia() == null ? null : d.getMaGiamGia().getMa(), d.getNgayDat(),
                d.coTheHuy(), d.coTheXacNhanNhan(),
                d.getDanhSachMuc().stream().map(MucDonHangResponse::tu).toList(),
                ThanhToanResponse.tu(d.getThanhToan()),
                d.getLichSu().stream().map(ls -> LichSuTrangThaiResponse.tu(ls, hienNguoiDoi)).toList(),
                chuyenKhoan,
                VanDonResponse.tu(d.getVanDon(), hienNguoiDoi));
    }
}
