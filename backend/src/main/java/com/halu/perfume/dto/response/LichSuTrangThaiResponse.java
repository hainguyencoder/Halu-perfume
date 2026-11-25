package com.halu.perfume.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.halu.perfume.model.entity.LichSuTrangThaiDon;
import com.halu.perfume.model.enums.TrangThaiDon;

import java.time.LocalDateTime;

/** Một lần đơn đổi trạng thái. nguoiDoi chỉ trả cho nhân viên (khách không thấy email nhân viên). */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record LichSuTrangThaiResponse(
        TrangThaiDon tuTrangThai,
        TrangThaiDon denTrangThai,
        String nguoiDoi,
        String ghiChu,
        LocalDateTime thoiGian
) {
    public static LichSuTrangThaiResponse tu(LichSuTrangThaiDon ls, boolean hienNguoiDoi) {
        return new LichSuTrangThaiResponse(ls.getTuTrangThai(), ls.getDenTrangThai(),
                hienNguoiDoi ? ls.getNguoiDoi() : null, ls.getGhiChu(), ls.getThoiGian());
    }
}
