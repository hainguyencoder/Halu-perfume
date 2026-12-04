package com.halu.perfume.service;

import com.halu.perfume.dto.request.DatLaiMatKhauRequest;
import com.halu.perfume.dto.response.MaDatLaiResponse;
import com.halu.perfume.exception.NghiepVuException;
import com.halu.perfume.integration.mail.GuiEmail;
import com.halu.perfume.model.entity.MaDatLaiMatKhau;
import com.halu.perfume.model.entity.NguoiDung;
import com.halu.perfume.repository.MaDatLaiMatKhauRepository;
import com.halu.perfume.repository.NguoiDungRepository;
import com.halu.perfume.security.GioiHanThu;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;

/**
 * Quên mật khẩu (UC09 phần còn lại, sơ đồ S1):
 * khách nhập email → tạo mã ngẫu nhiên có hạn (app.mat-khau.han-dat-lai-phut) → gửi link qua email
 * → khách mở link, nhập mật khẩu mới → đổi mật khẩu, mã hết dùng, mọi token đăng nhập cũ hết hiệu lực.
 * Để không lộ email nào đã đăng ký, yêu cầu luôn trả cùng một câu trả lời dù email có hay không.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class QuenMatKhauService {

    public static final String DA_GUI = "Nếu email này đã đăng ký tài khoản, chúng tôi vừa gửi link đặt lại mật khẩu."
            + " Vui lòng kiểm tra hộp thư (cả mục Spam / Quảng cáo).";
    private static final String MA_SAI = "Link đặt lại mật khẩu không đúng, đã hết hạn hoặc đã được dùng."
            + " Vui lòng yêu cầu link mới.";
    /** Cùng một tài khoản, hai lần gửi cách nhau ít nhất 60 giây. */
    private static final int GIAY_GIUA_HAI_LAN = 60;

    private final NguoiDungRepository nguoiDungRepository;
    private final MaDatLaiMatKhauRepository maRepository;
    private final PasswordEncoder passwordEncoder;
    private final ThongBaoEmailService thongBaoEmail;
    private final GuiEmail guiEmail;
    private final GioiHanThu gioiHanThu;
    private final SecureRandom ngauNhien = new SecureRandom();

    @Value("${app.mat-khau.han-dat-lai-phut:30}")
    private int soPhutHieuLuc;

    @Value("${app.frontend-url}")
    private String frontendUrl;

    /** Khách bấm "Quên mật khẩu". Email chưa đăng ký / tài khoản bị khóa / vừa gửi / đủ thư trong giờ: không làm gì, trả cùng câu. */
    @Transactional
    public void yeuCau(String email) {
        NguoiDung nd = nguoiDungRepository.findByEmail(TaiKhoanService.chuanHoaEmail(email)).orElse(null);
        if (nd == null) {
            log.info("Yêu cầu đặt lại mật khẩu cho email chưa đăng ký");
            return;
        }
        if (!nd.isDangHoatDong()) {
            log.info("Bỏ qua yêu cầu đặt lại mật khẩu của tài khoản đang khóa #{}", nd.getId());
            return;
        }
        LocalDateTime bayGio = LocalDateTime.now();
        if (maRepository.existsByNguoiDungIdAndNgayTaoAfter(nd.getId(), bayGio.minusSeconds(GIAY_GIUA_HAI_LAN))) {
            log.info("Tài khoản #{} yêu cầu đặt lại mật khẩu quá nhanh, không gửi thêm", nd.getId());
            return;
        }
        // Lát 1 nâng cấp bảo mật: tối đa app.bao-mat.thu-quen-mat-khau-moi-gio thư / giờ mỗi email; quá thì im lặng
        if (!gioiHanThu.layLuotThuQuenMatKhau(nd.getEmail())) {
            log.info("Tài khoản #{} đã nhận đủ số thư đặt lại mật khẩu trong giờ, không gửi thêm", nd.getId());
            return;
        }
        // Chỉ link mới nhất dùng được
        maRepository.xoaMaChuaDung(nd.getId());
        byte[] tho = new byte[32];
        ngauNhien.nextBytes(tho);
        String ma = Base64.getUrlEncoder().withoutPadding().encodeToString(tho);
        maRepository.save(new MaDatLaiMatKhau(nd, bam(ma), bayGio.plusMinutes(soPhutHieuLuc)));

        String link = frontendUrl + "/dat-lai-mat-khau?ma=" + ma;
        thongBaoEmail.datLaiMatKhau(nd, link, soPhutHieuLuc);
        log.info("Tạo link đặt lại mật khẩu cho tài khoản #{}", nd.getId());
        if (!guiEmail.daCauHinh()) {
            // Chỉ khi chạy thử trên máy chưa cấu hình Gmail: in link ra log để vẫn thử được luồng
            log.warn("Chưa cấu hình Gmail – link đặt lại mật khẩu của {}: {}", nd.getEmail(), link);
        }
    }

    /** Mở link: kiểm tra mã còn dùng được, trả email đã che bớt. */
    @Transactional(readOnly = true)
    public MaDatLaiResponse kiemTra(String ma) {
        MaDatLaiMatKhau m = maRepository.findByMaBam(bam(ma.trim()))
                .filter(x -> x.conDung(LocalDateTime.now()))
                .orElseThrow(() -> NghiepVuException.khongHopLe("ma", MA_SAI));
        return new MaDatLaiResponse(cheEmail(m.getNguoiDung().getEmail()), m.getHetHan());
    }

    /** Đặt mật khẩu mới bằng mã trong link. */
    @Transactional
    public void datLai(DatLaiMatKhauRequest req) {
        MaDatLaiMatKhau m = maRepository.khoaTheoMaBam(bam(req.ma().trim()))
                .filter(x -> x.conDung(LocalDateTime.now()))
                .orElseThrow(() -> NghiepVuException.khongHopLe("ma", MA_SAI));
        NguoiDung nd = m.getNguoiDung();
        if (!nd.isDangHoatDong()) {
            throw NghiepVuException.khongCoQuyen("Tài khoản đã bị khóa, vui lòng liên hệ cửa hàng");
        }
        nd.datMatKhauHash(passwordEncoder.encode(req.matKhauMoi()));
        m.danhDauDaDung();
        // Ghi "đã dùng" xuống CSDL trước câu xóa hàng loạt (câu xóa không nhìn thấy thay đổi chưa ghi)
        maRepository.saveAndFlush(m);
        maRepository.xoaMaChuaDung(nd.getId());
        thongBaoEmail.matKhauDaDoi(nd, true);
        log.info("Tài khoản #{} đặt lại mật khẩu qua email", nd.getId());
    }

    /** Mỗi ngày 3 giờ sáng dọn mã đã hết hạn quá 1 ngày. */
    @Scheduled(cron = "0 0 3 * * *")
    @Transactional
    public void donMaCu() {
        int so = maRepository.xoaHetHanTruoc(LocalDateTime.now().minusDays(1));
        if (so > 0) {
            log.info("Đã dọn {} mã đặt lại mật khẩu cũ", so);
        }
    }

    private static String bam(String ma) {
        try {
            byte[] b = MessageDigest.getInstance("SHA-256").digest(ma.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(b);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /** nguyenvana@gmail.com → ng*******@gmail.com */
    static String cheEmail(String email) {
        int a = email.indexOf('@');
        if (a <= 0) {
            return email;
        }
        String ten = email.substring(0, a);
        int giu = Math.min(2, ten.length());
        return ten.substring(0, giu) + "*".repeat(Math.max(3, ten.length() - giu)) + email.substring(a);
    }
}
