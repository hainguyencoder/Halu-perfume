package com.halu.perfume.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.LocalDateTime;

/**
 * Mã đặt lại mật khẩu (lát 8, S1 "Lưu mã đặt lại (có hạn dùng)"). Mã thật chỉ nằm trong link gửi qua email;
 * CSDL lưu mã băm SHA-256 nên người đọc được CSDL cũng không dùng được link. Mỗi mã dùng một lần.
 */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MaDatLaiMatKhau {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(nullable = false, updatable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private NguoiDung nguoiDung;

    /** SHA-256 (hex) của mã trong link. */
    @Column(nullable = false, unique = true, length = 64, updatable = false)
    private String maBam;

    @Column(nullable = false, updatable = false)
    private LocalDateTime ngayTao;

    @Column(nullable = false, updatable = false)
    private LocalDateTime hetHan;

    /** Lúc đã dùng để đặt mật khẩu; null = chưa dùng. */
    private LocalDateTime daDungLuc;

    public MaDatLaiMatKhau(NguoiDung nguoiDung, String maBam, LocalDateTime hetHan) {
        this.nguoiDung = nguoiDung;
        this.maBam = maBam;
        this.ngayTao = LocalDateTime.now();
        this.hetHan = hetHan;
    }

    public boolean conDung(LocalDateTime luc) {
        return daDungLuc == null && luc.isBefore(hetHan);
    }

    public void danhDauDaDung() {
        this.daDungLuc = LocalDateTime.now();
    }
}
