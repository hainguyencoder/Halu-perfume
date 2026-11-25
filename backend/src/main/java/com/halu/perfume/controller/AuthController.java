package com.halu.perfume.controller;

import com.halu.perfume.dto.request.DangKyRequest;
import com.halu.perfume.dto.request.DangNhapRequest;
import com.halu.perfume.dto.request.DatLaiMatKhauRequest;
import com.halu.perfume.dto.request.MaDatLaiRequest;
import com.halu.perfume.dto.request.QuenMatKhauRequest;
import com.halu.perfume.dto.response.DangNhapResponse;
import com.halu.perfume.dto.response.MaDatLaiResponse;
import com.halu.perfume.dto.response.ThongBaoResponse;
import com.halu.perfume.service.QuenMatKhauService;
import com.halu.perfume.service.TaiKhoanService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Đăng ký, đăng nhập, quên / đặt lại mật khẩu (công khai, không cần token). */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final TaiKhoanService taiKhoanService;
    private final QuenMatKhauService quenMatKhauService;

    @PostMapping("/dang-ky")
    @ResponseStatus(HttpStatus.CREATED)
    public DangNhapResponse dangKy(@Valid @RequestBody DangKyRequest req) {
        return taiKhoanService.dangKy(req);
    }

    @PostMapping("/dang-nhap")
    public DangNhapResponse dangNhap(@Valid @RequestBody DangNhapRequest req) {
        return taiKhoanService.dangNhap(req);
    }

    /** Luôn trả cùng một câu, dù email có đăng ký hay không. */
    @PostMapping("/quen-mat-khau")
    public ThongBaoResponse quenMatKhau(@Valid @RequestBody QuenMatKhauRequest req) {
        quenMatKhauService.yeuCau(req.email());
        return new ThongBaoResponse(QuenMatKhauService.DA_GUI);
    }

    @PostMapping("/dat-lai-mat-khau/kiem-tra")
    public MaDatLaiResponse kiemTraMaDatLai(@Valid @RequestBody MaDatLaiRequest req) {
        return quenMatKhauService.kiemTra(req.ma());
    }

    @PostMapping("/dat-lai-mat-khau")
    public ThongBaoResponse datLaiMatKhau(@Valid @RequestBody DatLaiMatKhauRequest req) {
        quenMatKhauService.datLai(req);
        return new ThongBaoResponse("Đã đặt mật khẩu mới. Vui lòng đăng nhập bằng mật khẩu mới.");
    }
}
