package com.halu.perfume.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Hủy đơn: nhân viên (UC17) hoặc khách tự hủy (UC05, lát 7). Bắt buộc lý do, ghi vào lịch sử đơn. */
public record HuyDonRequest(
        @NotBlank(message = "Vui lòng nhập lý do hủy")
        @Size(max = 300, message = "Lý do tối đa 300 ký tự")
        String lyDo
) {
}
