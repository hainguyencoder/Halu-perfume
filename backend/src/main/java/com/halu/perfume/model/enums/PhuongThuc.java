package com.halu.perfume.model.enums;

/** Cách khách trả tiền cho đơn. VNPAY: thanh toán online qua cổng (lát 12; MoMo đã bỏ 2026-12-01). */
public enum PhuongThuc {
    /** Trả tiền mặt cho shipper khi nhận hàng. */
    COD,
    /** Khách tự chuyển khoản bằng app ngân hàng (quét VietQR), nhân viên đối soát sao kê. */
    CHUYEN_KHOAN,
    VNPAY;

    /** Phải trả trước khi giao: quá hạn chưa trả thì đơn tự hủy, nhả hàng. */
    public boolean traTruoc() {
        return this != COD;
    }

    /** Trả qua cổng thanh toán: tiền được cổng báo về tự động (IPN), không đối soát tay. */
    public boolean online() {
        return this == VNPAY;
    }

    public String ten() {
        return switch (this) {
            case COD -> "COD";
            case CHUYEN_KHOAN -> "chuyển khoản";
            case VNPAY -> "VNPay";
        };
    }
}
