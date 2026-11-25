package com.halu.perfume.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * (2026-11-20) Nhân viên ghi thay khách lẻ (đơn không gắn tài khoản, khách không tự bấm được) rằng khách đã nhận hàng.
 * nguon: ZALO / FACEBOOK / DIEN_THOAI (khách báo) hoặc TRA_VAN_DON (trang đơn vị vận chuyển báo đã giao); ghiChu tùy chọn.
 */
public record KhachDaNhanRequest(
        @NotBlank(message = "Vui lòng chọn khách báo qua đâu")
        @Pattern(regexp = "ZALO|FACEBOOK|DIEN_THOAI|TRA_VAN_DON", message = "Nguồn không hợp lệ")
        String nguon,

        @Size(max = 200, message = "Ghi chú tối đa 200 ký tự")
        String ghiChu
) {
}
