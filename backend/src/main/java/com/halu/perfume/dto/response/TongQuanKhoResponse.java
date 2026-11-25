package com.halu.perfume.dto.response;

/** Số liệu cảnh báo kho cho trang tổng quan (chỉ tính biến thể đang bán). soSapHet đã gồm soHetHang. */
public record TongQuanKhoResponse(int nguongCanhBao, long soBienTheDangBan, long soSapHet, long soHetHang) {
}
