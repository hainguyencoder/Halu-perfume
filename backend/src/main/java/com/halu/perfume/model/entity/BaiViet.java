package com.halu.perfume.model.entity;

import com.halu.perfume.model.enums.LoaiBaiViet;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Bài viết / trang nội dung (UC15): tin tức, chính sách, câu hỏi thường gặp, giới thiệu. Đứng riêng, không nối lớp nào.
 * Nội dung là chữ thường (không HTML): đoạn cách nhau bằng dòng trống, dòng "## " là tiêu đề mục, "### " là ý con,
 * "---" là đường kẻ ngăn, dòng "- " là gạch đầu dòng.
 * ngayDang = lần đầu được hiện ra (bản nháp chưa có ngày đăng). anhBia = ảnh đại diện (UI-4), có thể trống.
 */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class BaiViet {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String tieuDe;

    @Column(nullable = false, unique = true, length = 220)
    private String slug;

    @Column(nullable = false, columnDefinition = "MEDIUMTEXT")
    private String noiDung;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private LoaiBaiViet loai;

    private LocalDateTime ngayDang;

    @Column(nullable = false)
    private LocalDateTime ngayCapNhat;

    @Column(nullable = false)
    private boolean hienThi;

    /** /uploads/bai-viet/… (null = chưa có ảnh bìa). */
    private String anhBia;

    public BaiViet(String tieuDe, String slug, String noiDung, LoaiBaiViet loai, boolean hienThi) {
        capNhat(tieuDe, slug, noiDung, loai, hienThi);
    }

    public void capNhat(String tieuDe, String slug, String noiDung, LoaiBaiViet loai, boolean hienThi) {
        this.tieuDe = tieuDe;
        this.slug = slug;
        this.noiDung = noiDung;
        this.loai = loai;
        this.hienThi = hienThi;
        this.ngayCapNhat = LocalDateTime.now();
        if (hienThi && ngayDang == null) {
            this.ngayDang = this.ngayCapNhat;
        }
    }

    public void doiAnhBia(String anhBia) {
        this.anhBia = anhBia;
        this.ngayCapNhat = LocalDateTime.now();
    }
}
