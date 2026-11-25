package com.halu.perfume.model.entity;

import com.halu.perfume.exception.NghiepVuException;
import com.halu.perfume.model.enums.TrangThaiVD;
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
 * Vận đơn của đơn giao tận nơi (R15: mỗi đơn 0..1 vận đơn; đơn nhận tại quầy không có).
 * Lát 6: NV kho tự nhập đơn vị vận chuyển, mã vận đơn, phí ship thật; tự chọn kết quả giao.
 * phiShip = tiền cửa hàng trả cho đơn vị vận chuyển (khác DonHang.phiShip là tiền khách trả).
 * tienThuHo = số shipper phải thu của khách: đơn COD chưa trả tiền = tổng tiền đơn, còn lại = 0.
 */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class VanDon {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(nullable = false, unique = true, updatable = false)
    private DonHang donHang;

    @Column(nullable = false, unique = true, length = 50)
    private String maVanDon;

    /** Ví dụ GHN, GHTK, Viettel Post, shipper riêng. */
    @Column(nullable = false, length = 50)
    private String donVi;

    @Column(nullable = false)
    private long phiShip;

    @Column(nullable = false)
    private long tienThuHo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TrangThaiVD trangThai;

    @Column(nullable = false, updatable = false)
    private LocalDateTime ngayTao;

    /** Lúc khách nhận hàng (DA_GIAO). */
    private LocalDateTime ngayGiao;

    /** Lý do giao thất bại / hoàn về. */
    @Column(length = 300)
    private String ghiChu;

    VanDon(DonHang donHang, String donVi, String maVanDon, long phiShip, long tienThuHo) {
        this.donHang = donHang;
        this.donVi = donVi;
        this.maVanDon = maVanDon;
        this.phiShip = phiShip;
        this.tienThuHo = tienThuHo;
        this.trangThai = TrangThaiVD.CHO_LAY;
        this.ngayTao = LocalDateTime.now();
    }

    /** Sửa thông tin khi nhập nhầm; chỉ được khi shipper chưa lấy hàng. */
    public void capNhatThongTin(String donVi, String maVanDon, long phiShip) {
        if (trangThai != TrangThaiVD.CHO_LAY) {
            throw NghiepVuException.xungDot("Vận đơn đã bàn giao cho shipper, không sửa được");
        }
        this.donVi = donVi;
        this.maVanDon = maVanDon;
        this.phiShip = phiShip;
    }

    /** Chuyển trạng thái theo đúng sơ đồ; sai thì báo lỗi 409. */
    public void capNhatTrangThai(TrangThaiVD moi, String ghiChu) {
        if (!trangThai.chuyenDuocSang().contains(moi)) {
            throw NghiepVuException.xungDot("Vận đơn " + maVanDon + " đang " + trangThai + ", không chuyển sang "
                    + moi + " được");
        }
        this.trangThai = moi;
        if (moi == TrangThaiVD.DA_GIAO) {
            this.ngayGiao = LocalDateTime.now();
        }
        if (ghiChu != null) {
            this.ghiChu = ghiChu;
        }
    }
}
