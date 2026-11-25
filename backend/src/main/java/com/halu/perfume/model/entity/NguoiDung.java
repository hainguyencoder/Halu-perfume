package com.halu.perfume.model.entity;

import com.halu.perfume.model.enums.VaiTro;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Tài khoản: khách hàng, nhân viên, chủ cửa hàng (sơ đồ lớp mục 3).
 * Các bước cần mã hóa mật khẩu / tạo token (dangKy, dangNhap, doiMatKhau) nằm ở TaiKhoanService.
 */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class NguoiDung {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String hoTen;

    @Column(nullable = false, unique = true, length = 150)
    private String email;

    @Column(length = 15)
    private String soDienThoai;

    @Column(nullable = false, length = 100)
    private String matKhauHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private VaiTro vaiTro;

    @Column(nullable = false)
    private boolean dangHoatDong = true;

    @Column(nullable = false, updatable = false)
    private LocalDateTime ngayTao;

    /**
     * Lần đổi / đặt lại mật khẩu gần nhất (lát 8). Token đăng nhập phát hành trước thời điểm này bị từ chối
     * (NguoiDungJwtConverter): đổi mật khẩu là đăng xuất mọi thiết bị khác.
     */
    private LocalDateTime matKhauDoiLuc;

    public NguoiDung(String hoTen, String email, String soDienThoai, String matKhauHash, VaiTro vaiTro) {
        this.hoTen = hoTen;
        this.email = email;
        this.soDienThoai = soDienThoai;
        this.matKhauHash = matKhauHash;
        this.vaiTro = vaiTro;
    }

    @PrePersist
    void truocKhiLuu() {
        if (ngayTao == null) {
            ngayTao = LocalDateTime.now();
        }
    }

    public void capNhatThongTin(String hoTen, String soDienThoai) {
        this.hoTen = hoTen;
        this.soDienThoai = soDienThoai;
    }

    /** Lưu mật khẩu mới (đã mã hóa BCrypt); token đăng nhập cũ hết hiệu lực. */
    public void datMatKhauHash(String matKhauHash) {
        this.matKhauHash = matKhauHash;
        this.matKhauDoiLuc = LocalDateTime.now();
    }

    public void khoaTaiKhoan() {
        this.dangHoatDong = false;
    }

    public void moKhoaTaiKhoan() {
        this.dangHoatDong = true;
    }

    public void doiVaiTro(VaiTro vaiTro) {
        this.vaiTro = vaiTro;
    }
}
