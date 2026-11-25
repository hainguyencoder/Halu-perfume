package com.halu.perfume.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.halu.perfume.model.entity.BienThe;

/**
 * Biến thể trả ra API. Số liệu kho (tonThuc, dangGiu, conLai) chỉ có ở trang quản trị;
 * khách chỉ thấy conHang. (Lát 13) bienTheNguonId / nguonSku / nguonTen: chai nguồn của cỡ chiết, chỉ ở quản trị.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record BienTheResponse(
        Long id,
        String sku,
        int dungTichMl,
        long gia,
        Long giaKhuyenMai,
        long giaHienTai,
        boolean dangBan,
        boolean conHang,
        Integer tonThuc,
        Integer dangGiu,
        Integer conLai,
        Long bienTheNguonId,
        String nguonSku,
        String nguonTen
) {
    public static BienTheResponse congKhai(BienThe bt) {
        return new BienTheResponse(bt.getId(), bt.getSku(), bt.getDungTichMl(), bt.getGia(),
                bt.dangKhuyenMai() ? bt.getGiaKhuyenMai() : null, bt.giaHienTai(), bt.isDangBan(), bt.conHang(),
                null, null, null, null, null, null);
    }

    public static BienTheResponse quanTri(BienThe bt) {
        BienThe nguon = bt.getBienTheNguon();
        return new BienTheResponse(bt.getId(), bt.getSku(), bt.getDungTichMl(), bt.getGia(),
                bt.getGiaKhuyenMai(), bt.giaHienTai(), bt.isDangBan(), bt.conHang(),
                bt.getTonThuc(), bt.getDangGiu(), bt.conLai(),
                nguon == null ? null : nguon.getId(),
                nguon == null ? null : nguon.getSku(),
                nguon == null ? null : nguon.getSanPham().getTen() + " " + nguon.getDungTichMl() + "ml");
    }
}
