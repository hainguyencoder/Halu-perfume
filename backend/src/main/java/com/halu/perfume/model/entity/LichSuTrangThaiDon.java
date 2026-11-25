package com.halu.perfume.model.entity;

import com.halu.perfume.model.enums.TrangThaiDon;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Một lần đơn đổi trạng thái (R16): từ đâu, sang đâu, ai đổi, lúc nào, ghi chú (ví dụ lý do hủy).
 * Dòng đầu tiên có tuTrangThai = null (lúc đặt hàng). Chỉ thêm, không sửa.
 */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LichSuTrangThaiDon {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(nullable = false, updatable = false)
    private DonHang donHang;

    @Enumerated(EnumType.STRING)
    @Column(length = 20, updatable = false)
    private TrangThaiDon tuTrangThai;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20, updatable = false)
    private TrangThaiDon denTrangThai;

    /** "Họ tên (email)" của người đổi, hoặc "Hệ thống". */
    @Column(nullable = false, length = 200, updatable = false)
    private String nguoiDoi;

    @Column(length = 500, updatable = false)
    private String ghiChu;

    @Column(nullable = false, updatable = false)
    private LocalDateTime thoiGian;

    LichSuTrangThaiDon(DonHang donHang, TrangThaiDon tu, TrangThaiDon den, String nguoiDoi, String ghiChu) {
        this.donHang = donHang;
        this.tuTrangThai = tu;
        this.denTrangThai = den;
        this.nguoiDoi = nguoiDoi;
        this.ghiChu = ghiChu;
        this.thoiGian = LocalDateTime.now();
    }
}
