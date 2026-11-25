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
import org.hibernate.annotations.ColumnDefault;

/**
 * Một dòng hàng của đơn (R11 thành phần của DonHang). Tên, dung tích, đơn giá được chép lúc đặt hàng:
 * sau này đổi giá / đổi tên sản phẩm không làm sai đơn cũ. Vẫn tham chiếu biến thể (R12) để trừ kho;
 * biến thể đã có đơn thì chỉ được ẩn, không được xóa.
 * (Lát 13) doiTraDuoc chép từ DanhMuc.choPhepDoiTra lúc đặt (đơn web, tại quầy, đơn đổi hàng): sau này đổi danh mục
 * không làm đổi điều kiện của đơn cũ. Dòng có trước lát 13 nhận mặc định 1 (được đổi trả).
 */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MucDonHang {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(nullable = false, updatable = false)
    private DonHang donHang;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(nullable = false, updatable = false)
    private BienThe bienThe;

    @Column(nullable = false, length = 200, updatable = false)
    private String tenSanPham;

    @Column(nullable = false, updatable = false)
    private int dungTichMl;

    /** Giá hiện tại của biến thể lúc đặt (đã tính khuyến mãi). */
    @Column(nullable = false, updatable = false)
    private long donGia;

    @Column(nullable = false, updatable = false)
    private int soLuong;

    @Column(nullable = false, updatable = false)
    @ColumnDefault("1")
    private boolean doiTraDuoc = true;

    MucDonHang(DonHang donHang, BienThe bienThe, int soLuong) {
        this.donHang = donHang;
        this.bienThe = bienThe;
        this.tenSanPham = bienThe.getSanPham().getTen();
        this.dungTichMl = bienThe.getDungTichMl();
        this.donGia = bienThe.giaHienTai();
        this.soLuong = soLuong;
        this.doiTraDuoc = bienThe.getSanPham().getDanhMuc().isChoPhepDoiTra();
    }

    public long thanhTien() {
        return donGia * soLuong;
    }
}
