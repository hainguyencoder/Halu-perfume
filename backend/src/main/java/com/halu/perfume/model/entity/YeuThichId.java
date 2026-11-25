package com.halu.perfume.model.entity;

import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/** Khóa chính ghép của YeuThich: (nguoi_dung_id, san_pham_id). */
@Embeddable
@Getter
@EqualsAndHashCode
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
public class YeuThichId implements Serializable {

    private Long nguoiDungId;
    private Long sanPhamId;
}
