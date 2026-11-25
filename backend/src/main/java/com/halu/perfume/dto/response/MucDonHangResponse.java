package com.halu.perfume.dto.response;

import com.halu.perfume.model.entity.BienThe;
import com.halu.perfume.model.entity.HinhAnh;
import com.halu.perfume.model.entity.MucDonHang;
import com.halu.perfume.model.entity.SanPham;

/**
 * Một dòng của đơn: tên, dung tích, đơn giá là bản chép lúc đặt; sku, slug, ảnh lấy theo biến thể hiện tại.
 * (Lát 13) doiTraDuoc = false: hàng chiết, hiện nhãn "Không áp dụng đổi trả".
 */
public record MucDonHangResponse(
        Long bienTheId,
        String tenSanPham,
        int dungTichMl,
        String sku,
        String slug,
        String anh,
        long donGia,
        int soLuong,
        long thanhTien,
        boolean doiTraDuoc
) {
    public static MucDonHangResponse tu(MucDonHang m) {
        BienThe bt = m.getBienThe();
        SanPham sp = bt.getSanPham();
        return new MucDonHangResponse(bt.getId(), m.getTenSanPham(), m.getDungTichMl(), bt.getSku(), sp.getSlug(),
                sp.anhChinh().map(HinhAnh::getUrl).orElse(null), m.getDonGia(), m.getSoLuong(), m.thanhTien(),
                m.isDoiTraDuoc());
    }
}
