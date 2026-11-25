package com.halu.perfume.controller;

import com.halu.perfume.dto.request.DanhMucRequest;
import com.halu.perfume.dto.response.DanhMucResponse;
import com.halu.perfume.dto.response.ThongBaoResponse;
import com.halu.perfume.security.NguoiDungHienTai;
import com.halu.perfume.service.DanhMucService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Chủ cửa hàng quản lý danh mục (UC12). */
@RestController
@RequestMapping("/api/quan-tri/danh-muc")
@PreAuthorize("hasRole('CHU_CUA_HANG')")
@RequiredArgsConstructor
public class QuanTriDanhMucController {

    private final DanhMucService danhMucService;

    @GetMapping
    public List<DanhMucResponse> danhSach() {
        return danhMucService.danhSachQuanTri();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DanhMucResponse tao(Authentication auth, @Valid @RequestBody DanhMucRequest req) {
        return danhMucService.tao(req, NguoiDungHienTai.id(auth));
    }

    @PutMapping("/{id}")
    public DanhMucResponse sua(Authentication auth, @PathVariable Long id, @Valid @RequestBody DanhMucRequest req) {
        return danhMucService.sua(id, req, NguoiDungHienTai.id(auth));
    }

    @DeleteMapping("/{id}")
    public ThongBaoResponse xoa(Authentication auth, @PathVariable Long id) {
        danhMucService.xoa(id, NguoiDungHienTai.id(auth));
        return new ThongBaoResponse("Đã xóa danh mục");
    }
}
