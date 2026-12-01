package com.halu.perfume.scheduler;

import com.halu.perfume.service.DonHangService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Định kỳ (app.order.quet-qua-han-ms, mặc định 1 phút) tìm đơn chuyển khoản / VNPay đã quá hạn thanh toán
 * mà chưa nhận tiền: hủy đơn (DA_HUY), nhả hàng đang giữ, trả lượt mã giảm giá (ghi chú dưới S7).
 * Mỗi đơn hủy trong một giao dịch riêng: một đơn lỗi không chặn các đơn khác.
 * Lát 12: đơn VNPay chỉ được cập nhật qua IPN (bỏ bước hỏi lại cổng 2026-12-02 vì API tra cứu của VNPay sandbox luôn lỗi).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class HuyDonQuaHanScheduler {

    private final DonHangService donHangService;

    @Scheduled(initialDelayString = "${app.order.quet-qua-han-ms:60000}",
            fixedDelayString = "${app.order.quet-qua-han-ms:60000}")
    public void quet() {
        List<Long> ids = donHangService.idDonQuaHan();
        int daHuy = 0;
        for (Long id : ids) {
            try {
                if (donHangService.huyQuaHan(id)) {
                    daHuy++;
                }
            } catch (RuntimeException e) {
                log.error("Không tự hủy được đơn #{} quá hạn thanh toán", id, e);
            }
        }
        if (daHuy > 0) {
            log.info("Đã tự hủy {} đơn quá hạn thanh toán", daHuy);
        }
    }
}
