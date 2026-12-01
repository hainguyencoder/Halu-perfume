package com.halu.perfume.dto.response;

import com.halu.perfume.model.entity.DonHang;
import com.halu.perfume.model.entity.YeuCauDoiTra;
import com.halu.perfume.model.enums.BuocDoiTra;
import com.halu.perfume.model.enums.HinhThucDT;
import com.halu.perfume.model.enums.KetQuaKT;
import com.halu.perfume.model.enums.TrangThaiDT;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Lát 9 – chi tiết một yêu cầu đổi trả. Tên nhân viên xử lý (nguoiDuyet, nguoiKiemTra, nguoiHoanTat) và
 * ghi chú kiểm tra nội bộ chỉ trả cho nhân viên; khách nhận null.
 * (Lát 9 nâng cấp 2026-11-20) Tài khoản nhận tiền hoàn khách đã nhập: cả khách và nhân viên đều thấy.
 */
public record YeuCauDoiTraResponse(
        Long id,
        Long donHangId,
        String maDon,
        HinhThucDT hinhThuc,
        TrangThaiDT trangThai,
        BuocDoiTra buoc,
        String lyDo,
        String anh,
        LocalDateTime ngayTao,
        String phanHoi,
        LocalDateTime ngayDuyet,
        KetQuaKT ketQuaKiemTra,
        LocalDateTime ngayKiemTra,
        long giaTriHangTra,
        long soTienHoan,
        String ghiChuHoanTat,
        LocalDateTime ngayHoanTat,
        String maDonDoi,
        Long donDoiId,
        List<MucDoiTraResponse> muc,
        String nguoiDuyet,
        String ghiChuKiemTra,
        String nguoiKiemTra,
        String nguoiHoanTat,
        /** (Nâng cấp 2026-11-26) Phí ship cửa hàng trả cho kiện hàng về – chi phí nội bộ, chỉ nhân viên thấy. */
        Long phiShipHoanVe,
        String nganHangNhan,
        String soTaiKhoanNhan,
        String chuTaiKhoanNhan,
        String anhQrNhan
) {
    public static YeuCauDoiTraResponse tu(YeuCauDoiTra y, boolean choNhanVien) {
        DonHang doi = y.getDonDoi();
        return new YeuCauDoiTraResponse(y.getId(), y.getDonHang().getId(), y.getDonHang().getMaDon(), y.getHinhThuc(),
                y.getTrangThai(), y.buoc(), y.getLyDo(), y.getAnh(), y.getNgayTao(), y.getPhanHoi(), y.getNgayDuyet(),
                y.getKetQuaKiemTra(), y.getNgayKiemTra(), y.giaTriHangTra(), y.getSoTienHoan(), y.getGhiChuHoanTat(),
                y.getNgayHoanTat(), doi == null ? null : doi.getMaDon(), doi == null ? null : doi.getId(),
                y.getDanhSachMuc().stream().map(m -> MucDoiTraResponse.tu(m, choNhanVien)).toList(),
                choNhanVien ? y.getNguoiDuyet() : null,
                choNhanVien ? y.getGhiChuKiemTra() : null,
                choNhanVien ? y.getNguoiKiemTra() : null,
                choNhanVien ? y.getNguoiHoanTat() : null,
                choNhanVien ? y.getPhiShipHoanVe() : null,
                y.getNganHangNhan(), y.getSoTaiKhoanNhan(), y.getChuTaiKhoanNhan(), y.getAnhQrNhan());
    }
}
