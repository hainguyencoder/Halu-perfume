package com.halu.perfume.dto.response;

import com.halu.perfume.model.entity.DanhGia;
import com.halu.perfume.model.enums.LyDoAnDanhGia;

import java.time.LocalDateTime;

/** Đánh giá của chính khách cho một sản phẩm: đang hiện hay bị ẩn (kèm lý do), câu trả lời của cửa hàng. */
public record DanhGiaCuaToiResponse(
        Long id,
        int soSao,
        String noiDung,
        LocalDateTime ngayTao,
        LocalDateTime ngaySua,
        DanhGia.TinhTrang tinhTrang,
        LyDoAnDanhGia lyDoAn,
        String traLoi,
        LocalDateTime ngayTraLoi
) {
    public static DanhGiaCuaToiResponse tu(DanhGia d) {
        return new DanhGiaCuaToiResponse(d.getId(), d.getSoSao(), d.getNoiDung(), d.getNgayTao(), d.getNgaySua(),
                d.tinhTrang(), d.getLyDoAn(), d.getTraLoi(), d.getNgayTraLoi());
    }
}
