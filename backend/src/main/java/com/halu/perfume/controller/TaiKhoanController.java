package com.halu.perfume.controller;

import com.halu.perfume.dto.request.CapNhatThongTinRequest;
import com.halu.perfume.dto.request.DoiMatKhauRequest;
import com.halu.perfume.dto.response.NguoiDungResponse;
import com.halu.perfume.dto.response.DoiMatKhauResponse;
import com.halu.perfume.security.NguoiDungHienTai;
import com.halu.perfume.service.TaiKhoanService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Tài khoản của chính người đang đăng nhập (mọi vai trò). */
@RestController
@RequestMapping("/api/tai-khoan")
@RequiredArgsConstructor
public class TaiKhoanController {

    private final TaiKhoanService taiKhoanService;

    @GetMapping("/toi")
    public NguoiDungResponse thongTinCuaToi(Authentication auth) {
        return taiKhoanService.layThongTin(NguoiDungHienTai.id(auth));
    }

    @PutMapping("/toi")
    public NguoiDungResponse capNhatThongTin(Authentication auth, @Valid @RequestBody CapNhatThongTinRequest req) {
        return taiKhoanService.capNhatThongTin(NguoiDungHienTai.id(auth), req);
    }

    @PutMapping("/mat-khau")
    public DoiMatKhauResponse doiMatKhau(Authentication auth, @Valid @RequestBody DoiMatKhauRequest req) {
        return taiKhoanService.doiMatKhau(NguoiDungHienTai.id(auth), req);
    }
}
