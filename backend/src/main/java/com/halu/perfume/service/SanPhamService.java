package com.halu.perfume.service;

import com.halu.perfume.dto.request.BoLocSanPham;
import com.halu.perfume.dto.response.SanPhamChiTietResponse;
import com.halu.perfume.dto.response.SanPhamTomTatResponse;
import com.halu.perfume.dto.response.TrangResponse;
import com.halu.perfume.exception.NghiepVuException;
import com.halu.perfume.model.entity.SanPham;
import com.halu.perfume.repository.SanPhamDieuKien;
import com.halu.perfume.repository.SanPhamRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Khách tìm kiếm, lọc, xem sản phẩm (UC01, sơ đồ S3). Trang quản trị dùng lại timKiem với congKhai = false. */
@Service
@RequiredArgsConstructor
public class SanPhamService {

    public static final int KICH_THUOC_TOI_DA = 48;

    private final SanPhamRepository sanPhamRepository;

    /**
     * @param congKhai true = trang khách (chỉ sản phẩm đang bán), false = trang quản trị (cả sản phẩm ẩn)
     */
    @Transactional(readOnly = true)
    public TrangResponse<SanPhamTomTatResponse> timKiem(BoLocSanPham boLoc, int trang, int kichThuoc, boolean congKhai) {
        PageRequest phanTrang = PageRequest.of(Math.max(trang, 0),
                Math.clamp(kichThuoc, 1, KICH_THUOC_TOI_DA), sapXep(boLoc.sapXep()));
        return TrangResponse.tu(
                sanPhamRepository.findAll(SanPhamDieuKien.theo(boLoc, congKhai), phanTrang),
                SanPhamTomTatResponse::tu);
    }

    /** Chi tiết theo slug; sản phẩm đang ẩn hoặc không còn biến thể nào đang bán thì khách không xem được. */
    @Transactional(readOnly = true)
    public SanPhamChiTietResponse chiTiet(String slug) {
        SanPham sp = sanPhamRepository.findBySlug(slug)
                .filter(SanPham::isDangBan)
                .filter(SanPham::coBienTheDangBan)
                .orElseThrow(() -> NghiepVuException.khongTimThay("Không tìm thấy sản phẩm hoặc sản phẩm đã ngừng bán"));
        return SanPhamChiTietResponse.congKhai(sp);
    }

    @Transactional(readOnly = true)
    public List<String> nhomHuong() {
        return sanPhamRepository.nhomHuongDangBan();
    }

    /** Sắp theo giá / bán chạy thì SanPhamDieuKien tự sắp (giá ở biến thể, số bán ở mục đơn hàng), ở đây để trống. */
    private static Sort sapXep(BoLocSanPham.SapXep sapXep) {
        if (sapXep == null) {
            return Sort.by(Sort.Order.desc("ngayTao"), Sort.Order.desc("id"));
        }
        return switch (sapXep) {
            case MOI_NHAT -> Sort.by(Sort.Order.desc("ngayTao"), Sort.Order.desc("id"));
            case TEN -> Sort.by(Sort.Order.asc("ten"), Sort.Order.asc("id"));
            case DANH_GIA -> Sort.by(Sort.Order.desc("diemDanhGia"), Sort.Order.desc("soDanhGia"), Sort.Order.desc("id"));
            case GIA_TANG, GIA_GIAM, BAN_CHAY -> Sort.unsorted();
        };
    }
}
