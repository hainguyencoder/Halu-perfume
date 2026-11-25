package com.halu.perfume.model.entity;

import com.halu.perfume.exception.NghiepVuException;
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

/**
 * Một dòng của yêu cầu đổi trả (R23 thành phần của YeuCauDoiTra): khách trả bao nhiêu chai của dòng đơn nào
 * (R25 tham chiếu MucDonHang – lấy biến thể, giá đã mua). soHong do kho ghi khi kiểm tra (null = chưa kiểm tra):
 * chai nguyên vẹn được nhập lại kho, chai hỏng ghi HONG.
 */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MucDoiTra {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(nullable = false, updatable = false)
    private YeuCauDoiTra yeuCau;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(nullable = false, updatable = false)
    private MucDonHang mucDonHang;

    @Column(nullable = false, updatable = false)
    private int soLuong;

    /** Số chai kho thấy bị hỏng (0..soLuong). */
    private Integer soHong;

    MucDoiTra(YeuCauDoiTra yeuCau, MucDonHang mucDonHang, int soLuong) {
        this.yeuCau = yeuCau;
        this.mucDonHang = mucDonHang;
        this.soLuong = soLuong;
    }

    public void ghiSoHong(int soHong) {
        if (soHong < 0 || soHong > soLuong) {
            throw NghiepVuException.khongHopLe("soHong", "Số chai hỏng phải từ 0 tới " + soLuong);
        }
        this.soHong = soHong;
    }

    public int soNguyenVen() {
        return soHong == null ? soLuong : soLuong - soHong;
    }
}
