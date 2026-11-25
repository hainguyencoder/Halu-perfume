package com.halu.perfume.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Kết quả lập phiếu kho. bienDong = null khi kiểm kê khớp số (không ghi lịch sử).
 * canhBao có khi biến thể đang bán và số bán được ≤ ngưỡng (sắp hết / hết hàng).
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PhieuKhoResponse(
        String thongBao,
        BienDongKhoResponse bienDong,
        TonKhoResponse tonKho,
        String canhBao
) {
}
