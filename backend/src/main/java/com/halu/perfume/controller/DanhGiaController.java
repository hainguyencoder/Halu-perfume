package com.halu.perfume.controller;

import com.halu.perfume.dto.request.DanhGiaRequest;
import com.halu.perfume.dto.response.DanhGiaCuaToiResponse;
import com.halu.perfume.dto.response.DieuKienDanhGiaResponse;
import com.halu.perfume.dto.response.ThongBaoResponse;
import com.halu.perfume.security.NguoiDungHienTai;
import com.halu.perfume.service.DanhGiaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Khách viết, sửa, xóa đánh giá của mình (UC07, S11) – cần đăng nhập. Xem đánh giá công khai: /api/san-pham/{slug}/danh-gia. */
@RestController
@RequestMapping("/api/danh-gia")
@RequiredArgsConstructor
public class DanhGiaController {

    private final DanhGiaService danhGiaService;

    /** Có viết được đánh giá cho sản phẩm này không, kèm đánh giá đã gửi. */
    @GetMapping("/san-pham/{sanPhamId}")
    public DieuKienDanhGiaResponse dieuKien(Authentication auth, @PathVariable Long sanPhamId) {
        return danhGiaService.dieuKien(NguoiDungHienTai.id(auth), sanPhamId);
    }

    /** Gửi mới → 201; đã có thì sửa → 200. Cả hai đều chờ duyệt. Chưa mua / chưa nhận hàng → 403. */
    @PostMapping
    public ResponseEntity<DanhGiaCuaToiResponse> gui(Authentication auth, @Valid @RequestBody DanhGiaRequest req) {
        DanhGiaService.KetQuaGui kq = danhGiaService.gui(NguoiDungHienTai.id(auth), req);
        return ResponseEntity.status(kq.moi() ? HttpStatus.CREATED : HttpStatus.OK).body(kq.danhGia());
    }

    @DeleteMapping("/{id}")
    public ThongBaoResponse xoa(Authentication auth, @PathVariable Long id) {
        danhGiaService.xoaCuaToi(NguoiDungHienTai.id(auth), id);
        return new ThongBaoResponse("Đã xóa đánh giá");
    }
}
