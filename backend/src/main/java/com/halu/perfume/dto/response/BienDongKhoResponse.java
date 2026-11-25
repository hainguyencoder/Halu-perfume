package com.halu.perfume.dto.response;

import com.halu.perfume.model.entity.BienDongKho;
import com.halu.perfume.model.entity.BienThe;
import com.halu.perfume.model.enums.LoaiBienDong;

import java.time.LocalDateTime;

/** Một dòng lịch sử kho. maPhieu: mã phiếu chiết (lát 13), loại khác là null. soLuong có dấu (+ tăng, − giảm); tonSau = tồn thật sau lần thay đổi. */
public record BienDongKhoResponse(
        Long id,
        Long bienTheId,
        String sku,
        String tenSanPham,
        int dungTichMl,
        LoaiBienDong loai,
        String maPhieu,
        int soLuong,
        int tonSau,
        String ghiChu,
        String anh,
        String nguoiThucHien,
        LocalDateTime thoiGian
) {
    public static BienDongKhoResponse tu(BienDongKho bd) {
        BienThe bt = bd.getBienThe();
        return new BienDongKhoResponse(bd.getId(), bt.getId(), bt.getSku(), bt.getSanPham().getTen(),
                bt.getDungTichMl(), bd.getLoai(), bd.getMaPhieu(), bd.getSoLuong(), bd.getTonSau(), bd.getGhiChu(), bd.getAnh(),
                bd.getNguoiThucHien(), bd.getThoiGian());
    }
}
