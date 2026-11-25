package com.halu.perfume.dto.response;

import com.halu.perfume.model.entity.BienThe;
import com.halu.perfume.model.entity.HinhAnh;
import com.halu.perfume.model.entity.SanPham;

/** Biến thể đang bán để nhân viên chọn khi tạo đơn tại quầy: giá hiện tại và số còn bán được. */
public record BienTheBanResponse(
        Long bienTheId,
        String tenSanPham,
        String thuongHieu,
        String anh,
        String sku,
        int dungTichMl,
        long gia,
        long giaHienTai,
        int conLai
) {
    public static BienTheBanResponse tu(BienThe bt) {
        SanPham sp = bt.getSanPham();
        return new BienTheBanResponse(bt.getId(), sp.getTen(), sp.getThuongHieu().getTen(),
                sp.anhChinh().map(HinhAnh::getUrl).orElse(null), bt.getSku(), bt.getDungTichMl(), bt.getGia(),
                bt.giaHienTai(), bt.conLai());
    }
}
