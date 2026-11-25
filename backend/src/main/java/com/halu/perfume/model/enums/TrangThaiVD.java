package com.halu.perfume.model.enums;

import java.util.EnumSet;
import java.util.Set;

/**
 * Trạng thái vận đơn (sơ đồ trạng thái Vận đơn, mục 4 THIET-KE.md).
 * CHO_LAY → DANG_GIAO (bàn giao shipper) → DA_GIAO (khách nhận) hoặc HOAN_VE (giao thất bại).
 * Hàng hoàn về tới kho thì đơn chuyển DA_HUY và hàng được nhập lại kho (vận đơn giữ HOAN_VE).
 */
public enum TrangThaiVD {
    CHO_LAY,
    DANG_GIAO,
    DA_GIAO,
    HOAN_VE;

    public Set<TrangThaiVD> chuyenDuocSang() {
        return switch (this) {
            case CHO_LAY -> EnumSet.of(DANG_GIAO);
            case DANG_GIAO -> EnumSet.of(DA_GIAO, HOAN_VE);
            case DA_GIAO, HOAN_VE -> EnumSet.noneOf(TrangThaiVD.class);
        };
    }
}
