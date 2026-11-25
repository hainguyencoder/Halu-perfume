package com.halu.perfume.model.entity;

import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.Objects;
import java.util.stream.Stream;

/**
 * (UI-3 nâng cấp 2026-11-24) Hồ sơ mùi hương kiểu Fragrantica, quản trị nhập tay (thường chép từ trang Fragrantica của chai):
 * mức hợp từng mùa / ngày / đêm (0–100, giống độ dài thanh trên Fragrantica),
 * độ lưu hương (giờ) và độ toả hương (mét). Mọi ô có thể trống; trống hết thì SanPham.hoSoMuiHuong = null.
 */
@Embeddable
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
public class HoSoMuiHuong {

    private Integer muaDong;
    private Integer muaXuan;
    private Integer muaHe;
    private Integer muaThu;
    private Integer banNgay;
    private Integer banDem;

    /** Lưu hương khoảng bao nhiêu giờ trên da. */
    private Integer luuHuongGio;

    /** Toả hương khoảng bao nhiêu mét. */
    private Double toaHuongMet;

    /** Không có ô nào được nhập. */
    public boolean laTrong() {
        return Stream.of(muaDong, muaXuan, muaHe, muaThu, banNgay, banDem, luuHuongGio, toaHuongMet)
                .allMatch(Objects::isNull);
    }
}
