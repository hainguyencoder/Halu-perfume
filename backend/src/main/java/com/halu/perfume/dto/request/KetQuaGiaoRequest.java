package com.halu.perfume.dto.request;

import com.halu.perfume.model.enums.TrangThaiVD;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** NV kho cập nhật kết quả giao (S20): chỉ HOAN_VE (bắt buộc lý do); "Đã giao" do khách xác nhận / hệ thống tự xác nhận. */
public record KetQuaGiaoRequest(
        @NotNull(message = "Vui lòng chọn kết quả giao")
        TrangThaiVD ketQua,

        @Size(max = 300, message = "Ghi chú tối đa 300 ký tự")
        String ghiChu
) {
}
