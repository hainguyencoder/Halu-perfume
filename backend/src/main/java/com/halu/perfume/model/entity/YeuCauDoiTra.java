package com.halu.perfume.model.entity;

import com.halu.perfume.exception.NghiepVuException;
import com.halu.perfume.model.enums.BuocDoiTra;
import com.halu.perfume.model.enums.HinhThucDT;
import com.halu.perfume.model.enums.KetQuaKT;
import com.halu.perfume.model.enums.TrangThaiDT;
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
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Yêu cầu đổi trả của khách cho một đơn đã giao (UC06, UC20; sơ đồ S10, S18, hoạt động 2.3; R17).
 * Gồm các MucDoiTra (R23: chai nào, bao nhiêu chai). Trạng thái chỉ đổi theo sơ đồ (TrangThaiDT):
 * CHO_DUYET → DA_DUYET (NV bán hàng duyệt, khách gửi hàng về) → kho kiểm tra (ghi số chai hỏng, nhập lại kho)
 * → HOAN_TAT (NV bán hàng đã hoàn tiền hoặc tạo đơn đổi); hoặc → TU_CHOI (kèm lý do).
 * Người xử lý từng bước lưu dạng "Họ tên (email)" như lịch sử đơn.
 */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(indexes = @Index(name = "idx_doi_tra_trang_thai", columnList = "trangThai"))
public class YeuCauDoiTra {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** R17: mỗi yêu cầu gắn với đúng 1 đơn. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(nullable = false, updatable = false)
    private DonHang donHang;

    @Column(nullable = false, length = 1000, updatable = false)
    private String lyDo;

    /** Ảnh chai khách chụp (/uploads/doi-tra/…), có thể trống. */
    @Column(length = 300, updatable = false)
    private String anh;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20, updatable = false)
    private HinhThucDT hinhThuc;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TrangThaiDT trangThai;

    /** Tóm tắt kết quả kho kiểm tra; null = chưa kiểm tra. */
    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private KetQuaKT ketQuaKiemTra;

    /** Số tiền đã hoàn cho khách khi hoàn tất (hình thức HOAN_TIEN); 0 với đổi hàng. */
    @Column(nullable = false)
    private long soTienHoan;

    @Column(nullable = false, updatable = false)
    private LocalDateTime ngayTao;

    /** Lời nhắn của NV bán hàng cho khách: hướng dẫn gửi hàng về (khi duyệt) hoặc lý do từ chối. */
    @Column(length = 1000)
    private String phanHoi;

    @Column(length = 200)
    private String nguoiDuyet;

    private LocalDateTime ngayDuyet;

    @Column(length = 500)
    private String ghiChuKiemTra;

    @Column(length = 200)
    private String nguoiKiemTra;

    private LocalDateTime ngayKiemTra;

    /**
     * (Lát 9 nâng cấp 2026-11-26) Phí ship cửa hàng đã trả cho kiện hàng khách gửi về ("người nhận trả cước"), NV kho nhập lúc
     * kiểm tra (0 = không mất phí). Chi phí hao hụt của đổi trả, dùng cho thống kê; không cộng / trừ vào tiền hoàn của khách.
     * null = yêu cầu kiểm tra trước nâng cấp, chưa có số.
     */
    private Long phiShipHoanVe;

    /** Ghi chú lúc hoàn tất (mã giao dịch hoàn tiền, ghi chú đổi hàng). */
    @Column(length = 500)
    private String ghiChuHoanTat;

    @Column(length = 200)
    private String nguoiHoanTat;

    private LocalDateTime ngayHoanTat;

    /**
     * (Lát 9 nâng cấp 2026-11-20) Tài khoản khách muốn nhận tiền hoàn – khách nhập khi gửi yêu cầu HOAN_TIEN cho đơn
     * COD / chuyển khoản (nhân viên chuyển khoản tay). Có đủ ngân hàng + số tài khoản + chủ tài khoản, hoặc ảnh mã QR, hoặc cả hai.
     */
    @Column(length = 100, updatable = false)
    private String nganHangNhan;

    @Column(length = 30, updatable = false)
    private String soTaiKhoanNhan;

    @Column(length = 100, updatable = false)
    private String chuTaiKhoanNhan;

    /** Ảnh mã QR tài khoản ngân hàng của khách (/uploads/doi-tra/…). */
    @Column(length = 300, updatable = false)
    private String anhQrNhan;

    /** R24: đơn mới tạo cho hàng đổi (hình thức DOI_HANG). */
    @ManyToOne(fetch = FetchType.LAZY)
    private DonHang donDoi;

    @OneToMany(mappedBy = "yeuCau", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<MucDoiTra> danhSachMuc = new ArrayList<>();

    public YeuCauDoiTra(DonHang donHang, HinhThucDT hinhThuc, String lyDo, String anh) {
        this.donHang = donHang;
        this.hinhThuc = hinhThuc;
        this.lyDo = lyDo;
        this.anh = anh;
        this.trangThai = TrangThaiDT.CHO_DUYET;
        this.ngayTao = LocalDateTime.now();
    }

    /** Ghi tài khoản nhận tiền hoàn lúc tạo yêu cầu (service đã kiểm tra đủ thông tin). */
    public void ganTaiKhoanNhan(String nganHang, String soTaiKhoan, String chuTaiKhoan, String anhQr) {
        this.nganHangNhan = nganHang;
        this.soTaiKhoanNhan = soTaiKhoan;
        this.chuTaiKhoanNhan = chuTaiKhoan;
        this.anhQrNhan = anhQr;
    }

    public void themMuc(MucDonHang mucDonHang, int soLuong) {
        danhSachMuc.add(new MucDoiTra(this, mucDonHang, soLuong));
    }

    // ----- Nghiệp vụ (sơ đồ lớp) -----

    /** NV bán hàng duyệt, hướng dẫn khách gửi hàng về: CHO_DUYET → DA_DUYET. */
    public void duyet(String nhanVien, String huongDan) {
        doiTrangThai(TrangThaiDT.DA_DUYET);
        this.phanHoi = huongDan;
        this.nguoiDuyet = nhanVien;
        this.ngayDuyet = LocalDateTime.now();
    }

    /** Từ chối kèm lý do: lúc chờ duyệt, hoặc đã duyệt mà kho chưa nhận / kiểm tra hàng. */
    public void tuChoi(String nhanVien, String lyDoTuChoi) {
        if (daKiemTra()) {
            throw NghiepVuException.xungDot("Kho đã kiểm tra và nhập hàng trả, không từ chối được nữa");
        }
        doiTrangThai(TrangThaiDT.TU_CHOI);
        this.phanHoi = lyDoTuChoi;
        if (nguoiDuyet == null) {
            this.nguoiDuyet = nhanVien;
            this.ngayDuyet = LocalDateTime.now();
        } else {
            this.nguoiHoanTat = nhanVien;
            this.ngayHoanTat = LocalDateTime.now();
        }
    }

    /**
     * Kho đã nhận và kiểm tra hàng (số chai hỏng từng dòng đã ghi vào MucDoiTra trước đó).
     * Tóm tắt: có chai hỏng → HONG, không → NGUYEN_VEN. Vẫn DA_DUYET, chờ NV bán hàng hoàn tất.
     */
    public void ghiKetQuaKiemTra(String nhanVienKho, String ghiChu, long phiShipHoanVe) {
        if (trangThai != TrangThaiDT.DA_DUYET || daKiemTra()) {
            throw NghiepVuException.xungDot("Yêu cầu không ở bước chờ kho kiểm tra");
        }
        boolean coHong = danhSachMuc.stream().anyMatch(m -> m.getSoHong() != null && m.getSoHong() > 0);
        this.ketQuaKiemTra = coHong ? KetQuaKT.HONG : KetQuaKT.NGUYEN_VEN;
        this.phiShipHoanVe = phiShipHoanVe;
        this.ghiChuKiemTra = ghiChu;
        this.nguoiKiemTra = nhanVienKho;
        this.ngayKiemTra = LocalDateTime.now();
    }

    /**
     * (Lát 9 nâng cấp 2026-11-24) NV kho sửa kết quả kiểm tra đã ghi nhầm (số chai hỏng từng dòng đã đổi ở MucDoiTra trước đó).
     * Được sửa khi đã kiểm tra và yêu cầu chưa bị từ chối (đang chờ hoàn tất hoặc đã hoàn tất). Không đổi trạng thái, không đổi
     * tiền đã hoàn / đơn đổi; tính lại tóm tắt ketQuaKiemTra và ghi thêm dòng "Sửa …" vào ghiChuKiemTra (giữ phần mới nhất ≤ 500 ký tự).
     * (Nâng cấp 2026-11-26) phiShipMoi khác null = sửa luôn phí ship hoàn về.
     */
    public void suaKetQuaKiemTra(String ghiChuSua, Long phiShipMoi) {
        if (!daKiemTra() || trangThai == TrangThaiDT.TU_CHOI) {
            throw NghiepVuException.xungDot("Yêu cầu chưa được kho kiểm tra hoặc đã bị từ chối, không sửa kết quả được");
        }
        if (phiShipMoi != null) {
            this.phiShipHoanVe = phiShipMoi;
        }
        boolean coHong = danhSachMuc.stream().anyMatch(m -> m.getSoHong() != null && m.getSoHong() > 0);
        this.ketQuaKiemTra = coHong ? KetQuaKT.HONG : KetQuaKT.NGUYEN_VEN;
        String moi = ghiChuKiemTra == null ? ghiChuSua : ghiChuKiemTra + "\n" + ghiChuSua;
        this.ghiChuKiemTra = moi.length() > 500 ? moi.substring(moi.length() - 500) : moi;
    }

    /** Đã hoàn tiền (soTienHoan) hoặc đã tạo đơn đổi (donDoi): DA_DUYET → HOAN_TAT. Kho phải kiểm tra trước. */
    public void hoanTat(String nhanVien, long soTienHoan, DonHang donDoi, String ghiChu) {
        if (!daKiemTra()) {
            throw NghiepVuException.xungDot("Kho chưa kiểm tra hàng trả về, chưa hoàn tất được");
        }
        doiTrangThai(TrangThaiDT.HOAN_TAT);
        this.soTienHoan = soTienHoan;
        this.donDoi = donDoi;
        this.ghiChuHoanTat = ghiChu;
        this.nguoiHoanTat = nhanVien;
        this.ngayHoanTat = LocalDateTime.now();
    }

    public boolean daKiemTra() {
        return ngayKiemTra != null;
    }

    public BuocDoiTra buoc() {
        return switch (trangThai) {
            case CHO_DUYET -> BuocDoiTra.CHO_DUYET;
            case DA_DUYET -> daKiemTra() ? BuocDoiTra.CHO_HOAN_TAT : BuocDoiTra.CHO_KIEM_TRA;
            case TU_CHOI -> BuocDoiTra.TU_CHOI;
            case HOAN_TAT -> BuocDoiTra.HOAN_TAT;
        };
    }

    /** Tổng số chai khách trả. */
    public int tongSoLuong() {
        return danhSachMuc.stream().mapToInt(MucDoiTra::getSoLuong).sum();
    }

    /**
     * Giá trị hàng trả = tiền các chai trả theo giá đã mua, trừ phần mã giảm giá của đơn chia theo tỉ lệ
     * (không tính phí giao hàng). Dùng làm số tiền hoàn đề xuất, và số tiền được trừ vào đơn đổi.
     */
    public long giaTriHangTra() {
        long tienHang = danhSachMuc.stream().mapToLong(m -> m.getMucDonHang().getDonGia() * m.getSoLuong()).sum();
        long tamTinh = donHang.getTamTinh();
        if (tamTinh <= 0 || donHang.getGiamGia() <= 0) {
            return tienHang;
        }
        return Math.floorDiv(Math.multiplyExact(tienHang, tamTinh - donHang.getGiamGia()), tamTinh);
    }

    private void doiTrangThai(TrangThaiDT moi) {
        if (!trangThai.chuyenDuocSang().contains(moi)) {
            throw NghiepVuException.xungDot("Yêu cầu đổi trả #" + id + " đang ở trạng thái " + trangThai
                    + ", không chuyển sang " + moi + " được (có thể người khác vừa xử lý, hãy tải lại)");
        }
        this.trangThai = moi;
    }
}
