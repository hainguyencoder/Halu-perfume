package com.halu.perfume.dto.response;

import com.halu.perfume.model.entity.BienThe;
import com.halu.perfume.model.entity.HinhAnh;
import com.halu.perfume.model.entity.SanPham;

/**
 * Một dòng trên trang tồn kho. conLai = số bán được = tonThuc − dangGiu.
 * tinhTrang: NGUNG_BAN (biến thể hoặc sản phẩm không bán), HET_HANG (conLai = 0),
 * SAP_HET (conLai ≤ ngưỡng cảnh báo), CON_HANG.
 * (Lát 13) chietTuSku: SKU chai nguồn nếu là hàng chiết, null nếu không.
 */
public record TonKhoResponse(
        Long bienTheId,
        Long sanPhamId,
        String tenSanPham,
        String thuongHieu,
        String anh,
        String sku,
        int dungTichMl,
        boolean dangBan,
        int tonThuc,
        int dangGiu,
        int conLai,
        String tinhTrang,
        String chietTuSku
) {
    public static TonKhoResponse tu(BienThe bt, int nguongCanhBao) {
        SanPham sp = bt.getSanPham();
        boolean dangBan = bt.isDangBan() && sp.isDangBan();
        String tinhTrang;
        if (!dangBan) {
            tinhTrang = "NGUNG_BAN";
        } else if (bt.conLai() == 0) {
            tinhTrang = "HET_HANG";
        } else if (bt.conLai() <= nguongCanhBao) {
            tinhTrang = "SAP_HET";
        } else {
            tinhTrang = "CON_HANG";
        }
        return new TonKhoResponse(bt.getId(), sp.getId(), sp.getTen(), sp.getThuongHieu().getTen(),
                sp.anhChinh().map(HinhAnh::getUrl).orElse(null), bt.getSku(), bt.getDungTichMl(), dangBan,
                bt.getTonThuc(), bt.getDangGiu(), bt.conLai(), tinhTrang,
                bt.laHangChiet() ? bt.getBienTheNguon().getSku() : null);
    }
}
