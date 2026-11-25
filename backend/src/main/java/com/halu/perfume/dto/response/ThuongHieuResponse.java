package com.halu.perfume.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.halu.perfume.model.entity.ThuongHieu;

/** soSanPham chỉ có ở trang quản trị. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ThuongHieuResponse(Long id, String ten, String quocGia, String logo, Long soSanPham) {

    public static ThuongHieuResponse tu(ThuongHieu th) {
        return tu(th, null);
    }

    public static ThuongHieuResponse tu(ThuongHieu th, Long soSanPham) {
        return new ThuongHieuResponse(th.getId(), th.getTen(), th.getQuocGia(), th.getLogo(), soSanPham);
    }
}
