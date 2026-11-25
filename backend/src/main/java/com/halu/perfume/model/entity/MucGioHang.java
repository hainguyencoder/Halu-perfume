package com.halu.perfume.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.LocalDateTime;

/**
 * Một dòng trong giỏ: một biến thể kèm số lượng (R3 thành phần của GioHang, R4 chọn đúng 1 BienThe).
 * Không có id riêng: khóa chính là (giỏ, biến thể). Biến thể bị xóa ở trang quản trị thì dòng giỏ tự xóa theo
 * (ON DELETE CASCADE); biến thể / sản phẩm bị ẩn thì dòng vẫn còn và báo "ngừng bán".
 * Giá không chép vào dòng giỏ: luôn tính theo giá hiện tại của biến thể (khác MucDonHang).
 */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MucGioHang {

    @EmbeddedId
    private MucGioHangId id;

    @MapsId("gioHangId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "gio_hang_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private GioHang gioHang;

    @MapsId("bienTheId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "bien_the_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private BienThe bienThe;

    @Column(nullable = false)
    private int soLuong;

    @Column(nullable = false, updatable = false)
    private LocalDateTime ngayThem;

    MucGioHang(GioHang gioHang, BienThe bienThe, int soLuong) {
        this.id = new MucGioHangId(gioHang.getId(), bienThe.getId());
        this.gioHang = gioHang;
        this.bienThe = bienThe;
        this.ngayThem = LocalDateTime.now();
        datSoLuong(soLuong);
    }

    void datSoLuong(int soLuong) {
        if (soLuong <= 0) {
            throw new IllegalArgumentException("Số lượng phải lớn hơn 0");
        }
        this.soLuong = soLuong;
    }

    /** Thành tiền theo giá hiện tại của biến thể. */
    public long thanhTien() {
        return bienThe.giaHienTai() * soLuong;
    }

    /** Biến thể và sản phẩm còn bán, đủ hàng cho số lượng đang chọn. */
    public boolean coTheMua() {
        return bienThe.isDangBan() && bienThe.getSanPham().isDangBan() && soLuong <= bienThe.conLai();
    }
}
