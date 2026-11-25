package com.halu.perfume.model.entity;

import com.halu.perfume.model.enums.LoaiGiam;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * Mã giảm giá (UC13). Một đơn dùng tối đa 1 mã; một mã dùng cho nhiều đơn tới khi hết lượt hoặc hết hạn (R13).
 * Tiền giảm chỉ tính trên tạm tính (tiền hàng), không trừ vào phí giao hàng, và không bao giờ vượt tạm tính.
 * ngayBatDau, ngayHetHan tính cả ngày (mã dùng được suốt ngày hết hạn).
 * Đơn bị hủy thì trả lại lượt dùng (giamLuotDung).
 */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MaGiamGia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Chữ in hoa, duy nhất, ví dụ HALU10. */
    @Column(nullable = false, unique = true, length = 30)
    private String ma;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private LoaiGiam loai;

    /** PHAN_TRAM: số % (1–100); SO_TIEN: số VNĐ. */
    @Column(nullable = false)
    private long giaTri;

    /** Chỉ dùng với PHAN_TRAM: giảm tối đa bao nhiêu VNĐ; 0 = không giới hạn. */
    @Column(nullable = false)
    private long giamToiDa;

    /** Tạm tính tối thiểu để dùng mã; 0 = đơn nào cũng dùng được. */
    @Column(nullable = false)
    private long donToiThieu;

    @Column(nullable = false)
    private LocalDate ngayBatDau;

    @Column(nullable = false)
    private LocalDate ngayHetHan;

    /** Tổng số lượt được dùng (cho mọi khách). */
    @Column(nullable = false)
    private int soLuot;

    /** Số đơn (chưa hủy) đang dùng mã. */
    @Column(nullable = false)
    private int daDung;

    /**
     * (Lát 5 nâng cấp 2026-11-20) Mã công khai: được gắn lên banner và gợi ý cho khách / nhân viên lúc mua.
     * false = mã riêng, chỉ người được báo mã mới gõ được. Mã cũ mặc định là mã riêng.
     */
    @Column(nullable = false)
    private boolean congKhai;

    public MaGiamGia(String ma, LoaiGiam loai, long giaTri, long giamToiDa, long donToiThieu,
                     LocalDate ngayBatDau, LocalDate ngayHetHan, int soLuot) {
        capNhat(ma, loai, giaTri, giamToiDa, donToiThieu, ngayBatDau, ngayHetHan, soLuot);
    }

    public void capNhat(String ma, LoaiGiam loai, long giaTri, long giamToiDa, long donToiThieu,
                        LocalDate ngayBatDau, LocalDate ngayHetHan, int soLuot) {
        this.ma = ma;
        this.loai = loai;
        this.giaTri = giaTri;
        this.giamToiDa = loai == LoaiGiam.PHAN_TRAM ? giamToiDa : 0;
        this.donToiThieu = donToiThieu;
        this.ngayBatDau = ngayBatDau;
        this.ngayHetHan = ngayHetHan;
        this.soLuot = soLuot;
    }

    public void datCongKhai(boolean congKhai) {
        this.congKhai = congKhai;
    }

    /** Lý do mã đang không dùng được theo ngày / lượt (chưa xét đơn tối thiểu); null = đang áp dụng. */
    public String lyDoHetHieuLuc(LocalDate homNay) {
        if (daHetHan(homNay)) {
            return "đã hết hạn";
        }
        if (hetLuot()) {
            return "đã hết lượt";
        }
        if (chuaBatDau(homNay)) {
            return "chưa tới ngày áp dụng";
        }
        return null;
    }

    public boolean chuaBatDau(LocalDate homNay) {
        return homNay.isBefore(ngayBatDau);
    }

    public boolean daHetHan(LocalDate homNay) {
        return homNay.isAfter(ngayHetHan);
    }

    public boolean hetLuot() {
        return daDung >= soLuot;
    }

    /** Đang trong thời gian áp dụng và còn lượt (chưa xét đơn tối thiểu). */
    public boolean conHieuLuc(LocalDate homNay) {
        return !chuaBatDau(homNay) && !daHetHan(homNay) && !hetLuot();
    }

    /** Số tiền giảm cho một tạm tính; 0 nếu chưa đạt đơn tối thiểu. */
    public long tinhGiam(long tamTinh) {
        if (tamTinh <= 0 || tamTinh < donToiThieu) {
            return 0;
        }
        long giam = loai == LoaiGiam.PHAN_TRAM ? tamTinh * giaTri / 100 : giaTri;
        if (loai == LoaiGiam.PHAN_TRAM && giamToiDa > 0) {
            giam = Math.min(giam, giamToiDa);
        }
        return Math.min(giam, tamTinh);
    }

    public void tangLuotDung() {
        if (hetLuot()) {
            throw new IllegalStateException("Mã giảm giá đã hết lượt");
        }
        daDung++;
    }

    /** Trả lại một lượt khi đơn dùng mã bị hủy. */
    public void giamLuotDung() {
        if (daDung > 0) {
            daDung--;
        }
    }
}
