package com.halu.perfume.scheduler;

import com.halu.perfume.service.DoiTraService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Lát 9 – định kỳ (app.doi-tra.quet-ms, mặc định 1 giờ) chuyển đơn đã giao quá app.doi-tra.so-ngay ngày, không còn
 * yêu cầu đổi trả đang xử lý, sang HOAN_TAT (sơ đồ trạng thái Đơn hàng: "Hết hạn đổi trả").
 * Mỗi đơn một giao dịch riêng: một đơn lỗi không chặn các đơn khác.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class HetHanDoiTraScheduler {

    private final DoiTraService doiTraService;

    @Scheduled(initialDelayString = "${app.doi-tra.quet-ms:3600000}", fixedDelayString = "${app.doi-tra.quet-ms:3600000}")
    public void quet() {
        List<Long> ids = doiTraService.idDonHetHanDoiTra();
        int xong = 0;
        for (Long id : ids) {
            try {
                if (doiTraService.hoanTatDonHetHan(id)) {
                    xong++;
                }
            } catch (RuntimeException e) {
                log.error("Không chuyển được đơn #{} sang hoàn tất", id, e);
            }
        }
        if (xong > 0) {
            log.info("Đã chuyển {} đơn hết hạn đổi trả sang Hoàn tất", xong);
        }
    }
}
