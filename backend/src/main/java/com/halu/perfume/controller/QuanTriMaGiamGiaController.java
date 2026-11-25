package com.halu.perfume.controller;

import com.halu.perfume.dto.request.MaGiamGiaRequest;
import com.halu.perfume.dto.response.MaGiamGiaResponse;
import com.halu.perfume.dto.response.ThongBaoResponse;
import com.halu.perfume.dto.response.TrangResponse;
import com.halu.perfume.security.NguoiDungHienTai;
import com.halu.perfume.service.MaGiamGiaService;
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

/** Chủ cửa hàng quản lý mã giảm giá (UC13, sơ đồ S12). */
@RestController
@RequestMapping("/api/quan-tri/ma-giam-gia")
@PreAuthorize("hasRole('CHU_CUA_HANG')")
@RequiredArgsConstructor
public class QuanTriMaGiamGiaController {

    private final MaGiamGiaService maGiamGiaService;

    @GetMapping
    public TrangResponse<MaGiamGiaResponse> danhSach(@RequestParam(required = false) String tuKhoa,
                                                     @RequestParam(defaultValue = "0") int trang,
                                                     @RequestParam(defaultValue = "20") int kichThuoc) {
        return maGiamGiaService.danhSach(tuKhoa, trang, kichThuoc);
    }

    /** (Lát 10 nâng cấp) Mã công khai chưa hết hạn, còn lượt – để chọn gắn lên banner. */
    @GetMapping("/cho-banner")
    public List<MaGiamGiaResponse> choBanner() {
        return maGiamGiaService.choBanner();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MaGiamGiaResponse tao(Authentication auth, @Valid @RequestBody MaGiamGiaRequest req) {
        return maGiamGiaService.tao(req, NguoiDungHienTai.id(auth));
    }

    @PutMapping("/{id}")
    public MaGiamGiaResponse sua(Authentication auth, @PathVariable Long id, @Valid @RequestBody MaGiamGiaRequest req) {
        return maGiamGiaService.sua(id, req, NguoiDungHienTai.id(auth));
    }

    @DeleteMapping("/{id}")
    public ThongBaoResponse xoa(Authentication auth, @PathVariable Long id) {
        maGiamGiaService.xoa(id, NguoiDungHienTai.id(auth));
        return new ThongBaoResponse("Đã xóa mã giảm giá");
    }
}
