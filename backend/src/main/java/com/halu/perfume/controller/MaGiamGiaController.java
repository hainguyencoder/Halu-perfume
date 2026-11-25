package com.halu.perfume.controller;

import com.halu.perfume.dto.response.GoiYMaResponse;
import com.halu.perfume.service.MaGiamGiaService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Công khai (lát 5 nâng cấp 2026-11-20): gợi ý mã giảm giá công khai cho một tạm tính – dùng ở giỏ hàng (kể cả khách
 * vãng lai), trang đặt hàng và form đơn tại quầy của nhân viên. Chỉ trả mã công khai đang áp dụng, không áp mã nào.
 */
@RestController
@RequestMapping("/api/ma-giam-gia")
@RequiredArgsConstructor
public class MaGiamGiaController {

    private final MaGiamGiaService maGiamGiaService;

    @GetMapping("/goi-y")
    public List<GoiYMaResponse> goiY(@RequestParam(defaultValue = "0") long tamTinh) {
        return maGiamGiaService.goiY(tamTinh);
    }
}
