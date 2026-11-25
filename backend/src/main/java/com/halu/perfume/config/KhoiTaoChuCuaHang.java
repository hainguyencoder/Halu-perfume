package com.halu.perfume.config;

import com.halu.perfume.model.entity.NguoiDung;
import com.halu.perfume.model.enums.VaiTro;
import com.halu.perfume.repository.NguoiDungRepository;
import com.halu.perfume.service.TaiKhoanService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Khi khởi động: nếu CSDL chưa có chủ cửa hàng nào thì tạo tài khoản từ
 * app.admin.email / app.admin.password (trong application-local.properties).
 * Đã có chủ cửa hàng thì không làm gì, nên đổi 2 dòng cấu hình sau lần chạy đầu không ảnh hưởng tài khoản.
 */
@Slf4j
@Component
public class KhoiTaoChuCuaHang implements ApplicationRunner {

    private final NguoiDungRepository nguoiDungRepository;
    private final PasswordEncoder passwordEncoder;
    private final String email;
    private final String matKhau;
    private final String hoTen;

    public KhoiTaoChuCuaHang(NguoiDungRepository nguoiDungRepository,
                             PasswordEncoder passwordEncoder,
                             @Value("${app.admin.email:}") String email,
                             @Value("${app.admin.password:}") String matKhau,
                             @Value("${app.admin.name:Chủ cửa hàng}") String hoTen) {
        this.nguoiDungRepository = nguoiDungRepository;
        this.passwordEncoder = passwordEncoder;
        this.email = email;
        this.matKhau = matKhau;
        this.hoTen = hoTen;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (nguoiDungRepository.existsByVaiTro(VaiTro.CHU_CUA_HANG)) {
            return;
        }
        if (email.isBlank() || matKhau.length() < 8) {
            log.warn("Chưa có tài khoản chủ cửa hàng: đặt app.admin.email và app.admin.password (>= 8 ký tự) "
                    + "trong application-local.properties rồi chạy lại.");
            return;
        }
        String emailChuan = TaiKhoanService.chuanHoaEmail(email);
        if (nguoiDungRepository.existsByEmail(emailChuan)) {
            log.warn("Email {} đã thuộc một tài khoản khác, không tạo chủ cửa hàng. Đổi app.admin.email.", emailChuan);
            return;
        }
        nguoiDungRepository.save(new NguoiDung(hoTen, emailChuan, null,
                passwordEncoder.encode(matKhau), VaiTro.CHU_CUA_HANG));
        log.info("Đã tạo tài khoản chủ cửa hàng: {}", emailChuan);
    }
}
