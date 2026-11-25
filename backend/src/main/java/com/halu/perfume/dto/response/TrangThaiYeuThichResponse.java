package com.halu.perfume.dto.response;

/** Kết quả bấm trái tim: sản phẩm đang được thích hay không. */
public record TrangThaiYeuThichResponse(Long sanPhamId, boolean daThich) {
}
