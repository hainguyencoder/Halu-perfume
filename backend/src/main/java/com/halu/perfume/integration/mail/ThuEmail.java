package com.halu.perfume.integration.mail;

/**
 * Một email đã soạn xong (nội dung HTML), sẵn sàng gửi. Soạn trong giao dịch (còn đọc được dữ liệu đơn),
 * gửi sau khi giao dịch lưu xong (GuiEmail.guiSauKhiLuu).
 */
public record ThuEmail(String den, String tieuDe, String html) {
}
