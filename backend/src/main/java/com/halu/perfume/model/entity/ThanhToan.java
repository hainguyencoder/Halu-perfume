package com.halu.perfume.model.entity;

import com.halu.perfume.exception.NghiepVuException;
import com.halu.perfume.model.enums.PhuongThuc;
import com.halu.perfume.model.enums.TrangThaiTT;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Bản ghi tiền của đơn (R14: mỗi đơn đúng 1 bản ghi). Trạng thái theo sơ đồ trạng thái Thanh toán.
 * noiDungCK = mã đơn: khách ghi vào nội dung chuyển khoản để nhân viên đối soát (lát 7).
 * hanThanhToan (thêm so với drawio): hạn trả tiền của cách trả trước (chuyển khoản, VNPay, MoMo); COD = null.
 * Quá hạn mà vẫn CHUA_THANH_TOAN thì tác vụ HuyDonQuaHanScheduler hủy đơn, nhả hàng.
 * Lát 6: xacNhanChuyenKhoan (đơn tại quầy NV thấy tiền đã vào), ghiDaThuHo (COD giao xong / thu tiền mặt tại quầy).
 * Lát 7: doiSoatCOD (CHO_THU_HO → DA_DOI_SOAT); xác nhận chuyển khoản ở trang Đối soát dùng lại xacNhanChuyenKhoan.
 * Lát 9: hoanTien (DA_THANH_TOAN / DA_DOI_SOAT → HOAN_TIEN, cộng dồn soTienHoan; đơn hủy đã trả tiền hoặc đổi trả).
 * Lát 12 (VNPay / MoMo): maThamChieu = mã gửi cổng ở lần tạo link gần nhất ("maDon-yyyyMMddHHmmss", mỗi lần một mã
 * vì cổng không nhận mã trùng); khi đã trả tiền là mã của lần trả thành công (dùng để tra cứu, hoàn tiền).
 * ketQuaCong = lý do lần trả gần nhất không thành công (hiện cho khách). xacNhanOnline thay cho xuLyIPN của sơ đồ lớp.
 */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ThanhToan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(nullable = false, unique = true, updatable = false)
    private DonHang donHang;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20, updatable = false)
    private PhuongThuc phuongThuc;

    /** Số tiền khách phải trả = tổng tiền của đơn. */
    @Column(nullable = false)
    private long soTien;

    @Column(length = 50)
    private String noiDungCK;

    /** Mã giao dịch của cổng / ngân hàng (khi đã nhận tiền). */
    @Column(length = 100)
    private String maGiaoDich;

    private LocalDateTime thoiGianTT;

    @Column(nullable = false)
    private long soTienHoan;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TrangThaiTT trangThai;

    private LocalDateTime hanThanhToan;

    /** Lát 9: lần hoàn tiền gần nhất. */
    private LocalDateTime thoiGianHoan;

    /** Lát 9: mã giao dịch / ghi chú các lần hoàn tiền (nối bằng " · "). */
    @Column(length = 500)
    private String ghiChuHoan;

    /** Lát 12: mã tham chiếu đã gửi cổng VNPay / MoMo (vnp_TxnRef / orderId). */
    @Column(length = 40)
    private String maThamChieu;

    /** Lát 12: kết quả không thành công gần nhất cổng báo về (khách hủy, không đủ số dư…); trả được thì xóa. */
    @Column(length = 255)
    private String ketQuaCong;

    ThanhToan(DonHang donHang, PhuongThuc phuongThuc, long soTien, String noiDungCK, LocalDateTime hanThanhToan) {
        this.donHang = donHang;
        this.phuongThuc = phuongThuc;
        this.soTien = soTien;
        this.noiDungCK = noiDungCK;
        this.hanThanhToan = phuongThuc.traTruoc() ? hanThanhToan : null;
        this.trangThai = TrangThaiTT.CHUA_THANH_TOAN;
    }

    /** Cách trả trước, chưa nhận tiền và đã qua hạn. */
    public boolean quaHan(LocalDateTime luc) {
        return phuongThuc.traTruoc() && trangThai == TrangThaiTT.CHUA_THANH_TOAN
                && hanThanhToan != null && luc.isAfter(hanThanhToan);
    }

    /** Nhân viên xác nhận tiền chuyển khoản đã vào tài khoản: CHUA_THANH_TOAN → DA_THANH_TOAN. */
    public void xacNhanChuyenKhoan(String maGiaoDich) {
        if (phuongThuc != PhuongThuc.CHUYEN_KHOAN) {
            throw NghiepVuException.xungDot("Đơn không thanh toán bằng chuyển khoản");
        }
        doiTrangThai(TrangThaiTT.DA_THANH_TOAN);
        this.maGiaoDich = maGiaoDich == null || maGiaoDich.isBlank() ? null : maGiaoDich.trim();
        this.thoiGianTT = LocalDateTime.now();
    }

    /** Lát 12: khách vừa được chuyển sang cổng với mã tham chiếu mới. */
    public void batDauThanhToanOnline(String maThamChieu) {
        if (!phuongThuc.online()) {
            throw NghiepVuException.xungDot("Đơn không thanh toán bằng VNPay / MoMo");
        }
        if (trangThai != TrangThaiTT.CHUA_THANH_TOAN) {
            throw NghiepVuException.xungDot("Đơn đã được thanh toán");
        }
        this.maThamChieu = maThamChieu;
        this.ketQuaCong = null;
    }

    /**
     * Lát 12 – cổng báo đã trả tiền (IPN hợp lệ hoặc tra cứu thấy thành công): CHUA_THANH_TOAN → DA_THANH_TOAN.
     * maThamChieu: mã của lần trả thành công (có thể là một link cũ khách mở lại).
     */
    public void xacNhanOnline(String maThamChieu, String maGiaoDich, LocalDateTime luc) {
        if (!phuongThuc.online()) {
            throw NghiepVuException.xungDot("Đơn không thanh toán bằng VNPay / MoMo");
        }
        doiTrangThai(TrangThaiTT.DA_THANH_TOAN);
        this.maThamChieu = maThamChieu;
        this.maGiaoDich = maGiaoDich;
        this.thoiGianTT = luc == null ? LocalDateTime.now() : luc;
        this.ketQuaCong = null;
    }

    /** Lát 12: lần trả gần nhất không thành công; khách xem lý do rồi thanh toán lại. */
    public void ghiKetQuaCong(String ketQua) {
        this.ketQuaCong = ketQua == null ? null : ketQua.length() > 255 ? ketQua.substring(0, 255) : ketQua;
    }

    /** COD: shipper (hoặc nhân viên tại quầy) đã thu tiền của khách, chờ đối soát: CHUA_THANH_TOAN → CHO_THU_HO. */
    public void ghiDaThuHo() {
        if (phuongThuc != PhuongThuc.COD) {
            throw NghiepVuException.xungDot("Đơn không thanh toán khi nhận hàng");
        }
        doiTrangThai(TrangThaiTT.CHO_THU_HO);
        this.thoiGianTT = LocalDateTime.now();
        // Lát 9: đơn 0 ₫ (đơn đổi hàng được trừ hết bằng giá trị hàng trả) không có tiền để đối soát
        if (soTien == 0) {
            doiTrangThai(TrangThaiTT.DA_DOI_SOAT);
        }
    }

    /**
     * Lát 7 – đối soát COD (S17): tiền thu hộ đã về tới cửa hàng (shipper / đơn vị vận chuyển trả, hoặc tiền két tại quầy).
     * Khớp đúng số tiền thì CHO_THU_HO → DA_DOI_SOAT và trả true; lệch thì giữ nguyên, trả false.
     * maChungTu (tùy chọn): mã bảng kê COD / số phiếu thu, lưu vào maGiaoDich nếu chưa có.
     */
    public boolean doiSoatCOD(long soTienNhan, String maChungTu) {
        if (phuongThuc != PhuongThuc.COD) {
            throw NghiepVuException.xungDot("Đơn không thanh toán khi nhận hàng");
        }
        if (soTienNhan != soTien) {
            return false;
        }
        doiTrangThai(TrangThaiTT.DA_DOI_SOAT);
        if (maGiaoDich == null && maChungTu != null && !maChungTu.isBlank()) {
            this.maGiaoDich = maChungTu.trim();
        }
        return true;
    }

    /** Lát 9: số tiền còn hoàn được = đã nhận − đã hoàn; tiền chưa về cửa hàng (chưa trả, COD chưa đối soát) = 0. */
    public long conHoanDuoc() {
        return trangThai.daNhanTien() || trangThai == TrangThaiTT.HOAN_TIEN ? soTien - soTienHoan : 0;
    }

    /**
     * Lát 9 – cửa hàng đã trả lại tiền cho khách (S18): DA_THANH_TOAN / DA_DOI_SOAT → HOAN_TIEN.
     * Hoàn nhiều lần (nhiều yêu cầu đổi trả của cùng đơn) thì vẫn HOAN_TIEN, cộng dồn soTienHoan, không vượt soTien.
     * COD / chuyển khoản: nhân viên tự chuyển khoản lại rồi ghi nhận ở đây; VNPay / MoMo: gọi API hoàn của cổng trước
     * (ThanhToanOnlineService.hoanQuaCong), thành công mới ghi ở đây.
     */
    public void hoanTien(long soTienHoanLanNay, String ghiChu) {
        if (soTienHoanLanNay <= 0 || soTienHoanLanNay > conHoanDuoc()) {
            throw NghiepVuException.khongHopLe("soTienHoan", "Số tiền hoàn phải từ 1 ₫ tới " + conHoanDuoc() + " ₫");
        }
        if (trangThai != TrangThaiTT.HOAN_TIEN) {
            doiTrangThai(TrangThaiTT.HOAN_TIEN);
        }
        this.soTienHoan += soTienHoanLanNay;
        this.thoiGianHoan = LocalDateTime.now();
        if (ghiChu != null && !ghiChu.isBlank()) {
            String moi = ghiChuHoan == null ? ghiChu.trim() : ghiChuHoan + " · " + ghiChu.trim();
            this.ghiChuHoan = moi.length() > 500 ? moi.substring(moi.length() - 500) : moi;
        }
    }

    /** Chuyển trạng thái theo đúng sơ đồ; sai thì báo lỗi 409. */
    public void doiTrangThai(TrangThaiTT moi) {
        if (!trangThai.chuyenDuocSang().contains(moi)) {
            throw NghiepVuException.xungDot("Không thể chuyển thanh toán từ " + trangThai + " sang " + moi);
        }
        this.trangThai = moi;
    }
}
