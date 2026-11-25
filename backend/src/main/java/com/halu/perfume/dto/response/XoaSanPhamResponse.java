package com.halu.perfume.dto.response;

/** Kết quả bấm Xóa: daXoa = false nghĩa là sản phẩm chỉ được ẩn (đã có đơn hàng hoặc còn tồn kho). */
public record XoaSanPhamResponse(boolean daXoa, String thongBao) {
}
