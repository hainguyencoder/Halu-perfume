package com.halu.perfume.controller;

import com.halu.perfume.dto.request.ThuongHieuRequest;
import com.halu.perfume.dto.response.ThongBaoResponse;
import com.halu.perfume.dto.response.ThuongHieuResponse;
import com.halu.perfume.dto.response.TrangResponse;
import com.halu.perfume.security.NguoiDungHienTai;
import com.halu.perfume.service.ThuongHieuService;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Chủ cửa hàng quản lý thương hiệu (UC12). */
@RestController
@RequestMapping("/api/quan-tri/thuong-hieu")
@PreAuthorize("hasRole('CHU_CUA_HANG')")
@RequiredArgsConstructor
public class QuanTriThuongHieuController {

    private final ThuongHieuService thuongHieuService;

    /** Phân trang (trang đếm từ 0), lọc theo quốc gia. */
    @GetMapping
    public TrangResponse<ThuongHieuResponse> danhSach(
            @RequestParam(required = false) String quocGia,
            @RequestParam(defaultValue = "0") int trang,
            @RequestParam(defaultValue = "10") int kichThuoc) {
        return thuongHieuService.danhSachQuanTri(quocGia, trang, kichThuoc);
    }

    /** Các quốc gia đã nhập, cho ô lọc. */
    @GetMapping("/quoc-gia")
    public List<String> quocGia() {
        return thuongHieuService.danhSachQuocGia();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ThuongHieuResponse tao(Authentication auth, @Valid @RequestBody ThuongHieuRequest req) {
        return thuongHieuService.tao(req, NguoiDungHienTai.id(auth));
    }

    @PutMapping("/{id}")
    public ThuongHieuResponse sua(Authentication auth, @PathVariable Long id, @Valid @RequestBody ThuongHieuRequest req) {
        return thuongHieuService.sua(id, req, NguoiDungHienTai.id(auth));
    }

    @DeleteMapping("/{id}")
    public ThongBaoResponse xoa(Authentication auth, @PathVariable Long id) {
        thuongHieuService.xoa(id, NguoiDungHienTai.id(auth));
        return new ThongBaoResponse("Đã xóa thương hiệu");
    }
}
