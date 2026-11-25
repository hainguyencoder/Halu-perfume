package com.halu.perfume;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.util.TimeZone;

/** EnableScheduling: chạy các tác vụ định kỳ trong package scheduler (tự hủy đơn quá hạn thanh toán). */
@SpringBootApplication
@EnableScheduling
public class HaluBackendApplication {

	public static void main(String[] args) {
		// Mọi LocalDateTime.now() trong dự án tính theo giờ Việt Nam
		TimeZone.setDefault(TimeZone.getTimeZone("Asia/Ho_Chi_Minh"));
		// Lát 12: máy chủ VNPay sandbox dùng chứng chỉ gốc Sectigo R46 mà JDK cũ chưa có; cho Java tự tải chứng chỉ
		// trung gian theo địa chỉ ghi trong chứng chỉ (AIA) để nối tới gốc USERTrust đã tin – vẫn kiểm tra đầy đủ.
		// Phải đặt trước lần kết nối HTTPS đầu tiên.
		System.setProperty("com.sun.security.enableAIAcaIssuers", "true");
		SpringApplication.run(HaluBackendApplication.class, args);
	}

}
