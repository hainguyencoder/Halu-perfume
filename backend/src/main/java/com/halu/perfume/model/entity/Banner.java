package com.halu.perfume.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/** Ảnh quảng cáo ở đầu trang chủ (UC15). Có thể gắn 1 mã giảm giá công khai để quảng cáo (R28). */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Banner {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String tieuDe;

    /** /uploads/banner/… */
    @Column(nullable = false, length = 255)
    private String anh;

    /** Bấm vào banner thì đi tới đâu: đường dẫn trong web (/san-pham?…) hoặc http(s)://…; null = không bấm được. */
    @Column(length = 500)
    private String lienKet;

    @Column(nullable = false)
    private int thuTu;

    @Column(nullable = false)
    private boolean hienThi = true;

    /**
     * (Lát 10 nâng cấp 2026-11-20, R28) Mã giảm giá công khai quảng cáo trên banner; null = banner thường.
     * Mã hết hạn / hết lượt / chưa tới ngày / không còn công khai thì banner tự ẩn ở trang chủ (lyDoAn).
     */
    @ManyToOne(fetch = FetchType.LAZY)
    private MaGiamGia maGiamGia;

    public Banner(String tieuDe, String anh, String lienKet, int thuTu, boolean hienThi) {
        this.anh = anh;
        capNhat(tieuDe, lienKet, thuTu, hienThi);
    }

    public void capNhat(String tieuDe, String lienKet, int thuTu, boolean hienThi) {
        this.tieuDe = tieuDe;
        this.lienKet = lienKet;
        this.thuTu = thuTu;
        this.hienThi = hienThi;
    }

    public void doiAnh(String anh) {
        this.anh = anh;
    }

    public void ganMa(MaGiamGia ma) {
        this.maGiamGia = ma;
    }

    /** Vì sao banner gắn mã đang bị ẩn khỏi trang chủ; null = được hiện (nếu hienThi). */
    public String lyDoAn(LocalDate homNay) {
        if (maGiamGia == null) {
            return null;
        }
        if (!maGiamGia.isCongKhai()) {
            return "Mã " + maGiamGia.getMa() + " không còn công khai";
        }
        String lyDo = maGiamGia.lyDoHetHieuLuc(homNay);
        return lyDo == null ? null : "Mã " + maGiamGia.getMa() + " " + lyDo;
    }
}
