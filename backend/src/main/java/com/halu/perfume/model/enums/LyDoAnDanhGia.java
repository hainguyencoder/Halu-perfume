package com.halu.perfume.model.enums;

/**
 * Lý do chủ cửa hàng được phép ẩn một đánh giá (quy định nội dung, hiện công khai ở trang sản phẩm).
 * Cố ý không có lý do "đánh giá xấu / chê sản phẩm": đánh giá thấp nhưng đúng sự thật phải được giữ.
 */
public enum LyDoAnDanhGia {
    /** Chửi bới, xúc phạm, ngôn từ thô tục. */
    XUC_PHAM,
    /** Lộ số điện thoại, địa chỉ, thông tin cá nhân của người khác. */
    THONG_TIN_CA_NHAN,
    /** Quảng cáo, gắn link cửa hàng khác, spam. */
    QUANG_CAO_SPAM,
    /** Không nói về sản phẩm (viết nhầm sản phẩm, nội dung vô nghĩa). */
    KHONG_LIEN_QUAN
}
