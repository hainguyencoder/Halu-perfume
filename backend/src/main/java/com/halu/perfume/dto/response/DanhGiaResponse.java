package com.halu.perfume.dto.response;

import com.halu.perfume.model.entity.DanhGia;

import java.time.LocalDateTime;

/**
 * Một đánh giá hiện công khai ở trang sản phẩm (không lộ email). Ai viết cũng là khách đã mua hàng.
 * traLoi = câu trả lời của cửa hàng (hiện dưới tên "HALU Perfume", không lộ nhân viên), null = chưa trả lời.
 */
public record DanhGiaResponse(
        Long id,
        String hoTen,
        int soSao,
        String noiDung,
        LocalDateTime ngayTao,
        LocalDateTime ngaySua,
        String traLoi,
        LocalDateTime ngayTraLoi
) {
    public static DanhGiaResponse tu(DanhGia d) {
        return new DanhGiaResponse(d.getId(), d.getNguoiDung().getHoTen(), d.getSoSao(), d.getNoiDung(),
                d.getNgayTao(), d.getNgaySua(), d.getTraLoi(), d.getNgayTraLoi());
    }
}
