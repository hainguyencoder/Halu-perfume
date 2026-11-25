package com.halu.perfume.controller;

import com.halu.perfume.dto.response.GoiYResponse;
import com.halu.perfume.model.enums.GioiTinh;
import com.halu.perfume.service.GoiYService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Set;

/**
 * Gợi ý mùi hương (UC02, S4) – công khai. Ví dụ:
 * GET /api/goi-y?gioiTinh=NAM&amp;dip=HEN_HO&amp;muiHuong=GO&amp;muiHuong=CAM_CHANH&amp;giaDen=3000000
 */
@RestController
@RequiredArgsConstructor
public class GoiYController {

    private final GoiYService goiYService;

    @GetMapping("/api/goi-y")
    public GoiYResponse goiY(@RequestParam(required = false) GioiTinh gioiTinh,
                             @RequestParam(required = false) GoiYService.DipDung dip,
                             @RequestParam(required = false) Set<GoiYService.MuiHuong> muiHuong,
                             @RequestParam(required = false) Long giaDen) {
        return goiYService.goiY(gioiTinh, dip, muiHuong, giaDen != null && giaDen > 0 ? giaDen : null);
    }
}
