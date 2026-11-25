package com.halu.perfume.integration.mail;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.task.TaskExecutor;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;

/**
 * Gửi email qua Gmail SMTP (spring.mail.* trong application-local.properties, dùng mật khẩu ứng dụng).
 * <ul>
 *   <li>guiSauKhiLuu: dùng trong nghiệp vụ. Chỉ gửi khi giao dịch đã lưu thành công (lỗi / rollback thì không gửi),
 *       và gửi ở luồng nền nên thao tác của khách / nhân viên không phải chờ Gmail. Gửi lỗi chỉ ghi log,
 *       không làm hỏng nghiệp vụ.</li>
 *   <li>guiNgay: gửi và chờ kết quả (nút "Gửi email thử" của chủ cửa hàng), lỗi thì ném ra.</li>
 * </ul>
 * Chưa khai báo spring.mail.username hoặc app.mail.bat=false: không gửi, chỉ ghi log tiêu đề + người nhận.
 */
@Slf4j
@Component
public class GuiEmail {

    private final ObjectProvider<JavaMailSender> mailSender;
    private final TaskExecutor luongNen;

    @Value("${spring.mail.username:}")
    private String taiKhoanGui;

    @Value("${app.mail.ten-nguoi-gui:HALU Perfume}")
    private String tenNguoiGui;

    @Value("${app.mail.bat:true}")
    private boolean bat;

    public GuiEmail(ObjectProvider<JavaMailSender> mailSender,
                    @Qualifier("applicationTaskExecutor") TaskExecutor luongNen) {
        this.mailSender = mailSender;
        this.luongNen = luongNen;
    }

    /** Đã khai báo tài khoản Gmail và đang bật gửi email. */
    public boolean daCauHinh() {
        return bat && !taiKhoanGui.isBlank() && mailSender.getIfAvailable() != null;
    }

    public String diaChiGui() {
        return taiKhoanGui.isBlank() ? null : taiKhoanGui;
    }

    /** Gửi sau khi giao dịch hiện tại lưu xong; không có giao dịch thì gửi luôn (đều ở luồng nền). */
    public void guiSauKhiLuu(ThuEmail thu) {
        if (thu == null || thu.den() == null || thu.den().isBlank()) {
            return;
        }
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    guiNen(thu);
                }
            });
        } else {
            guiNen(thu);
        }
    }

    /** Gửi và chờ kết quả; lỗi (sai mật khẩu ứng dụng, mất mạng…) ném IllegalStateException kèm lý do. */
    public void guiNgay(ThuEmail thu) {
        if (!daCauHinh()) {
            throw new IllegalStateException("Chưa cấu hình Gmail (spring.mail.username / spring.mail.password)"
                    + " trong application-local.properties, hoặc app.mail.bat=false");
        }
        try {
            gui(thu);
        } catch (MailException | MessagingException | UnsupportedEncodingException e) {
            throw new IllegalStateException("Gmail từ chối gửi: " + e.getMessage(), e);
        }
    }

    private void guiNen(ThuEmail thu) {
        if (!daCauHinh()) {
            log.info("[Email chưa cấu hình – không gửi] tới {}: {}", thu.den(), thu.tieuDe());
            return;
        }
        luongNen.execute(() -> {
            try {
                gui(thu);
                log.info("Đã gửi email tới {}: {}", thu.den(), thu.tieuDe());
            } catch (MessagingException | UnsupportedEncodingException | RuntimeException e) {
                log.error("Không gửi được email tới {} ({}): {}", thu.den(), thu.tieuDe(), e.getMessage());
            }
        });
    }

    private void gui(ThuEmail thu) throws MessagingException, UnsupportedEncodingException {
        JavaMailSender sender = mailSender.getObject();
        MimeMessage mime = sender.createMimeMessage();
        MimeMessageHelper h = new MimeMessageHelper(mime, false, StandardCharsets.UTF_8.name());
        h.setFrom(taiKhoanGui, tenNguoiGui);
        h.setTo(thu.den());
        h.setSubject(thu.tieuDe());
        h.setText(thu.html(), true);
        sender.send(mime);
    }
}
