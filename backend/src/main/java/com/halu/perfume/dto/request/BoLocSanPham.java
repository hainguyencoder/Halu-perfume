package com.halu.perfume.dto.request;

import com.halu.perfume.model.enums.GioiTinh;
import com.halu.perfume.model.enums.NongDo;

/**
 * Điều kiện tìm sản phẩm (sơ đồ S3). Ô nào null là không lọc theo ô đó.
 * dangBan chỉ dùng ở trang quản trị; trang khách luôn chỉ thấy sản phẩm đang bán.
 */
public record BoLocSanPham(
        String tuKhoa,
        Long danhMucId,
        Long thuongHieuId,
        GioiTinh gioiTinh,
        NongDo nongDo,
        String nhomHuong,
        Long giaTu,
        Long giaDen,
        Boolean conHang,
        Boolean dangBan,
        SapXep sapXep
) {
    public enum SapXep {
        MOI_NHAT,
        GIA_TANG,
        GIA_GIAM,
        TEN,
        /** (Lát 10) Điểm đánh giá cao trước, cùng điểm thì nhiều đánh giá trước. */
        DANH_GIA,
        /** (UI-1) Nhiều chai đã giao tới khách trước (đơn DA_GIAO / HOAN_TAT), chưa bán thì mới trước. */
        BAN_CHAY
    }
}
