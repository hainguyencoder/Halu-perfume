package com.halu.perfume.dto.response;

import com.halu.perfume.model.entity.BaiViet;
import com.halu.perfume.model.enums.LoaiBaiViet;

import java.time.LocalDateTime;

/**
 * Bài viết đầy đủ nội dung (trang đọc bài, hỏi đáp, form sửa).
 * baiTruoc / baiSau: tin tức đăng ngay trước / ngay sau (chỉ có ở trang đọc tin tức, còn lại null).
 */
public record BaiVietResponse(
        Long id,
        String tieuDe,
        String slug,
        LoaiBaiViet loai,
        String noiDung,
        LocalDateTime ngayDang,
        LocalDateTime ngayCapNhat,
        boolean hienThi,
        String anhBia,
        LienKet baiTruoc,
        LienKet baiSau
) {
    /** Tiêu đề + slug của bài bên cạnh. */
    public record LienKet(String tieuDe, String slug) {
        public static LienKet tu(BaiViet b) {
            return b == null ? null : new LienKet(b.getTieuDe(), b.getSlug());
        }
    }

    public static BaiVietResponse tu(BaiViet b) {
        return tu(b, null, null);
    }

    public static BaiVietResponse tu(BaiViet b, BaiViet truoc, BaiViet sau) {
        return new BaiVietResponse(b.getId(), b.getTieuDe(), b.getSlug(), b.getLoai(), b.getNoiDung(),
                b.getNgayDang(), b.getNgayCapNhat(), b.isHienThi(), b.getAnhBia(), LienKet.tu(truoc), LienKet.tu(sau));
    }
}
