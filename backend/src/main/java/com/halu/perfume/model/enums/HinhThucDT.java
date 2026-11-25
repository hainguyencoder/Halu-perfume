package com.halu.perfume.model.enums;

/** Khách muốn đổi sang sản phẩm khác hay lấy lại tiền. */
public enum HinhThucDT {
    /** Cửa hàng tạo đơn mới cho biến thể đổi; giá trị hàng trả được trừ vào đơn mới. */
    DOI_HANG,
    /** Cửa hàng trả lại tiền cho khách (chuyển khoản lại; VNPay / MoMo qua cổng ở lát 12). */
    HOAN_TIEN
}
