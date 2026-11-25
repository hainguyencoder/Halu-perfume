package com.halu.perfume.dto.response;

import com.halu.perfume.model.entity.BaiViet;
import com.halu.perfume.model.enums.LoaiBaiViet;

import java.time.LocalDateTime;

/** Một dòng trong danh sách bài viết: tomTat = khoảng 200 ký tự đầu của nội dung (bỏ ký hiệu ##, -, ---). */
public record BaiVietTomTatResponse(
        Long id,
        String tieuDe,
        String slug,
        LoaiBaiViet loai,
        LocalDateTime ngayDang,
        LocalDateTime ngayCapNhat,
        boolean hienThi,
        String tomTat,
        String anhBia
) {
    private static final int DO_DAI_TOM_TAT = 200;

    public static BaiVietTomTatResponse tu(BaiViet b) {
        return new BaiVietTomTatResponse(b.getId(), b.getTieuDe(), b.getSlug(), b.getLoai(), b.getNgayDang(),
                b.getNgayCapNhat(), b.isHienThi(), tomTat(b.getNoiDung()), b.getAnhBia());
    }

    static String tomTat(String noiDung) {
        if (noiDung == null) {
            return "";
        }
        String s = noiDung.replaceAll("(?m)^\\s*-{3,}\\s*$", " ").replaceAll("(?m)^\\s*(##+|-)\\s+", "").replaceAll("\\s+", " ").trim();
        if (s.length() <= DO_DAI_TOM_TAT) {
            return s;
        }
        int cat = s.lastIndexOf(' ', DO_DAI_TOM_TAT);
        return s.substring(0, cat > 100 ? cat : DO_DAI_TOM_TAT) + "…";
    }
}
