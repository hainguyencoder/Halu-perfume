package com.halu.perfume.dto.response;

import com.halu.perfume.model.entity.DanhGia;
import com.halu.perfume.model.entity.HinhAnh;
import com.halu.perfume.model.entity.NguoiDung;
import com.halu.perfume.model.entity.SanPham;
import com.halu.perfume.model.enums.LyDoAnDanhGia;

import java.time.LocalDateTime;

/** Một dòng ở trang quản lý đánh giá (S14): ai ẩn / hiện lại, lý do ẩn, câu trả lời và người trả lời. */
public record DanhGiaQuanTriResponse(
        Long id,
        int soSao,
        String noiDung,
        LocalDateTime ngayTao,
        LocalDateTime ngaySua,
        DanhGia.TinhTrang tinhTrang,
        LyDoAnDanhGia lyDoAn,
        LocalDateTime ngayXuLy,
        String nguoiXuLy,
        String traLoi,
        LocalDateTime ngayTraLoi,
        String nguoiTraLoi,
        Long sanPhamId,
        String tenSanPham,
        String slug,
        String anhSanPham,
        boolean sanPhamDangBan,
        Long nguoiDungId,
        String hoTen,
        String email,
        boolean taiKhoanHoatDong
) {
    public static DanhGiaQuanTriResponse tu(DanhGia d) {
        SanPham sp = d.getSanPham();
        NguoiDung nd = d.getNguoiDung();
        return new DanhGiaQuanTriResponse(d.getId(), d.getSoSao(), d.getNoiDung(), d.getNgayTao(), d.getNgaySua(),
                d.tinhTrang(), d.getLyDoAn(), d.getNgayXuLy(), d.getNguoiXuLy(),
                d.getTraLoi(), d.getNgayTraLoi(), d.getNguoiTraLoi(),
                sp.getId(), sp.getTen(), sp.getSlug(), sp.anhChinh().map(HinhAnh::getUrl).orElse(null), sp.isDangBan(),
                nd.getId(), nd.getHoTen(), nd.getEmail(), nd.isDangHoatDong());
    }
}
