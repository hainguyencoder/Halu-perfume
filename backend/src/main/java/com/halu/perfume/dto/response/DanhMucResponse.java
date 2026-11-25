package com.halu.perfume.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.halu.perfume.model.entity.DanhMuc;

/**
 * soSanPham chỉ có ở trang quản trị (đếm cả sản phẩm đang ẩn).
 * (Lát 13) choPhepDoiTra = false: hàng chiết, trang chi tiết sản phẩm hiện "không áp dụng đổi trả".
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record DanhMucResponse(Long id, String ten, String slug, int thuTu, boolean choPhepDoiTra, Long soSanPham) {

    public static DanhMucResponse tu(DanhMuc dm) {
        return tu(dm, null);
    }

    public static DanhMucResponse tu(DanhMuc dm, Long soSanPham) {
        return new DanhMucResponse(dm.getId(), dm.getTen(), dm.getSlug(), dm.getThuTu(), dm.isChoPhepDoiTra(), soSanPham);
    }
}
