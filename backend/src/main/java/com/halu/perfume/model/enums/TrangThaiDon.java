package com.halu.perfume.model.enums;

import java.util.EnumSet;
import java.util.Set;

/**
 * Trạng thái đơn hàng (sơ đồ trạng thái Đơn hàng, mục 4 THIET-KE.md).
 * Chỉ chuyển theo đúng mũi tên; DonHang.doiTrangThai báo lỗi nếu chuyển sai.
 */
public enum TrangThaiDon {
    CHO_XAC_NHAN,
    DA_XAC_NHAN,
    DANG_DONG_GOI,
    DANG_GIAO,
    DA_GIAO,
    HOAN_TAT,
    DA_HUY;

    public Set<TrangThaiDon> chuyenDuocSang() {
        return switch (this) {
            case CHO_XAC_NHAN -> EnumSet.of(DA_XAC_NHAN, DA_HUY);
            case DA_XAC_NHAN -> EnumSet.of(DANG_DONG_GOI, DA_HUY);
            case DANG_DONG_GOI -> EnumSet.of(DANG_GIAO, DA_HUY);
            case DANG_GIAO -> EnumSet.of(DA_GIAO, DA_HUY);
            case DA_GIAO -> EnumSet.of(HOAN_TAT);
            case HOAN_TAT, DA_HUY -> EnumSet.noneOf(TrangThaiDon.class);
        };
    }

    public boolean chuyenDuocSang(TrangThaiDon moi) {
        return chuyenDuocSang().contains(moi);
    }

    /** Hàng của đơn còn đang được giữ trong kho (chưa bàn giao shipper, chưa hủy). */
    public boolean dangGiuHang() {
        return this == CHO_XAC_NHAN || this == DA_XAC_NHAN || this == DANG_DONG_GOI;
    }
}
