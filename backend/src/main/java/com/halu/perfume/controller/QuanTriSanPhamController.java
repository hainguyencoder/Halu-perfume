package com.halu.perfume.controller;

import com.halu.perfume.dto.request.BoLocSanPham;
import com.halu.perfume.dto.request.SanPhamRequest;
import com.halu.perfume.dto.request.TrangThaiBanRequest;
import com.halu.perfume.dto.response.MuiHuongGoiYResponse;
import com.halu.perfume.dto.response.SanPhamChiTietResponse;
import com.halu.perfume.dto.response.SanPhamTomTatResponse;
import com.halu.perfume.dto.response.TrangResponse;
import com.halu.perfume.dto.response.XoaSanPhamResponse;
import com.halu.perfume.model.enums.GioiTinh;
import com.halu.perfume.model.enums.NongDo;
import com.halu.perfume.security.NguoiDungHienTai;
import com.halu.perfume.service.QuanLySanPhamService;
import com.halu.perfume.service.SanPhamService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Chủ cửa hàng quản lý sản phẩm, biến thể, ảnh (UC12, sơ đồ S12, hoạt động 2.4). */
@RestController
@RequestMapping("/api/quan-tri/san-pham")
@PreAuthorize("hasRole('CHU_CUA_HANG')")
@RequiredArgsConstructor
public class QuanTriSanPhamController {

    private final SanPhamService sanPhamService;
    private final QuanLySanPhamService quanLySanPhamService;

    /** Danh sách cả sản phẩm đang ẩn; lọc thêm dangBan = true / false. */
    @GetMapping
    public TrangResponse<SanPhamTomTatResponse> danhSach(
            @RequestParam(required = false) String tuKhoa,
            @RequestParam(required = false) Long danhMucId,
            @RequestParam(required = false) Long thuongHieuId,
            @RequestParam(required = false) GioiTinh gioiTinh,
            @RequestParam(required = false) NongDo nongDo,
            @RequestParam(required = false) Boolean dangBan,
            @RequestParam(required = false) BoLocSanPham.SapXep sapXep,
            @RequestParam(defaultValue = "0") int trang,
            @RequestParam(defaultValue = "20") int kichThuoc) {
        BoLocSanPham boLoc = new BoLocSanPham(tuKhoa, danhMucId, thuongHieuId, gioiTinh, nongDo, null,
                null, null, null, dangBan, sapXep);
        return sanPhamService.timKiem(boLoc, trang, kichThuoc, false);
    }

    /** (UI-3 nâng cấp 2026-11-25) Danh mục mùi hương: tên mùi hương chính đã dùng ở các sản phẩm, hay dùng nhất lên đầu. */
    @GetMapping("/danh-muc-mui-huong")
    public List<MuiHuongGoiYResponse> danhMucMuiHuong() {
        return quanLySanPhamService.danhMucMuiHuong();
    }

    @GetMapping("/{id}")
    public SanPhamChiTietResponse chiTiet(@PathVariable Long id) {
        return quanLySanPhamService.chiTiet(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SanPhamChiTietResponse tao(Authentication auth, @Valid @RequestBody SanPhamRequest req) {
        return quanLySanPhamService.tao(req, NguoiDungHienTai.id(auth));
    }

    @PutMapping("/{id}")
    public SanPhamChiTietResponse sua(Authentication auth, @PathVariable Long id, @Valid @RequestBody SanPhamRequest req) {
        return quanLySanPhamService.sua(id, req, NguoiDungHienTai.id(auth));
    }

    @PatchMapping("/{id}/trang-thai")
    public SanPhamChiTietResponse doiTrangThai(Authentication auth, @PathVariable Long id,
                                               @Valid @RequestBody TrangThaiBanRequest req) {
        return quanLySanPhamService.doiTrangThai(id, req.dangBan(), NguoiDungHienTai.id(auth));
    }

    /** Chưa có đơn, không còn tồn kho → xóa hẳn; ngược lại chỉ ẩn (daXoa = false). */
    @DeleteMapping("/{id}")
    public XoaSanPhamResponse xoa(Authentication auth, @PathVariable Long id) {
        return quanLySanPhamService.xoa(id, NguoiDungHienTai.id(auth));
    }
}
