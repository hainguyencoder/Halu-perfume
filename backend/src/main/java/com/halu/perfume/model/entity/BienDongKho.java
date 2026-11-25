package com.halu.perfume.model.entity;

import com.halu.perfume.model.enums.LoaiBienDong;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Một dòng lịch sử kho của biến thể (R9). Chỉ thêm, không sửa, không xóa (để tra soát).
 * soLuong có dấu: + là tăng, − là giảm. Với GIU_HANG / NHA_GIU là thay đổi của dangGiu,
 * các loại khác là thay đổi của tonThuc. tonSau = tonThuc ngay sau lần thay đổi.
 */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(indexes = {
        @Index(name = "idx_bien_dong_kho_thoi_gian", columnList = "thoiGian"),
        @Index(name = "idx_bien_dong_kho_ma_phieu", columnList = "maPhieu")
})
public class BienDongKho {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(nullable = false, updatable = false)
    private BienThe bienThe;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20, updatable = false)
    private LoaiBienDong loai;

    @Column(nullable = false, updatable = false)
    private int soLuong;

    @Column(nullable = false, updatable = false)
    private int tonSau;

    /** Mã phiếu gom các dòng của cùng một phiếu: phiếu chiết CH… (lát 13), phiếu nhập PN…; loại khác để trống. */
    @Column(length = 20, updatable = false)
    private String maPhieu;

    /** (R27) Phiếu nhập chứa dòng NHAP này; dòng nhập cũ (trước khi có phiếu nhập) và các loại khác để trống. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(updatable = false)
    private PhieuNhap phieuNhap;

    /** Lý do, mã phiếu, nhà cung cấp, chứng từ, mã đơn… */
    @Column(length = 1000, updatable = false)
    private String ghiChu;

    /** Ảnh chụp chai hỏng (nếu có), đường dẫn /uploads/kho/... */
    @Column(length = 255, updatable = false)
    private String anh;

    /** Ai làm: "Họ tên (email)" của nhân viên, hoặc "Hệ thống" với việc tự động. */
    @Column(nullable = false, length = 200, updatable = false)
    private String nguoiThucHien;

    @Column(nullable = false, updatable = false)
    private LocalDateTime thoiGian;

    /** Ghi lại thay đổi vừa xảy ra trên biến thể (gọi sau khi đã đổi số tồn của bienThe). */
    public BienDongKho(BienThe bienThe, LoaiBienDong loai, int soLuong, String ghiChu, String anh,
                       String nguoiThucHien) {
        this(bienThe, loai, soLuong, null, ghiChu, anh, nguoiThucHien);
    }

    public BienDongKho(BienThe bienThe, LoaiBienDong loai, int soLuong, String maPhieu, String ghiChu, String anh,
                       String nguoiThucHien) {
        this.maPhieu = maPhieu;
        this.bienThe = bienThe;
        this.loai = loai;
        this.soLuong = soLuong;
        this.tonSau = bienThe.getTonThuc();
        this.ghiChu = ghiChu;
        this.anh = anh;
        this.nguoiThucHien = nguoiThucHien;
        this.thoiGian = LocalDateTime.now();
    }

    /** Một dòng của phiếu nhập (loại NHAP, cùng maPhieu với phiếu). */
    public BienDongKho(BienThe bienThe, int soLuong, PhieuNhap phieuNhap, String ghiChu, String nguoiThucHien) {
        this(bienThe, LoaiBienDong.NHAP, soLuong, phieuNhap.getMaPhieu(), ghiChu, null, nguoiThucHien);
        this.phieuNhap = phieuNhap;
    }
}
