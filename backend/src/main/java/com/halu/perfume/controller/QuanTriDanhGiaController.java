package com.halu.perfume.controller;

import com.halu.perfume.dto.request.AnDanhGiaRequest;
import com.halu.perfume.dto.request.TraLoiDanhGiaRequest;
import com.halu.perfume.dto.response.DanhGiaQuanTriResponse;
import com.halu.perfume.dto.response.TrangResponse;
import com.halu.perfume.model.entity.DanhGia;
import com.halu.perfume.security.NguoiDungHienTai;
import com.halu.perfume.service.DanhGiaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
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
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Chủ cửa hàng quản lý đánh giá (UC15, S14): đánh giá hiện ngay khi khách gửi; ở đây chỉ ẩn khi vi phạm
 * (bắt buộc lý do), hiện lại, trả lời công khai.
 */
@RestController
@RequestMapping("/api/quan-tri/danh-gia")
@PreAuthorize("hasRole('CHU_CUA_HANG')")
@RequiredArgsConstructor
public class QuanTriDanhGiaController {

    private final DanhGiaService danhGiaService;

    @GetMapping
    public TrangResponse<DanhGiaQuanTriResponse> danhSach(
            @RequestParam(required = false) DanhGia.TinhTrang tinhTrang,
            @RequestParam(defaultValue = "false") boolean canTraLoi,
            @RequestParam(required = false) Integer soSao,
            @RequestParam(required = false) String tuKhoa,
            @RequestParam(defaultValue = "0") int trang,
            @RequestParam(defaultValue = "20") int kichThuoc) {
        return danhGiaService.danhSachQuanTri(tinhTrang, canTraLoi, soSao, tuKhoa, trang, kichThuoc);
    }

    /** {DANG_HIEN, DA_AN, CAN_TRA_LOI} */
    @GetMapping("/dem")
    public Map<String, Long> dem() {
        return danhGiaService.dem();
    }

    @PostMapping("/{id}/an")
    public DanhGiaQuanTriResponse an(Authentication auth, @PathVariable Long id, @Valid @RequestBody AnDanhGiaRequest req) {
        return danhGiaService.an(id, req.lyDo(), NguoiDungHienTai.id(auth));
    }

    @PostMapping("/{id}/hien-lai")
    public DanhGiaQuanTriResponse hienLai(Authentication auth, @PathVariable Long id) {
        return danhGiaService.hienLai(id, NguoiDungHienTai.id(auth));
    }

    @PutMapping("/{id}/tra-loi")
    public DanhGiaQuanTriResponse traLoi(Authentication auth, @PathVariable Long id, @Valid @RequestBody TraLoiDanhGiaRequest req) {
        return danhGiaService.traLoi(id, req.noiDung(), NguoiDungHienTai.id(auth));
    }

    @DeleteMapping("/{id}/tra-loi")
    public DanhGiaQuanTriResponse xoaTraLoi(Authentication auth, @PathVariable Long id) {
        return danhGiaService.xoaTraLoi(id, NguoiDungHienTai.id(auth));
    }
}
