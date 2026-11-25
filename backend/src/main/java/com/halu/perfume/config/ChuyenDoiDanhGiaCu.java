package com.halu.perfume.config;

import com.halu.perfume.service.DanhGiaService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * Bỏ bước "duyệt trước" của đánh giá: khi khởi động, đánh giá còn "chờ duyệt" từ bản cũ được hiện lên và cộng điểm.
 * Chạy bao nhiêu lần cũng được – không còn dòng cũ thì không làm gì.
 */
@Component
@RequiredArgsConstructor
public class ChuyenDoiDanhGiaCu implements ApplicationRunner {

    private final DanhGiaService danhGiaService;

    @Override
    public void run(ApplicationArguments args) {
        danhGiaService.hienDanhGiaChoDuyetCu();
    }
}
