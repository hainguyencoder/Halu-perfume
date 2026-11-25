package com.halu.perfume.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * (UI-3 nâng cấp 2026-11-24) Một "mùi hương chính" (accord trên Fragrantica) của sản phẩm, ví dụ "cam chanh" độ mạnh 80.
 * Lưu theo thứ tự quản trị nhập (bảng san_pham_mui_huong_chinh, cột thu_tu).
 */
@Embeddable
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
public class MuiHuongChinh {

    @Column(nullable = false, length = 40)
    private String ten;

    /** 1–100: độ dài thanh (thanh dài nhất trên Fragrantica = 100). */
    @Column(nullable = false)
    private int doManh;
}
