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

/** Ảnh sản phẩm (R6 thành phần): xóa sản phẩm thì xóa ảnh. Mỗi sản phẩm có đúng 1 ảnh chính nếu có ảnh. */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class HinhAnh {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(nullable = false)
    private SanPham sanPham;

    /** Link ảnh trên web (https://…); sản phẩm cũ có thể còn file /uploads/san-pham/… */
    @Column(nullable = false, length = 255)
    private String url;

    @Column(nullable = false)
    private int thuTu;

    @Column(nullable = false)
    private boolean laAnhChinh;

    public HinhAnh(String url, int thuTu) {
        this.url = url;
        this.thuTu = thuTu;
    }

    void ganSanPham(SanPham sanPham) {
        this.sanPham = sanPham;
    }

    void datThuTu(int thuTu) {
        this.thuTu = thuTu;
    }

    void datLaAnhChinh(boolean laAnhChinh) {
        this.laAnhChinh = laAnhChinh;
    }
}
