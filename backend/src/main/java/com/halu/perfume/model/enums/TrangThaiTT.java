package com.halu.perfume.model.enums;

import java.util.EnumSet;
import java.util.Set;

/**
 * Trạng thái tiền của đơn (sơ đồ trạng thái Thanh toán, mục 4 THIET-KE.md).
 * Chỉ chuyển theo đúng mũi tên; chuyển sai thì ThanhToan báo lỗi.
 */
public enum TrangThaiTT {
    CHUA_THANH_TOAN,
    DA_THANH_TOAN,
    CHO_THU_HO,
    DA_DOI_SOAT,
    HOAN_TIEN;

    public Set<TrangThaiTT> chuyenDuocSang() {
        return switch (this) {
            case CHUA_THANH_TOAN -> EnumSet.of(DA_THANH_TOAN, CHO_THU_HO);
            case CHO_THU_HO -> EnumSet.of(DA_DOI_SOAT);
            case DA_THANH_TOAN, DA_DOI_SOAT -> EnumSet.of(HOAN_TIEN);
            case HOAN_TIEN -> EnumSet.noneOf(TrangThaiTT.class);
        };
    }

    /** Tiền đã về cửa hàng thật (dùng cho báo cáo doanh thu, hoàn tiền khi hủy). */
    public boolean daNhanTien() {
        return this == DA_THANH_TOAN || this == DA_DOI_SOAT;
    }
}
