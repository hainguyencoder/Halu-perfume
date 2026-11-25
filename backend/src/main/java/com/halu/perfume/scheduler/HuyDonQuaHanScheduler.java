package com.halu.perfume.scheduler;

import com.halu.perfume.service.DonHangService;
import com.halu.perfume.service.ThanhToanOnlineService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Định kỳ (app.order.quet-qua-han-ms, mặc định 1 phút) tìm đơn chuyển khoản / VNPay / MoMo đã quá hạn thanh toán
 * mà chưa nhận tiền: hủy đơn (DA_HUY), nhả hàng đang giữ, trả lượt mã giảm giá (ghi chú dưới S7).
 * Mỗi đơn hủy trong một giao dịch riêng: một đơn lỗi không chặn các đơn khác.
 * Lát 12: đơn VNPay / MoMo được hỏi lại cổng trước (khách có thể đã trả mà IPN chưa tới); đã trả thì không hủy.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class HuyDonQuaHanScheduler {

    private final DonHangService donHangService;
    private final ThanhToanOnlineService thanhToanOnline;

    @Scheduled(initialDelayString = "${app.order.quet-qua-han-ms:60000}",
            fixedDelayString = "${app.order.quet-qua-han-ms:60000}")
    public void quet() {
        List<Long> ids = donHangService.idDonQuaHan();
        int daHuy = 0;
        for (Long id : ids) {
            try {
                thanhToanOnline.kiemTraTheoId(id);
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
