package com.halu.perfume.dto.request;

import jakarta.validation.constraints.Size;

/** Lát 9 – NV bán hàng duyệt (hướng dẫn gửi hàng về, tùy chọn) hoặc từ chối (lý do, bắt buộc – kiểm ở service). */
public record PhanHoiDoiTraRequest(
        @Size(max = 1000, message = "Tối đa 1000 ký tự")
        String phanHoi
) {
}
