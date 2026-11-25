package com.halu.perfume.model.entity;

import com.halu.perfume.exception.NghiepVuException;
import com.halu.perfume.model.enums.KenhBan;
import com.halu.perfume.model.enums.PhuongThuc;
import com.halu.perfume.model.enums.TrangThaiDon;
import jakarta.persistence.CascadeType;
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
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Đơn hàng (UC10). Người nhận, số điện thoại, địa chỉ được chép từ sổ địa chỉ lúc đặt.
 * Gồm các MucDonHang (R11), đúng 1 ThanhToan (R14), lịch sử trạng thái (R16); dùng tối đa 1 mã giảm giá (R13).
 * Trạng thái chỉ đổi qua doiTrangThai theo đúng sơ đồ trạng thái, mỗi lần ghi 1 dòng LichSuTrangThaiDon.
 * Giữ / nhả hàng trong kho không làm ở đây mà ở service (qua KhoService).
 * Đơn giao tận nơi có 0..1 VanDon (R15), tạo khi đang đóng gói; đơn nhận tại quầy không có vận đơn.
 * Lát 9: đơn đã giao có thể phát sinh YeuCauDoiTra (R17, phía yêu cầu giữ khóa ngoại); hết hạn đổi trả → HOAN_TAT.
 */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(indexes = {
        @Index(name = "idx_don_hang_trang_thai", columnList = "trangThai"),
        @Index(name = "idx_don_hang_ngay_dat", columnList = "ngayDat")
})
public class DonHang {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Ví dụ HL261108K7QD; cũng là nội dung chuyển khoản. */
    @Column(nullable = false, unique = true, length = 20, updatable = false)
    private String maDon;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20, updatable = false)
    private KenhBan kenh;

    /** R10. Đơn web luôn có; đơn tại quầy cho khách lẻ (lát 6) có thể để trống. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(updatable = false)
    private NguoiDung nguoiDung;

    @Column(nullable = false, length = 100)
    private String nguoiNhan;

    @Column(nullable = false, length = 15)
    private String sdtNhan;

    @Column(nullable = false, length = 500)
    private String diaChiGiao;

    @Column(length = 500)
    private String ghiChu;

    @Column(nullable = false)
    private long tamTinh;

    @Column(nullable = false)
    private long phiShip;

    @Column(nullable = false)
    private long giamGia;

    @Column(nullable = false)
    private long tongTien;

    @ManyToOne(fetch = FetchType.LAZY)
    private MaGiamGia maGiamGia;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TrangThaiDon trangThai;

    @Column(nullable = false, updatable = false)
    private LocalDateTime ngayDat;

    @OneToMany(mappedBy = "donHang", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<MucDonHang> danhSachMuc = new ArrayList<>();

    @OneToOne(mappedBy = "donHang", cascade = CascadeType.ALL, orphanRemoval = true)
    private ThanhToan thanhToan;

    @OneToMany(mappedBy = "donHang", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("thoiGian, id")
    private List<LichSuTrangThaiDon> lichSu = new ArrayList<>();

    /** R15. Tạo khi kho đóng gói (nhân viên kho nhập tay, lát 6). */
    @OneToOne(mappedBy = "donHang", cascade = CascadeType.ALL, orphanRemoval = true)
    private VanDon vanDon;

    public DonHang(String maDon, KenhBan kenh, NguoiDung nguoiDung, String nguoiNhan, String sdtNhan,
                   String diaChiGiao, String ghiChu) {
        this.maDon = maDon;
        this.kenh = kenh;
        this.nguoiDung = nguoiDung;
        this.nguoiNhan = nguoiNhan;
        this.sdtNhan = sdtNhan;
        this.diaChiGiao = diaChiGiao;
        this.ghiChu = ghiChu;
        this.ngayDat = LocalDateTime.now();
        this.trangThai = TrangThaiDon.CHO_XAC_NHAN;
    }

    // ----- Lập đơn (gọi theo thứ tự: themMuc… → apDungMa? → chotTien → taoThanhToan → batDau) -----

    /** Chép tên, dung tích, giá hiện tại của biến thể vào dòng đơn. Hàng phải được giữ trước ở KhoService. */
    public void themMuc(BienThe bienThe, int soLuong) {
        danhSachMuc.add(new MucDonHang(this, bienThe, soLuong));
    }

    public void apDungMa(MaGiamGia ma) {
        this.maGiamGia = ma;
    }

    /** Tính tạm tính từ các dòng, rồi chốt phí giao hàng, tiền giảm và tổng tiền. */
    public void chotTien(long phiShip, long giamGia) {
        this.tamTinh = danhSachMuc.stream().mapToLong(MucDonHang::thanhTien).sum();
        this.phiShip = phiShip;
        this.giamGia = Math.min(giamGia, tamTinh);
        this.tongTien = tinhTongTien();
    }

    public void taoThanhToan(PhuongThuc phuongThuc, LocalDateTime hanThanhToan) {
        this.thanhToan = new ThanhToan(this, phuongThuc, tongTien, maDon, hanThanhToan);
    }

    /** Ghi dòng lịch sử đầu tiên (đơn vừa tạo, CHO_XAC_NHAN). */
    public void batDau(String nguoiTao, String ghiChu) {
        lichSu.add(new LichSuTrangThaiDon(this, null, trangThai, nguoiTao, ghiChu));
    }

    // ----- Nghiệp vụ -----

    public long tinhTongTien() {
        return Math.max(0, tamTinh + phiShip - giamGia);
    }

    /** Chuyển trạng thái theo đúng sơ đồ; sai thì báo lỗi 409. Ghi một dòng lịch sử. */
    public void doiTrangThai(TrangThaiDon moi, String nguoiDoi, String ghiChu) {
        if (!trangThai.chuyenDuocSang(moi)) {
            throw NghiepVuException.xungDot("Đơn " + maDon + " đang ở trạng thái " + trangThai
                    + ", không chuyển sang " + moi + " được");
        }
        lichSu.add(new LichSuTrangThaiDon(this, trangThai, moi, nguoiDoi, ghiChu));
        this.trangThai = moi;
    }

    public void xacNhan(String nhanVien, String ghiChu) {
        doiTrangThai(TrangThaiDon.DA_XAC_NHAN, nhanVien, ghiChu);
    }

    /** Tạo vận đơn (CHO_LAY) khi đơn đang đóng gói. tienThuHo: COD chưa trả tiền thì shipper thu tổng tiền. */
    public VanDon taoVanDon(String donVi, String maVanDon, long phiShipThat) {
        if (trangThai != TrangThaiDon.DANG_DONG_GOI) {
            throw NghiepVuException.xungDot("Chỉ tạo vận đơn khi đơn đang đóng gói");
        }
        if (vanDon != null) {
            throw NghiepVuException.xungDot("Đơn " + maDon + " đã có vận đơn");
        }
        long thuHo = thanhToan.getPhuongThuc() == PhuongThuc.COD && !thanhToan.getTrangThai().daNhanTien()
                ? tongTien : 0;
        this.vanDon = new VanDon(this, donVi, maVanDon, phiShipThat, thuHo);
        return vanDon;
    }

    public void huy(String lyDo, String nguoiDoi) {
        doiTrangThai(TrangThaiDon.DA_HUY, nguoiDoi, lyDo);
    }

    /** Lát 9: lúc khách nhận hàng (dòng lịch sử chuyển sang DA_GIAO gần nhất); chưa giao = null. Tính hạn đổi trả từ đây. */
    public LocalDateTime thoiDiemGiao() {
        for (int i = lichSu.size() - 1; i >= 0; i--) {
            if (lichSu.get(i).getDenTrangThai() == TrangThaiDon.DA_GIAO) {
                return lichSu.get(i).getThoiGian();
            }
        }
        return null;
    }

    /** Khách tự hủy được khi đơn còn chờ xác nhận (S9). */
    public boolean coTheHuy() {
        return trangThai == TrangThaiDon.CHO_XAC_NHAN;
    }

    /** Khách bấm "Đã nhận được hàng" được khi đơn đang giao và vận đơn chưa bị ghi hoàn về. */
    public boolean coTheXacNhanNhan() {
        return trangThai == TrangThaiDon.DANG_GIAO && vanDon != null
                && vanDon.getTrangThai() == com.halu.perfume.model.enums.TrangThaiVD.DANG_GIAO;
    }
}
