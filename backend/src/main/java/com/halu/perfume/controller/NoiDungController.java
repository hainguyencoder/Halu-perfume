package com.halu.perfume.controller;

import com.halu.perfume.dto.response.BaiVietResponse;
import com.halu.perfume.dto.response.BaiVietTomTatResponse;
import com.halu.perfume.dto.response.BannerResponse;
import com.halu.perfume.dto.response.TrangResponse;
import com.halu.perfume.model.enums.LoaiBaiViet;
import com.halu.perfume.service.NoiDungService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Nội dung công khai (UC15): banner trang chủ, bài viết, trang chính sách, hỏi đáp. */
@RestController
@RequiredArgsConstructor
public class NoiDungController {

    private final NoiDungService noiDungService;

    @GetMapping("/api/banner")
    public List<BannerResponse> banner() {
        return noiDungService.bannerDangHien();
    }

    /**
     * loai bỏ trống = tin tức, chính sách, giới thiệu (hỏi đáp lấy ở /hoi-dap).
     * tuKhoa: tìm trong tiêu đề + nội dung; sapXep = CU_NHAT thì cũ trước, còn lại mới đăng trước.
     */
    @GetMapping("/api/bai-viet")
    public TrangResponse<BaiVietTomTatResponse> baiViet(@RequestParam(required = false) LoaiBaiViet loai,
                                                        @RequestParam(required = false) String tuKhoa,
                                                        @RequestParam(required = false) String sapXep,
                                                        @RequestParam(defaultValue = "0") int trang,
                                                        @RequestParam(defaultValue = "10") int kichThuoc) {
        return noiDungService.baiVietDangHien(loai, tuKhoa, "CU_NHAT".equals(sapXep), trang, kichThuoc);
    }

    @GetMapping("/api/bai-viet/hoi-dap")
    public List<BaiVietResponse> hoiDap() {
        return noiDungService.hoiDap();
    }

    /** Trang giới thiệu, chính sách cho chân trang. */
    @GetMapping("/api/bai-viet/lien-ket")
    public List<BaiVietTomTatResponse> lienKet() {
        return noiDungService.lienKetChanTrang();
    }

    @GetMapping("/api/bai-viet/{slug}")
    public BaiVietResponse docBaiViet(@PathVariable String slug) {
        return noiDungService.docBaiViet(slug);
    }
}
