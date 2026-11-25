package com.halu.perfume.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Transient;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import org.springframework.data.domain.Persistable;

import java.time.LocalDateTime;

/**
 * Lớp liên kết của quan hệ nhiều – nhiều NguoiDung – SanPham (R20): khách thích sản phẩm nào, từ ngày nào.
 * Khóa chính ghép (nguoi_dung_id, san_pham_id); bỏ thích là xóa 1 dòng. Xóa sản phẩm thì các dòng thích tự xóa theo.
 * Persistable: id được gán sẵn nên báo cho Spring Data biết đây là bản ghi mới để lưu thẳng.
 */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class YeuThich implements Persistable<YeuThichId> {

    @EmbeddedId
    private YeuThichId id;

    @MapsId("nguoiDungId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "nguoi_dung_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private NguoiDung nguoiDung;

    @MapsId("sanPhamId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "san_pham_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private SanPham sanPham;

    @Column(nullable = false, updatable = false)
    private LocalDateTime ngayThem;

    @Transient
    private boolean moi = true;

    public YeuThich(NguoiDung nguoiDung, SanPham sanPham) {
        this.id = new YeuThichId(nguoiDung.getId(), sanPham.getId());
        this.nguoiDung = nguoiDung;
        this.sanPham = sanPham;
        this.ngayThem = LocalDateTime.now();
    }

    @PostLoad
    @PostPersist
    void daLuu() {
        this.moi = false;
    }

    @Override
    public boolean isNew() {
        return moi;
    }
}
