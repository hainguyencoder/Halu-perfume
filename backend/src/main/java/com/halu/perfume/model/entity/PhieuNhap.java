package com.halu.perfume.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Phiếu nhập kho theo chứng từ nhà cung cấp (S19c): một lần NCC giao hàng = một phiếu, nhiều dòng.
 * Mỗi dòng là một BienDongKho loại NHAP trỏ về phiếu (R27) và mang cùng maPhieu.
 * Chỉ quản lý số lượng (không giá nhập, thuế, công nợ). Lập xong không sửa, không xóa; nhập sai thì sửa bằng kiểm kê.
 * Cùng nhà cung cấp + cùng số chứng từ chỉ được nhập một lần (CSDL cũng chặn bằng ràng buộc duy nhất).
 */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(indexes = @Index(name = "idx_phieu_nhap_thoi_gian", columnList = "thoiGian"),
        uniqueConstraints = @UniqueConstraint(name = "uk_phieu_nhap_chung_tu", columnNames = {"nhaCungCap", "soChungTu"}))
public class PhieuNhap {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** PN + yyMMdd + 4 ký tự, ví dụ PN261117K7QD. */
    @Column(nullable = false, unique = true, length = 20, updatable = false)
    private String maPhieu;

    @Column(nullable = false, length = 150, updatable = false)
    private String nhaCungCap;

    /** Số hóa đơn / phiếu giao hàng của NCC, gõ nguyên như trên giấy; null = hàng không có chứng từ. */
    @Column(length = 100, updatable = false)
    private String soChungTu;

    @Column(updatable = false)
    private LocalDate ngayChungTu;

    /** Bắt buộc khi không có số chứng từ (ghi nguồn hàng); giao thiếu / dư so với chứng từ cũng ghi ở đây. */
    @Column(length = 500, updatable = false)
    private String ghiChu;

    /** Tính sẵn khi lập (phiếu không sửa) để danh sách phiếu không phải đếm lại các dòng. */
    @Column(nullable = false, updatable = false)
    private int soDong;

    @Column(nullable = false, updatable = false)
    private int tongSoLuong;

    /** "Họ tên (email)" của người lập. */
    @Column(nullable = false, length = 200, updatable = false)
    private String nguoiLap;

    @Column(nullable = false, updatable = false)
    private LocalDateTime thoiGian;

    public PhieuNhap(String maPhieu, String nhaCungCap, String soChungTu, LocalDate ngayChungTu, String ghiChu,
                     int soDong, int tongSoLuong, String nguoiLap) {
        this.maPhieu = maPhieu;
        this.nhaCungCap = nhaCungCap;
        this.soChungTu = soChungTu;
        this.ngayChungTu = ngayChungTu;
        this.ghiChu = ghiChu;
        this.soDong = soDong;
        this.tongSoLuong = tongSoLuong;
        this.nguoiLap = nguoiLap;
        this.thoiGian = LocalDateTime.now();
    }
}
