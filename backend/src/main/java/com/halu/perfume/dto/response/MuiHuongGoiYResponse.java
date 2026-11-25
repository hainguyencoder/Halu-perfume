package com.halu.perfume.dto.response;

/**
 * (UI-3 nâng cấp 2026-11-25) Một tên trong "danh mục mùi hương" tự gom từ mùi hương chính đã nhập ở các sản phẩm;
 * soSanPham = số sản phẩm đang dùng tên này (để xếp tên hay dùng lên trước).
 */
public record MuiHuongGoiYResponse(String ten, long soSanPham) {
}
