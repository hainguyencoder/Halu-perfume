package com.halu.perfume.controller;

import com.halu.perfume.dto.request.DoiSoatRequest;
import com.halu.perfume.dto.response.DoiSoatResponse;
import com.halu.perfume.dto.response.KetQuaDoiSoatResponse;
import com.halu.perfume.dto.response.TongQuanDoiSoatResponse;
import com.halu.perfume.dto.response.TrangResponse;
import com.halu.perfume.security.NguoiDungHienTai;
import com.halu.perfume.service.DoiSoatService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Đối soát thanh toán chuyển khoản và COD (UC19, sơ đồ S17). NV bán hàng (chủ cửa hàng có qua RoleHierarchy).
 */
@RestController
@RequestMapping("/api/quan-tri/doi-soat")
@PreAuthorize("hasRole('NV_BAN_HANG')")
@RequiredArgsConstructor
public class QuanTriDoiSoatController {

    private final DoiSoatService doiSoatService;

    /** Đơn chờ đối soát. loai = CHUYEN_KHOAN | COD; donVi (chỉ COD): tên đơn vị vận chuyển hoặc TAI_QUAY. */
    @GetMapping
    public TrangResponse<DoiSoatResponse> danhSach(@RequestParam DoiSoatService.Loai loai,
                                                   @RequestParam(required = false) String donVi,
                                                   @RequestParam(required = false) String tuKhoa,
                                                   @RequestParam(defaultValue = "0") int trang,
                                                   @RequestParam(defaultValue = "50") int kichThuoc) {
        return doiSoatService.danhSach(loai, donVi, tuKhoa, trang, kichThuoc);
    }

    @GetMapping("/tong-quan")
    public TongQuanDoiSoatResponse tongQuan() {
        return doiSoatService.tongQuan();
    }

    /** Một lượt đối soát: trả các đơn khớp (đã ghi nhận) và lệch (giữ nguyên, kèm lý do). */
    @PostMapping
    public KetQuaDoiSoatResponse doiSoat(Authentication auth, @Valid @RequestBody DoiSoatRequest req) {
        return doiSoatService.doiSoat(req, NguoiDungHienTai.id(auth));
    }
}
