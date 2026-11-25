package com.halu.perfume.dto.response;

import com.halu.perfume.model.entity.Banner;
import com.halu.perfume.model.entity.MaGiamGia;

import java.time.LocalDate;

/**
 * Banner trang chủ. (Lát 10 nâng cấp 2026-11-20) Gắn mã giảm giá: maGiamGiaId, maGiamGia (mã), moTaMa;
 * lyDoAn ≠ null khi banner đang tự ẩn vì mã hết hiệu lực (chỉ trang quản trị thấy, trang chủ không trả banner đó).
 */
public record BannerResponse(Long id, String tieuDe, String anh, String lienKet, int thuTu, boolean hienThi,
                             Long maGiamGiaId, String maGiamGia, String moTaMa, String lyDoAn) {

    public static BannerResponse tu(Banner b, LocalDate homNay) {
        MaGiamGia m = b.getMaGiamGia();
        return new BannerResponse(b.getId(), b.getTieuDe(), b.getAnh(), b.getLienKet(), b.getThuTu(), b.isHienThi(),
                m == null ? null : m.getId(), m == null ? null : m.getMa(),
                m == null ? null : MaGiamGiaResponse.moTa(m), b.lyDoAn(homNay));
    }
}
