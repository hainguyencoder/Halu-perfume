package com.halu.perfume.dto.response;

import com.halu.perfume.model.enums.PhuongThuc;

/** Lát 12: link trang thanh toán của cổng; frontend chuyển khách sang link này (S8). */
public record ThanhToanOnlineResponse(String maDon, PhuongThuc phuongThuc, String payUrl) {
}
