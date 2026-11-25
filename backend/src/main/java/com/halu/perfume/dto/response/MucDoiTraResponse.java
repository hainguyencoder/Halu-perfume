package com.halu.perfume.dto.response;

import com.halu.perfume.model.entity.BienThe;
import com.halu.perfume.model.entity.HinhAnh;
import com.halu.perfume.model.entity.MucDoiTra;
import com.halu.perfume.model.entity.MucDonHang;

/**
 * Một dòng của yêu cầu đổi trả: chai nào (tên, dung tích, giá đã mua), bao nhiêu chai, kho thấy hỏng bao nhiêu
 * (null = chưa kiểm tra). giaHienTai, conLai (chỉ cho nhân viên) để chọn sẵn hàng đổi cùng loại.
 */
public record MucDoiTraResponse(
        Long id,
        Long mucDonHangId,
        Long bienTheId,
        String tenSanPham,
        int dungTichMl,
        String sku,
        String anh,
        long donGia,
        int soLuong,
        Integer soHong,
        Long giaHienTai,
        Integer conLai
) {
    public static MucDoiTraResponse tu(MucDoiTra m, boolean choNhanVien) {
        MucDonHang md = m.getMucDonHang();
        BienThe bt = md.getBienThe();
        return new MucDoiTraResponse(m.getId(), md.getId(), bt.getId(), md.getTenSanPham(), md.getDungTichMl(),
                bt.getSku(), bt.getSanPham().anhChinh().map(HinhAnh::getUrl).orElse(null), md.getDonGia(),
                m.getSoLuong(), m.getSoHong(),
                choNhanVien ? bt.giaHienTai() : null,
                choNhanVien ? bt.conLai() : null);
    }
}
