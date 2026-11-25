package com.halu.perfume.controller;

import com.halu.perfume.dto.response.TrangThaiYeuThichResponse;
import com.halu.perfume.dto.response.YeuThichResponse;
import com.halu.perfume.security.NguoiDungHienTai;
import com.halu.perfume.service.YeuThichService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Danh sách yêu thích của người đang đăng nhập (UC03, sơ đồ S5). */
@RestController
@RequestMapping("/api/yeu-thich")
@RequiredArgsConstructor
public class YeuThichController {

    private final YeuThichService yeuThichService;

    @GetMapping
    public List<YeuThichResponse> danhSach(Authentication auth) {
        return yeuThichService.danhSach(NguoiDungHienTai.id(auth));
    }

    @GetMapping("/id")
    public List<Long> danhSachId(Authentication auth) {
        return yeuThichService.danhSachId(NguoiDungHienTai.id(auth));
    }

    @PutMapping("/{sanPhamId}")
    public TrangThaiYeuThichResponse thich(Authentication auth, @PathVariable Long sanPhamId) {
        return yeuThichService.thich(NguoiDungHienTai.id(auth), sanPhamId);
    }

    @DeleteMapping("/{sanPhamId}")
    public TrangThaiYeuThichResponse boThich(Authentication auth, @PathVariable Long sanPhamId) {
        return yeuThichService.boThich(NguoiDungHienTai.id(auth), sanPhamId);
    }
}
