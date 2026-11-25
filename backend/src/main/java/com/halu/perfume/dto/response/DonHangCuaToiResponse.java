package com.halu.perfume.dto.response;

import com.halu.perfume.model.entity.DonHang;
import com.halu.perfume.model.entity.HinhAnh;
import com.halu.perfume.model.entity.MucDonHang;
import com.halu.perfume.model.entity.ThanhToan;
import com.halu.perfume.model.entity.VanDon;
import com.halu.perfume.model.enums.KenhBan;
import com.halu.perfume.model.enums.PhuongThuc;
import com.halu.perfume.model.enums.TrangThaiDon;
import com.halu.perfume.model.enums.TrangThaiTT;
import com.halu.perfume.model.enums.TrangThaiVD;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Lát 7 – một đơn trong "Đơn hàng của tôi" (UC05, S9): vài dòng sản phẩm đầu tiên (kèm ảnh), tổng tiền, trạng thái đơn,
 * tiền, vận đơn. choChuyenKhoan = đơn chuyển khoản còn chờ khách trả tiền (hiện nút "Thanh toán").
 */
public record DonHangCuaToiResponse(
        String maDon,
        KenhBan kenh,
        TrangThaiDon trangThai,
        LocalDateTime ngayDat,
        long tongTien,
        PhuongThuc phuongThuc,
        TrangThaiTT trangThaiTT,
        LocalDateTime hanThanhToan,
        boolean coTheHuy,
        boolean coTheXacNhanNhan,
        boolean choChuyenKhoan,
        int soSanPham,
        List<Dong> muc,
        int soDongKhac,
        String donVi,
        String maVanDon,
        TrangThaiVD trangThaiVD
) {
    /** Số dòng sản phẩm hiện trên thẻ đơn; còn lại ghi "và N sản phẩm khác". */
    private static final int SO_DONG_HIEN = 2;

    public record Dong(String tenSanPham, int dungTichMl, int soLuong, String anh) {
    }

    public static DonHangCuaToiResponse tu(DonHang d) {
        ThanhToan tt = d.getThanhToan();
        VanDon vd = d.getVanDon();
        List<MucDonHang> ds = d.getDanhSachMuc();
        List<Dong> muc = ds.stream().limit(SO_DONG_HIEN)
                .map(m -> new Dong(m.getTenSanPham(), m.getDungTichMl(), m.getSoLuong(),
                        m.getBienThe().getSanPham().anhChinh().map(HinhAnh::getUrl).orElse(null)))
                .toList();
        boolean choCK = tt.getPhuongThuc() == PhuongThuc.CHUYEN_KHOAN && tt.getTrangThai() == TrangThaiTT.CHUA_THANH_TOAN
                && d.getTrangThai() == TrangThaiDon.CHO_XAC_NHAN;
        return new DonHangCuaToiResponse(d.getMaDon(), d.getKenh(), d.getTrangThai(), d.getNgayDat(), d.getTongTien(),
                tt.getPhuongThuc(), tt.getTrangThai(), tt.getHanThanhToan(), d.coTheHuy(), d.coTheXacNhanNhan(), choCK,
                ds.stream().mapToInt(MucDonHang::getSoLuong).sum(), muc, Math.max(0, ds.size() - SO_DONG_HIEN),
                vd == null ? null : vd.getDonVi(), vd == null ? null : vd.getMaVanDon(),
                vd == null ? null : vd.getTrangThai());
    }
}
