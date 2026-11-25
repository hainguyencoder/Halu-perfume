package com.halu.perfume.controller;

import com.halu.perfume.dto.request.BoLocSanPham;
import com.halu.perfume.dto.response.DanhGiaSanPhamResponse;
import com.halu.perfume.dto.response.SanPhamChiTietResponse;
import com.halu.perfume.dto.response.SanPhamTomTatResponse;
import com.halu.perfume.dto.response.TrangResponse;
import com.halu.perfume.model.enums.GioiTinh;
import com.halu.perfume.model.enums.NongDo;
import com.halu.perfume.service.DanhGiaService;
import com.halu.perfume.service.SanPhamService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Khách tìm kiếm, lọc, xem chi tiết sản phẩm (UC01, sơ đồ S3) – công khai. */
@RestController
@RequestMapping("/api/san-pham")
@RequiredArgsConstructor
public class SanPhamController {

    private final SanPhamService sanPhamService;
    private final DanhGiaService danhGiaService;

    @GetMapping
    public TrangResponse<SanPhamTomTatResponse> timKiem(
            @RequestParam(required = false) String tuKhoa,
            @RequestParam(required = false) Long danhMucId,
            @RequestParam(required = false) Long thuongHieuId,
            @RequestParam(required = false) GioiTinh gioiTinh,
            @RequestParam(required = false) NongDo nongDo,
            @RequestParam(required = false) String nhomHuong,
            @RequestParam(required = false) Long giaTu,
            @RequestParam(required = false) Long giaDen,
            @RequestParam(required = false) Boolean conHang,
            @RequestParam(required = false) BoLocSanPham.SapXep sapXep,
            @RequestParam(defaultValue = "0") int trang,
            @RequestParam(defaultValue = "12") int kichThuoc) {
        BoLocSanPham boLoc = new BoLocSanPham(tuKhoa, danhMucId, thuongHieuId, gioiTinh, nongDo, nhomHuong,
                giaTu, giaDen, conHang, null, sapXep);
        return sanPhamService.timKiem(boLoc, trang, kichThuoc, true);
    }

    /** Các nhóm hương đang có, để làm bộ lọc. */
    @GetMapping("/nhom-huong")
    public List<String> nhomHuong() {
        return sanPhamService.nhomHuong();
    }

    @GetMapping("/{slug}")
    public SanPhamChiTietResponse chiTiet(@PathVariable String slug) {
        return sanPhamService.chiTiet(slug);
    }

    /** (Lát 10) Đánh giá đã duyệt của sản phẩm, mới nhất trước; soSao = lọc theo số sao. */
    @GetMapping("/{slug}/danh-gia")
    public DanhGiaSanPhamResponse danhGia(@PathVariable String slug,
                                          @RequestParam(required = false) Integer soSao,
                                          @RequestParam(defaultValue = "0") int trang,
                                          @RequestParam(defaultValue = "5") int kichThuoc) {
        return danhGiaService.cuaSanPham(slug, soSao, trang, kichThuoc);
    }
}
