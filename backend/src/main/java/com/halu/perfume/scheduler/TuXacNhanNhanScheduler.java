package com.halu.perfume.scheduler;

import com.halu.perfume.service.DonHangService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * (2026-11-20) Định kỳ (app.order.quet-da-nhan-ms, mặc định 1 giờ) tự xác nhận "đã nhận hàng" cho đơn đang giao đã bàn giao
 * shipper quá app.order.tu-xac-nhan-nhan-ngay ngày mà khách chưa bấm (sơ đồ trạng thái Đơn hàng: DANG_GIAO → DA_GIAO).
 * Mỗi đơn một giao dịch riêng: một đơn lỗi không chặn các đơn khác.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TuXacNhanNhanScheduler {

    private final DonHangService donHangService;

    @Scheduled(initialDelayString = "${app.order.quet-da-nhan-ms:3600000}", fixedDelayString = "${app.order.quet-da-nhan-ms:3600000}")
    public void quet() {
        List<Long> ids = donHangService.idDonChoTuXacNhanNhan();
        int xong = 0;
        for (Long id : ids) {
            try {
                if (donHangService.tuXacNhanNhan(id)) {
                    xong++;
                }
            } catch (RuntimeException e) {
                log.error("Không tự xác nhận đã nhận được cho đơn #{}", id, e);
            }
        }
        if (xong > 0) {
            log.info("Đã tự xác nhận đã nhận hàng cho {} đơn", xong);
        }
    }
}
