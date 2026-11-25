package com.halu.perfume.model.enums;

/**
 * Bước xử lý của yêu cầu đổi trả, suy ra từ trạng thái + đã kiểm tra hay chưa (không lưu CSDL).
 * Dùng cho các thẻ ở trang quản trị: ai cần làm gì tiếp theo.
 */
public enum BuocDoiTra {
    /** NV bán hàng duyệt / từ chối. */
    CHO_DUYET,
    /** Đã duyệt, chờ khách gửi hàng về và NV kho kiểm tra. */
    CHO_KIEM_TRA,
    /** Kho đã kiểm tra, NV bán hàng hoàn tiền / tạo đơn đổi rồi bấm Hoàn tất. */
    CHO_HOAN_TAT,
    HOAN_TAT,
    TU_CHOI
}
