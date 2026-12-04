package com.halu.perfume.security;

import com.halu.perfume.exception.QuaNhieuYeuCauException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Lát 1 nâng cấp bảo mật: chống dò mật khẩu (cấu hình mặc định 5 lần / 15 phút, khóa 15 phút). */
class GioiHanThuTest {

    private static final String EMAIL = "khach@example.com";

    private GioiHanThu gioiHan;
    private Instant bayGio;

    @BeforeEach
    void chuanBi() {
        gioiHan = new GioiHanThu(5, Duration.ofMinutes(15), Duration.ofMinutes(15), 20, 10, 10, 3);
        bayGio = Instant.parse("2026-12-02T08:00:00Z");
        datGio();
    }

    private void datGio() {
        gioiHan.dongHo = Clock.fixed(bayGio, ZoneOffset.UTC);
    }

    private void troiQua(Duration d) {
        bayGio = bayGio.plus(d);
        datGio();
    }

    private void saiNLan(int n) {
        for (int i = 0; i < n; i++) {
            gioiHan.kiemTraKhoaEmail(EMAIL);
            gioiHan.ghiSai(EMAIL);
        }
    }

    @Test
    @DisplayName("BM-01 sai 4 lần chưa bị khóa, sai lần 5 thì lần thử sau bị chặn với số phút chờ")
    void saiNamLanThiKhoa() {
        saiNLan(4);
        assertThatCode(() -> gioiHan.kiemTraKhoaEmail(EMAIL)).doesNotThrowAnyException();
        saiNLan(1);
        assertThatThrownBy(() -> gioiHan.kiemTraKhoaEmail(EMAIL))
                .isInstanceOf(QuaNhieuYeuCauException.class)
                .hasMessage("Bạn đã nhập sai quá 5 lần. Vui lòng thử lại sau 15 phút.");
        troiQua(Duration.ofMinutes(14).plusSeconds(1));
        assertThatThrownBy(() -> gioiHan.kiemTraKhoaEmail(EMAIL)).hasMessageContaining("sau 1 phút");
    }

    @Test
    @DisplayName("BM-02 hết thời gian khóa thì thử lại được và đếm lại từ đầu")
    void hetKhoaDemLai() {
        saiNLan(5);
        troiQua(Duration.ofMinutes(15));
        assertThatCode(() -> gioiHan.kiemTraKhoaEmail(EMAIL)).doesNotThrowAnyException();
        saiNLan(4);
        assertThatCode(() -> gioiHan.kiemTraKhoaEmail(EMAIL)).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("BM-03 đăng nhập đúng xóa bộ đếm; lần sai quá 15 phút trước không còn tính")
    void dungThiXoaDem() {
        saiNLan(4);
        gioiHan.xoaSai(EMAIL);
        saiNLan(4);
        assertThatCode(() -> gioiHan.kiemTraKhoaEmail(EMAIL)).doesNotThrowAnyException();
        troiQua(Duration.ofMinutes(16));
        saiNLan(4);
        assertThatCode(() -> gioiHan.kiemTraKhoaEmail(EMAIL)).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("BM-04 đăng nhập theo máy: 20 lần / phút, lần 21 bị chặn, phút sau được lại")
    void gioiHanTheoMay() {
        for (int i = 0; i < 20; i++) {
            gioiHan.chanDangNhapTheoMay("10.0.0.1");
        }
        assertThatThrownBy(() -> gioiHan.chanDangNhapTheoMay("10.0.0.1"))
                .isInstanceOf(QuaNhieuYeuCauException.class)
                .hasMessage("Bạn thao tác quá nhanh, vui lòng thử lại sau ít phút.")
                .extracting(e -> ((QuaNhieuYeuCauException) e).getSoGiayCho()).isEqualTo(60L);
        assertThatCode(() -> gioiHan.chanDangNhapTheoMay("10.0.0.2")).doesNotThrowAnyException();
        troiQua(Duration.ofSeconds(61));
        assertThatCode(() -> gioiHan.chanDangNhapTheoMay("10.0.0.1")).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("BM-05 thư quên mật khẩu: 3 thư / giờ mỗi email")
    void thuQuenMatKhau() {
        assertThat(gioiHan.layLuotThuQuenMatKhau(EMAIL)).isTrue();
        assertThat(gioiHan.layLuotThuQuenMatKhau(EMAIL)).isTrue();
        assertThat(gioiHan.layLuotThuQuenMatKhau(EMAIL)).isTrue();
        assertThat(gioiHan.layLuotThuQuenMatKhau(EMAIL)).isFalse();
        troiQua(Duration.ofMinutes(61));
        assertThat(gioiHan.layLuotThuQuenMatKhau(EMAIL)).isTrue();
    }
}
