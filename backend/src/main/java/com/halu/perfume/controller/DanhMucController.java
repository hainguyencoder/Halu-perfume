package com.halu.perfume.controller;

import com.halu.perfume.dto.response.DanhMucResponse;
import com.halu.perfume.dto.response.ThuongHieuResponse;
import com.halu.perfume.service.DanhMucService;
import com.halu.perfume.service.ThuongHieuService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Danh mục, thương hiệu cho menu và bộ lọc của khách (công khai). */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class DanhMucController {

    private final DanhMucService danhMucService;
    private final ThuongHieuService thuongHieuService;

    @GetMapping("/danh-muc")
    public List<DanhMucResponse> danhMuc() {
        return danhMucService.danhSach();
    }

    @GetMapping("/thuong-hieu")
    public List<ThuongHieuResponse> thuongHieu() {
        return thuongHieuService.danhSach();
    }
}
