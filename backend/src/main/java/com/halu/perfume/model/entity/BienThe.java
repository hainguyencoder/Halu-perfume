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
import org.hibernate.annotations.DynamicUpdate;

/**
 * Biến thể = một dung tích của sản phẩm (ví dụ Chanel No.5 100ml). Giá và tồn kho nằm ở đây (R5).
 * Tồn kho không sửa ở màn hình sản phẩm: biến thể mới có tonThuc = 0, chờ nhập kho.
 * Số tồn chỉ đổi qua các phương thức kho bên dưới, luôn giữ tonThuc ≥ dangGiu ≥ 0; mỗi lần đổi
 * KhoService ghi thêm 1 dòng BienDongKho (R9).
 * (Lát 13) Biến thể hàng chiết có bienTheNguon = chai nguồn được chiết ra (R26); biến thể thường để trống.
 * DynamicUpdate: sửa giá ở form sản phẩm chỉ ghi cột giá, không ghi đè số tồn vừa được kho cập nhật.
 */
@Entity
@Getter
@DynamicUpdate
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class BienThe {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(nullable = false)
    private SanPham sanPham;

    /** Mã hàng, duy nhất. Tự tạo = tên sản phẩm không dấu + "-" + dung tích (QuanLySanPhamService). */
    @Column(nullable = false, unique = true, length = 250)
    private String sku;

    @Column(nullable = false)
    private int dungTichMl;

    @Column(nullable = false)
    private long gia;

    /** Giá đang khuyến mãi; null = không khuyến mãi. Luôn nhỏ hơn gia. */
    private Long giaKhuyenMai;

    /** (Lát 13, R26) Chai nguồn mà biến thể chiết này được chiết từ đó; null = không phải hàng chiết. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "bien_the_nguon_id")
    private BienThe bienTheNguon;

    /** Số chai thật đang có trong kho. */
    @Column(nullable = false)
    private int tonThuc = 0;

    /** Số chai đang giữ cho đơn chưa giao. */
    @Column(nullable = false)
    private int dangGiu = 0;

    @Column(nullable = false)
    private boolean dangBan = true;

    public BienThe(String sku, int dungTichMl, long gia, Long giaKhuyenMai, boolean dangBan) {
        capNhat(sku, dungTichMl, gia, giaKhuyenMai, dangBan);
    }

    public void capNhat(String sku, int dungTichMl, long gia, Long giaKhuyenMai, boolean dangBan) {
        this.sku = sku;
        this.dungTichMl = dungTichMl;
        this.gia = gia;
        this.giaKhuyenMai = giaKhuyenMai;
        this.dangBan = dangBan;
    }

    /** Gắn / bỏ chai nguồn (null = bỏ). Ràng buộc (nguồn không phải hàng chiết, dung tích lớn hơn…) kiểm ở service. */
    public void datNguon(BienThe nguon) {
        this.bienTheNguon = nguon;
    }

    /** Hàng chiết = có chai nguồn. */
    public boolean laHangChiet() {
        return bienTheNguon != null;
    }

    void ganSanPham(SanPham sanPham) {
        this.sanPham = sanPham;
    }

    /** Số chai còn bán được = tồn thật trừ đang giữ. */
    public int conLai() {
        return Math.max(0, tonThuc - dangGiu);
    }

    /** Giá khách trả: giá khuyến mãi nếu có, không thì giá gốc. */
    public long giaHienTai() {
        return dangKhuyenMai() ? giaKhuyenMai : gia;
    }

    public boolean dangKhuyenMai() {
        return giaKhuyenMai != null && giaKhuyenMai > 0 && giaKhuyenMai < gia;
    }

    /** Còn hàng để bán trên web: đang bán và còn ít nhất 1 chai. */
    public boolean conHang() {
        return dangBan && conLai() > 0;
    }

    /** Còn hàng trong kho (còn tồn hoặc đang giữ): không được xóa, chỉ được ẩn. */
    public boolean coTonKho() {
        return tonThuc > 0 || dangGiu > 0;
    }

    // ----- Kho (sơ đồ hoạt động 2.5; giữ / nhả / xuất dùng ở lát 5, 6) -----

    /** Nhập hàng về (từ nhà cung cấp, hoặc hàng trả nguyên vẹn): tonThuc tăng. */
    public void nhapKho(int sl) {
        kiemSoDuong(sl);
        tonThuc = Math.addExact(tonThuc, sl);
    }

    /** Chai hỏng / mất: tonThuc giảm, chỉ được trừ vào phần chưa giữ cho đơn. */
    public void ghiHong(int sl) {
        kiemSoDuong(sl);
        if (sl > conLai()) {
            throw new IllegalStateException("Số hỏng vượt số chai không bị giữ cho đơn");
        }
        tonThuc -= sl;
    }

    /** (Lát 13) Mở chai để chiết: tonThuc giảm, chỉ lấy chai chưa giữ cho đơn. */
    public void xuatChiet(int sl) {
        kiemSoDuong(sl);
        if (sl > conLai()) {
            throw new IllegalStateException("Số chai chiết vượt số chai không bị giữ cho đơn");
        }
        tonThuc -= sl;
    }

    /** Kiểm kê: tonThuc = số đếm thực tế. Trả về chênh lệch (+ thừa, − thiếu). */
    public int dieuChinh(int soThucTe) {
        if (soThucTe < dangGiu) {
            throw new IllegalStateException("Số thực tế nhỏ hơn số đang giữ cho đơn");
        }
        int chenhLech = soThucTe - tonThuc;
        tonThuc = soThucTe;
        return chenhLech;
    }

    /** Giữ hàng cho đơn chưa giao. false = không đủ hàng bán được (không đổi gì). */
    public boolean giuHang(int sl) {
        kiemSoDuong(sl);
        if (sl > conLai()) {
            return false;
        }
        dangGiu += sl;
        return true;
    }

    /** Nhả hàng đang giữ khi đơn bị hủy / quá hạn. */
    public void nhaHang(int sl) {
        kiemSoDuong(sl);
        if (sl > dangGiu) {
            throw new IllegalStateException("Nhả nhiều hơn số đang giữ");
        }
        dangGiu -= sl;
    }

    /** Bàn giao shipper: hàng đang giữ rời kho, tonThuc và dangGiu cùng giảm. */
    public void xuatKho(int sl) {
        kiemSoDuong(sl);
        if (sl > dangGiu) {
            throw new IllegalStateException("Xuất nhiều hơn số đang giữ");
        }
        dangGiu -= sl;
        tonThuc -= sl;
    }

    private static void kiemSoDuong(int sl) {
        if (sl <= 0) {
            throw new IllegalArgumentException("Số lượng phải lớn hơn 0");
        }
    }
}
