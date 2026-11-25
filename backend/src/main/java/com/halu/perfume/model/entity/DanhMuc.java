package com.halu.perfume.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.ColumnDefault;

/**
 * Danh mục gom nhóm sản phẩm (nam, nữ, unisex, nước hoa mini…) – R7 kết tập:
 * xóa danh mục không xóa sản phẩm, phải chuyển sản phẩm sang danh mục khác trước.
 * (Lát 13) choPhepDoiTra = false (danh mục Chiết): sản phẩm thuộc danh mục này không được đổi trả;
 * cờ được chép vào MucDonHang.doiTraDuoc lúc đặt hàng.
 */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class DanhMuc {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String ten;

    @Column(nullable = false, unique = true, length = 120)
    private String slug;

    /** Số nhỏ đứng trước trong menu. */
    @Column(nullable = false)
    private int thuTu;

    /** Danh mục có sẵn trước lát 13 nhận mặc định 1 (cho phép đổi trả). */
    @Column(nullable = false)
    @ColumnDefault("1")
    private boolean choPhepDoiTra = true;

    public DanhMuc(String ten, String slug, int thuTu, boolean choPhepDoiTra) {
        capNhat(ten, slug, thuTu, choPhepDoiTra);
    }

    public void capNhat(String ten, String slug, int thuTu, boolean choPhepDoiTra) {
        this.ten = ten;
        this.slug = slug;
        this.thuTu = thuTu;
        this.choPhepDoiTra = choPhepDoiTra;
    }
}
