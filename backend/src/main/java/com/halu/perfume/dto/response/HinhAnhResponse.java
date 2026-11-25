package com.halu.perfume.dto.response;

import com.halu.perfume.model.entity.HinhAnh;

public record HinhAnhResponse(Long id, String url, int thuTu, boolean laAnhChinh) {

    public static HinhAnhResponse tu(HinhAnh a) {
        return new HinhAnhResponse(a.getId(), a.getUrl(), a.getThuTu(), a.isLaAnhChinh());
    }
}
