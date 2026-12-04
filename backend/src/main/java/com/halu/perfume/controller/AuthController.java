package com.halu.perfume.controller;

import com.halu.perfume.dto.request.DangKyRequest;
import com.halu.perfume.dto.request.DangNhapRequest;
import com.halu.perfume.dto.request.DatLaiMatKhauRequest;
import com.halu.perfume.dto.request.MaDatLaiRequest;
import com.halu.perfume.dto.request.QuenMatKhauRequest;
import com.halu.perfume.dto.response.DangNhapResponse;
import com.halu.perfume.dto.response.MaDatLaiResponse;
import com.halu.perfume.dto.response.ThongBaoResponse;
import com.halu.perfume.security.CookieDangNhap;
import com.halu.perfume.security.DiaChiMay;
import com.halu.perfume.security.GioiHanThu;
import com.halu.perfume.service.QuenMatKhauService;
import com.halu.perfume.service.TaiKhoanService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Đăng ký, đăng nhập, đăng xuất, quên / đặt lại mật khẩu (công khai, không cần token).
 * Lát 1 nâng cấp bảo mật: token gửi qua cookie HttpOnly (không trả trong JSON); giới hạn số lần thử theo máy gửi tới.
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final TaiKhoanService taiKhoanService;
    private final QuenMatKhauService quenMatKhauService;
    private final GioiHanThu gioiHanThu;
    private final CookieDangNhap cookieDangNhap;

    @PostMapping("/dang-ky")
    @ResponseStatus(HttpStatus.CREATED)
    public DangNhapResponse dangKy(@Valid @RequestBody DangKyRequest req,
                                   HttpServletRequest request, HttpServletResponse response) {
        gioiHanThu.chanDangKyTheoMay(DiaChiMay.cua(request));
        var kq = taiKhoanService.dangKy(req);
        cookieDangNhap.ghi(response, kq.token());
        return kq.noiDung();
    }

    @PostMapping("/dang-nhap")
    public DangNhapResponse dangNhap(@Valid @RequestBody DangNhapRequest req,
                                     HttpServletRequest request, HttpServletResponse response) {
        gioiHanThu.chanDangNhapTheoMay(DiaChiMay.cua(request));
        var kq = taiKhoanService.dangNhap(req);
        cookieDangNhap.ghi(response, kq.token());
        return kq.noiDung();
    }

    /** Xóa cookie đăng nhập trên trình duyệt. Gọi lúc nào cũng được, kể cả khi phiên đã hết hạn. */
    @PostMapping("/dang-xuat")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void dangXuat(HttpServletResponse response) {
        cookieDangNhap.xoa(response);
    }

    /** Luôn trả cùng một câu, dù email có đăng ký hay không. */
    @PostMapping("/quen-mat-khau")
    public ThongBaoResponse quenMatKhau(@Valid @RequestBody QuenMatKhauRequest req, HttpServletRequest request) {
        gioiHanThu.chanQuenMatKhauTheoMay(DiaChiMay.cua(request));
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
