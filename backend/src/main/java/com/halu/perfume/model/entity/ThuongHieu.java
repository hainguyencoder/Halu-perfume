package com.halu.perfume.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Thương hiệu sản xuất – R8 kết tập: mỗi sản phẩm của đúng 1 thương hiệu. */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ThuongHieu {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String ten;

    @Column(length = 60)
    private String quocGia;

    /** Link ảnh logo trên web (https://…); thương hiệu cũ có thể còn file /uploads/thuong-hieu/… (null = chưa có). */
    @Column(length = 255)
    private String logo;

    public ThuongHieu(String ten, String quocGia) {
        capNhat(ten, quocGia);
    }

    public void capNhat(String ten, String quocGia) {
        this.ten = ten;
        this.quocGia = quocGia;
    }

    public void datLogo(String logo) {
        this.logo = logo;
    }
}
