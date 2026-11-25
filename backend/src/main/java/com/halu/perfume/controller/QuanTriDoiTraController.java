package com.halu.perfume.controller;

import com.halu.perfume.dto.request.HoanTatDoiTraRequest;
import com.halu.perfume.dto.request.KiemTraDoiTraRequest;
import com.halu.perfume.dto.request.PhanHoiDoiTraRequest;
import com.halu.perfume.dto.response.TrangResponse;
import com.halu.perfume.dto.response.YeuCauDoiTraQuanTriResponse;
import com.halu.perfume.dto.response.YeuCauDoiTraTomTatResponse;
import com.halu.perfume.model.enums.BuocDoiTra;
import com.halu.perfume.model.enums.HinhThucDT;
import com.halu.perfume.security.NguoiDungHienTai;
import com.halu.perfume.service.DoiTraService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Lát 9 – nhân viên xử lý đổi trả, hoàn tiền (UC20, S18, hoạt động 2.3).
 * Xem: NV bán hàng và NV kho. Duyệt / từ chối / hoàn tất: NV bán hàng; kiểm tra hàng về: NV kho
 * (kiểm thêm ở DoiTraService; chủ cửa hàng làm được tất cả qua RoleHierarchy).
 */
@RestController
@RequestMapping("/api/quan-tri/doi-tra")
@PreAuthorize("hasAnyRole('NV_BAN_HANG', 'NV_KHO')")
@RequiredArgsConstructor
public class QuanTriDoiTraController {

    private final DoiTraService doiTraService;

    @GetMapping
    public TrangResponse<YeuCauDoiTraTomTatResponse> danhSach(
            @RequestParam(required = false) BuocDoiTra buoc,
            @RequestParam(required = false) HinhThucDT hinhThuc,
            @RequestParam(required = false) String tuKhoa,
            @RequestParam(defaultValue = "0") int trang,
            @RequestParam(defaultValue = "20") int kichThuoc) {
        return doiTraService.danhSach(buoc, hinhThuc, tuKhoa, trang, kichThuoc);
    }

    @GetMapping("/dem")
    public Map<BuocDoiTra, Long> dem() {
        return doiTraService.dem();
    }

    @GetMapping("/{id}")
    public YeuCauDoiTraQuanTriResponse chiTiet(Authentication auth, @PathVariable Long id) {
        return doiTraService.chiTiet(id, NguoiDungHienTai.id(auth));
    }

    @PostMapping("/{id}/duyet")
    public YeuCauDoiTraQuanTriResponse duyet(Authentication auth, @PathVariable Long id,
                                             @Valid @RequestBody(required = false) PhanHoiDoiTraRequest req) {
        return doiTraService.duyet(id, req == null ? null : req.phanHoi(), NguoiDungHienTai.id(auth));
    }

    @PostMapping("/{id}/tu-choi")
    public YeuCauDoiTraQuanTriResponse tuChoi(Authentication auth, @PathVariable Long id,
                                              @Valid @RequestBody PhanHoiDoiTraRequest req) {
        return doiTraService.tuChoi(id, req.phanHoi(), NguoiDungHienTai.id(auth));
    }

    @PostMapping("/{id}/kiem-tra")
    public YeuCauDoiTraQuanTriResponse kiemTra(Authentication auth, @PathVariable Long id,
                                               @Valid @RequestBody KiemTraDoiTraRequest req) {
        return doiTraService.kiemTra(id, req, NguoiDungHienTai.id(auth));
    }

    /** (Nâng cấp 2026-11-24) Sửa số chai hỏng đã ghi nhầm; ghiChu = lý do sửa (bắt buộc). Kho tự cộng / trừ phần chênh lệch. */
    @PostMapping("/{id}/sua-kiem-tra")
    public YeuCauDoiTraQuanTriResponse suaKiemTra(Authentication auth, @PathVariable Long id,
                                                  @Valid @RequestBody KiemTraDoiTraRequest req) {
        return doiTraService.suaKiemTra(id, req, NguoiDungHienTai.id(auth));
    }

    @PostMapping("/{id}/hoan-tat")
    public YeuCauDoiTraQuanTriResponse hoanTat(Authentication auth, @PathVariable Long id,
                                               @Valid @RequestBody HoanTatDoiTraRequest req) {
        return doiTraService.hoanTat(id, req, NguoiDungHienTai.id(auth));
    }
}
