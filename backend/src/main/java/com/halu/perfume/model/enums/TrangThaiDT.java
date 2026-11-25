package com.halu.perfume.model.enums;

import java.util.EnumSet;
import java.util.Set;

/**
 * Trạng thái yêu cầu đổi trả (sơ đồ trạng thái Yêu cầu đổi trả, mục 4 THIET-KE.md).
 * Lát 9 thêm mũi tên DA_DUYET → TU_CHOI: khách không gửi hàng về / hàng gửi về không đúng (chỉ khi kho chưa kiểm tra).
 */
public enum TrangThaiDT {
    CHO_DUYET,
    DA_DUYET,
    TU_CHOI,
    HOAN_TAT;

    public Set<TrangThaiDT> chuyenDuocSang() {
        return switch (this) {
            case CHO_DUYET -> EnumSet.of(DA_DUYET, TU_CHOI);
            case DA_DUYET -> EnumSet.of(HOAN_TAT, TU_CHOI);
            case TU_CHOI, HOAN_TAT -> EnumSet.noneOf(TrangThaiDT.class);
        };
    }

    /** Yêu cầu còn đang xử lý: đơn chưa được chuyển sang HOAN_TAT, khách chưa gửi được yêu cầu mới cho đơn đó. */
    public boolean dangMo() {
        return this == CHO_DUYET || this == DA_DUYET;
    }
}
