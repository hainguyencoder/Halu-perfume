package com.halu.perfume.controller;

import com.halu.perfume.dto.response.BaoCaoResponse;
import com.halu.perfume.service.BaoCaoService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

/** Lát 11 – báo cáo thống kê (UC16, S15): chỉ chủ cửa hàng. */
@RestController
@RequestMapping("/api/quan-tri/bao-cao")
@PreAuthorize("hasRole('CHU_CUA_HANG')")
@RequiredArgsConstructor
public class QuanTriBaoCaoController {

    private final BaoCaoService baoCaoService;

    /** tuNgay, denNgay dạng yyyy-MM-dd, tính cả hai ngày; bỏ trống = 30 ngày gần nhất. */
    @GetMapping
    public BaoCaoResponse baoCao(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate tuNgay,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate denNgay) {
        return baoCaoService.baoCao(tuNgay, denNgay);
    }
}
