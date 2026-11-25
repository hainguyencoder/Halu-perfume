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
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.util.ArrayList;
import java.util.List;

/**
 * Một địa chỉ giao hàng trong sổ địa chỉ của khách (R1: thành phần của NguoiDung, xóa tài khoản thì xóa theo).
 * Mỗi khách có đúng một địa chỉ mặc định (khi có ít nhất 1 địa chỉ); DiaChiService giữ quy tắc này.
 * Đơn hàng chép sẵn người nhận / số điện thoại / địa chỉ lúc đặt, nên sửa hay xóa địa chỉ không làm đổi đơn cũ.
 */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class DiaChi {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(nullable = false, updatable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private NguoiDung nguoiDung;

    @Column(nullable = false, length = 100)
    private String nguoiNhan;

    @Column(nullable = false, length = 15)
    private String soDienThoai;

    /** Tỉnh / thành phố. */
    @Column(nullable = false, length = 100)
    private String tinhThanh;

    /** Phường / xã. */
    @Column(nullable = false, length = 100)
    private String phuongXa;

    /** Số nhà, tên đường, tòa nhà… */
    @Column(nullable = false, length = 255)
    private String diaChiChiTiet;

    @Column(nullable = false)
    private boolean macDinh;

    public DiaChi(NguoiDung nguoiDung, String nguoiNhan, String soDienThoai, String tinhThanh, String phuongXa,
                  String diaChiChiTiet) {
        this.nguoiDung = nguoiDung;
        capNhat(nguoiNhan, soDienThoai, tinhThanh, phuongXa, diaChiChiTiet);
    }

    public void capNhat(String nguoiNhan, String soDienThoai, String tinhThanh, String phuongXa, String diaChiChiTiet) {
        this.nguoiNhan = nguoiNhan;
        this.soDienThoai = soDienThoai;
        this.tinhThanh = tinhThanh;
        this.phuongXa = phuongXa;
        this.diaChiChiTiet = diaChiChiTiet;
    }

    public void datMacDinh() {
        this.macDinh = true;
    }

    public void boMacDinh() {
        this.macDinh = false;
    }

    /** "12 Lê Lợi, Phường Bến Thành, TP. Hồ Chí Minh" – chép vào DonHang.diaChiGiao. */
    public String chuoiDayDu() {
        List<String> phan = new ArrayList<>();
        for (String p : new String[]{diaChiChiTiet, phuongXa, tinhThanh}) {
            if (p != null && !p.isBlank()) {
                phan.add(p.trim());
            }
        }
        return String.join(", ", phan);
    }
}
