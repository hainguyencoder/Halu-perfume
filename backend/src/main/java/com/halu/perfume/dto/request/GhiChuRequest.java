package com.halu.perfume.dto.request;

import jakarta.validation.constraints.Size;

/** Ghi chú tùy chọn kèm một thao tác trên đơn (ví dụ kho nhận lại hàng hoàn). */
public record GhiChuRequest(
        @Size(max = 300, message = "Ghi chú tối đa 300 ký tự")
        String ghiChu
) {
}
