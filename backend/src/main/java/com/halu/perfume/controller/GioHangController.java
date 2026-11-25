package com.halu.perfume.controller;

import com.halu.perfume.dto.request.GioHangTamRequest;
import com.halu.perfume.dto.request.SoLuongRequest;
import com.halu.perfume.dto.request.ThemVaoGioRequest;
import com.halu.perfume.dto.response.GioHangResponse;
import com.halu.perfume.security.NguoiDungHienTai;
import com.halu.perfume.service.GioHangService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Giỏ hàng của người đang đăng nhập (UC04, sơ đồ S6). Mọi thao tác trả về cả giỏ mới kèm tạm tính.
 * Riêng POST /tam công khai: khách chưa đăng nhập gửi giỏ tạm để xem giá, còn hàng.
 */
@RestController
@RequestMapping("/api/gio-hang")
@RequiredArgsConstructor
public class GioHangController {

    private final GioHangService gioHangService;

    @GetMapping
    public GioHangResponse xem(Authentication auth) {
        return gioHangService.xem(NguoiDungHienTai.id(auth));
    }

    @PostMapping("/muc")
    public GioHangResponse them(Authentication auth, @Valid @RequestBody ThemVaoGioRequest req) {
        return gioHangService.them(NguoiDungHienTai.id(auth), req);
    }

    @PutMapping("/muc/{bienTheId}")
    public GioHangResponse capNhatSoLuong(Authentication auth, @PathVariable Long bienTheId,
                                          @Valid @RequestBody SoLuongRequest req) {
        return gioHangService.capNhatSoLuong(NguoiDungHienTai.id(auth), bienTheId, req.soLuong());
    }

    @DeleteMapping("/muc/{bienTheId}")
    public GioHangResponse xoaMuc(Authentication auth, @PathVariable Long bienTheId) {
        return gioHangService.xoaMuc(NguoiDungHienTai.id(auth), bienTheId);
    }

    @DeleteMapping
    public GioHangResponse lamTrong(Authentication auth) {
        return gioHangService.lamTrong(NguoiDungHienTai.id(auth));
    }

    /** Gộp giỏ tạm của trình duyệt vào giỏ sau khi đăng nhập. */
    @PostMapping("/gop")
    public GioHangResponse gop(Authentication auth, @Valid @RequestBody GioHangTamRequest req) {
        return gioHangService.gop(NguoiDungHienTai.id(auth), req);
    }

    /** Công khai: xem giỏ tạm (chưa đăng nhập), không lưu gì. */
    @PostMapping("/tam")
    public GioHangResponse xemTam(@Valid @RequestBody GioHangTamRequest req) {
        return gioHangService.xemTam(req);
    }
}
