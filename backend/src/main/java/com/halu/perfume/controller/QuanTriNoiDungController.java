package com.halu.perfume.controller;

import com.halu.perfume.dto.request.BaiVietRequest;
import com.halu.perfume.dto.request.BannerRequest;
import com.halu.perfume.dto.response.BaiVietResponse;
import com.halu.perfume.dto.response.BaiVietTomTatResponse;
import com.halu.perfume.dto.response.BannerResponse;
import com.halu.perfume.dto.response.ThongBaoResponse;
import com.halu.perfume.dto.response.TrangResponse;
import com.halu.perfume.model.enums.LoaiBaiViet;
import com.halu.perfume.security.NguoiDungHienTai;
import com.halu.perfume.service.NoiDungService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/** Chủ cửa hàng quản lý banner, bài viết, trang chính sách, hỏi đáp (UC15, S14). */
@RestController
@RequestMapping("/api/quan-tri")
@PreAuthorize("hasRole('CHU_CUA_HANG')")
@RequiredArgsConstructor
public class QuanTriNoiDungController {

    private final NoiDungService noiDungService;

    // ===== Banner =====

    @GetMapping("/banner")
    public List<BannerResponse> danhSachBanner() {
        return noiDungService.danhSachBanner();
    }

    /** multipart: ô "banner" (JSON) + ô "anh" (bắt buộc). */
    @PostMapping(value = "/banner", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public BannerResponse taoBanner(Authentication auth, @Valid @RequestPart("banner") BannerRequest req,
                                    @RequestPart(value = "anh", required = false) MultipartFile anh) {
        return noiDungService.taoBanner(req, anh, NguoiDungHienTai.id(auth));
    }

    /** multipart: ô "banner" (JSON) + ô "anh" (tùy chọn, bỏ trống = giữ ảnh cũ). */
    @PutMapping(value = "/banner/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public BannerResponse suaBanner(Authentication auth, @PathVariable Long id,
                                    @Valid @RequestPart("banner") BannerRequest req,
                                    @RequestPart(value = "anh", required = false) MultipartFile anh) {
        return noiDungService.suaBanner(id, req, anh, NguoiDungHienTai.id(auth));
    }

    /** Sửa không đổi ảnh (ví dụ bật / tắt hiển thị, đổi thứ tự). */
    @PutMapping(value = "/banner/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public BannerResponse suaBannerJson(Authentication auth, @PathVariable Long id, @Valid @RequestBody BannerRequest req) {
        return noiDungService.suaBanner(id, req, null, NguoiDungHienTai.id(auth));
    }

    @DeleteMapping("/banner/{id}")
    public ThongBaoResponse xoaBanner(Authentication auth, @PathVariable Long id) {
        noiDungService.xoaBanner(id, NguoiDungHienTai.id(auth));
        return new ThongBaoResponse("Đã xóa banner");
    }

    // ===== Bài viết =====

    @GetMapping("/bai-viet")
    public TrangResponse<BaiVietTomTatResponse> danhSachBaiViet(@RequestParam(required = false) LoaiBaiViet loai,
                                                               @RequestParam(required = false) Boolean hienThi,
                                                               @RequestParam(required = false) String tuKhoa,
                                                               @RequestParam(defaultValue = "0") int trang,
                                                               @RequestParam(defaultValue = "20") int kichThuoc) {
        return noiDungService.danhSachBaiViet(loai, hienThi, tuKhoa, trang, kichThuoc);
    }

    @GetMapping("/bai-viet/{id}")
    public BaiVietResponse chiTietBaiViet(@PathVariable Long id) {
        return noiDungService.chiTietQuanTri(id);
    }

    @PostMapping("/bai-viet")
    @ResponseStatus(HttpStatus.CREATED)
    public BaiVietResponse taoBaiViet(Authentication auth, @Valid @RequestBody BaiVietRequest req) {
        return noiDungService.taoBaiViet(req, NguoiDungHienTai.id(auth));
    }

    @PutMapping("/bai-viet/{id}")
    public BaiVietResponse suaBaiViet(Authentication auth, @PathVariable Long id, @Valid @RequestBody BaiVietRequest req) {
        return noiDungService.suaBaiViet(id, req, NguoiDungHienTai.id(auth));
    }

    /** multipart: ô "anh" (JPG / PNG / WEBP) – đặt hoặc thay ảnh bìa (UI-4). */
    @PostMapping(value = "/bai-viet/{id}/anh-bia", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public BaiVietResponse doiAnhBia(Authentication auth, @PathVariable Long id,
                                     @RequestPart(value = "anh", required = false) MultipartFile anh) {
        return noiDungService.doiAnhBia(id, anh, NguoiDungHienTai.id(auth));
    }

    @DeleteMapping("/bai-viet/{id}/anh-bia")
    public BaiVietResponse xoaAnhBia(Authentication auth, @PathVariable Long id) {
        return noiDungService.xoaAnhBia(id, NguoiDungHienTai.id(auth));
    }

    @DeleteMapping("/bai-viet/{id}")
    public ThongBaoResponse xoaBaiViet(Authentication auth, @PathVariable Long id) {
        noiDungService.xoaBaiViet(id, NguoiDungHienTai.id(auth));
        return new ThongBaoResponse("Đã xóa bài viết");
    }
}
