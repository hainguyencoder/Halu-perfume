package com.halu.perfume.model.enums;

/** Cách tính tiền giảm của mã giảm giá. */
public enum LoaiGiam {
    /** Giảm theo % tạm tính (giaTri = 1..100), có thể giới hạn bằng giamToiDa. */
    PHAN_TRAM,
    /** Giảm một số tiền cố định (giaTri = số VNĐ). */
    SO_TIEN
}
