package com.halu.perfume.controller;

import com.halu.perfume.dto.request.DoiVaiTroRequest;
import com.halu.perfume.dto.request.TaoNhanVienRequest;
import com.halu.perfume.dto.response.ChiTietNguoiDungResponse;
import com.halu.perfume.dto.response.NguoiDungQuanTriResponse;
import com.halu.perfume.dto.response.TrangResponse;
import com.halu.perfume.model.enums.VaiTro;
import com.halu.perfume.repository.NguoiDungDieuKien;
import com.halu.perfume.security.NguoiDungHienTai;
import com.halu.perfume.service.QuanLyNguoiDungService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** Lát 11 – quản lý người dùng, phân quyền (UC14, S13): chỉ chủ cửa hàng. */
@RestController
@RequestMapping("/api/quan-tri/nguoi-dung")
@PreAuthorize("hasRole('CHU_CUA_HANG')")
@RequiredArgsConstructor
public class QuanTriNguoiDungController {

    private final QuanLyNguoiDungService service;

    @GetMapping
    public TrangResponse<NguoiDungQuanTriResponse> danhSach(
            Authentication auth,
            @RequestParam(required = false) NguoiDungDieuKien.Nhom nhom,
            @RequestParam(required = false) VaiTro vaiTro,
            @RequestParam(required = false) String tuKhoa,
            @RequestParam(defaultValue = "0") int trang,
            @RequestParam(defaultValue = "20") int kichThuoc) {
        return service.danhSach(nhom, vaiTro, tuKhoa, trang, kichThuoc, NguoiDungHienTai.id(auth));
    }

    @GetMapping("/dem")
    public Map<String, Long> dem() {
        return service.dem();
    }

    @GetMapping("/{id}")
    public ChiTietNguoiDungResponse chiTiet(Authentication auth, @PathVariable Long id) {
        return service.chiTiet(id, NguoiDungHienTai.id(auth));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ChiTietNguoiDungResponse taoNhanVien(Authentication auth, @Valid @RequestBody TaoNhanVienRequest req) {
        return service.taoNhanVien(req, NguoiDungHienTai.id(auth));
    }

    @PutMapping("/{id}/vai-tro")
    public ChiTietNguoiDungResponse doiVaiTro(Authentication auth, @PathVariable Long id, @Valid @RequestBody DoiVaiTroRequest req) {
        return service.doiVaiTro(id, req.vaiTro(), NguoiDungHienTai.id(auth));
    }

    @PostMapping("/{id}/khoa")
    public ChiTietNguoiDungResponse khoa(Authentication auth, @PathVariable Long id) {
        return service.khoa(id, NguoiDungHienTai.id(auth));
    }

    @PostMapping("/{id}/mo-khoa")
    public ChiTietNguoiDungResponse moKhoa(Authentication auth, @PathVariable Long id) {
        return service.moKhoa(id, NguoiDungHienTai.id(auth));
    }
}
