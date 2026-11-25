package com.halu.perfume.dto.response;

import com.halu.perfume.model.entity.BienDongKho;
import com.halu.perfume.model.entity.BienThe;
import com.halu.perfume.model.entity.PhieuNhap;
import com.halu.perfume.model.entity.SanPham;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Chi tiết phiếu nhập (xem, in). tonSau của từng dòng = tồn thật ngay sau khi nhập dòng đó. */
public record PhieuNhapResponse(
        Long id,
        String maPhieu,
        String nhaCungCap,
        String soChungTu,
        LocalDate ngayChungTu,
        String ghiChu,
        int soDong,
        int tongSoLuong,
        String nguoiLap,
        LocalDateTime thoiGian,
        List<DongNhap> dong
) {
    public record DongNhap(Long bienTheId, Long sanPhamId, String tenSanPham, String thuongHieu, String sku,
                           int dungTichMl, int soLuong, int tonSau) {
        static DongNhap tu(BienDongKho bd) {
            BienThe bt = bd.getBienThe();
            SanPham sp = bt.getSanPham();
            return new DongNhap(bt.getId(), sp.getId(), sp.getTen(), sp.getThuongHieu().getTen(), bt.getSku(),
                    bt.getDungTichMl(), bd.getSoLuong(), bd.getTonSau());
        }
    }

    public static PhieuNhapResponse tu(PhieuNhap p, List<BienDongKho> dong) {
        return new PhieuNhapResponse(p.getId(), p.getMaPhieu(), p.getNhaCungCap(), p.getSoChungTu(), p.getNgayChungTu(),
                p.getGhiChu(), p.getSoDong(), p.getTongSoLuong(), p.getNguoiLap(), p.getThoiGian(),
                dong.stream().map(DongNhap::tu).toList());
    }
}
