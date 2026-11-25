package com.halu.perfume.model.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.OrderBy;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Giỏ hàng của một khách (R2: mỗi người tối đa 1 giỏ, tạo khi thêm sản phẩm lần đầu; xóa tài khoản thì xóa giỏ).
 * Chứa các MucGioHang (R3). Bỏ vào giỏ KHÔNG giữ hàng: chỉ khi đặt hàng (lát 5) mới giữ hàng trong kho.
 * Kiểm tra còn hàng / giới hạn số lượng nằm ở GioHangService; datHang() của sơ đồ lớp làm ở lát 5.
 */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class GioHang {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(nullable = false, unique = true, updatable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private NguoiDung nguoiDung;

    @Column(nullable = false)
    private LocalDateTime ngayCapNhat;

    /** Dòng mới thêm đứng đầu. */
    @OneToMany(mappedBy = "gioHang", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("ngayThem DESC")
    private List<MucGioHang> danhSachMuc = new ArrayList<>();

    public GioHang(NguoiDung nguoiDung) {
        this.nguoiDung = nguoiDung;
        this.ngayCapNhat = LocalDateTime.now();
    }

    public Optional<MucGioHang> timMuc(Long bienTheId) {
        return danhSachMuc.stream().filter(m -> m.getBienThe().getId().equals(bienTheId)).findFirst();
    }

    /** Thêm biến thể vào giỏ; đã có thì cộng dồn số lượng. Trả về dòng giỏ sau khi thêm. */
    public MucGioHang themSanPham(BienThe bienThe, int sl) {
        Optional<MucGioHang> daCo = timMuc(bienThe.getId());
        MucGioHang muc;
        if (daCo.isPresent()) {
            muc = daCo.get();
            muc.datSoLuong(muc.getSoLuong() + sl);
        } else {
            muc = new MucGioHang(this, bienThe, sl);
            danhSachMuc.addFirst(muc);
        }
        danhDauCapNhat();
        return muc;
    }

    public void capNhatSoLuong(MucGioHang muc, int sl) {
        muc.datSoLuong(sl);
        danhDauCapNhat();
    }

    public void xoaMuc(MucGioHang muc) {
        danhSachMuc.remove(muc);
        danhDauCapNhat();
    }

    /** Làm trống giỏ (bấm Xóa hết, hoặc sau khi đặt hàng xong – R21). */
    public void lamTrong() {
        danhSachMuc.clear();
        danhDauCapNhat();
    }

    /** Tạm tính theo giá hiện tại, chỉ cộng các dòng đang mua được. */
    public long tinhTamTinh() {
        return danhSachMuc.stream().filter(MucGioHang::coTheMua).mapToLong(MucGioHang::thanhTien).sum();
    }

    private void danhDauCapNhat() {
        this.ngayCapNhat = LocalDateTime.now();
    }
}
