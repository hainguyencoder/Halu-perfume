package com.halu.perfume.dto.response;

import com.halu.perfume.model.entity.YeuThich;

import java.time.LocalDateTime;

/** Một sản phẩm trong danh sách yêu thích, kèm ngày thích. */
public record YeuThichResponse(LocalDateTime ngayThem, SanPhamTomTatResponse sanPham) {

    public static YeuThichResponse tu(YeuThich yt) {
        return new YeuThichResponse(yt.getNgayThem(), SanPhamTomTatResponse.tu(yt.getSanPham()));
    }
}
