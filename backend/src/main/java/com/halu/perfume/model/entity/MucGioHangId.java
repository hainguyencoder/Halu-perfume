package com.halu.perfume.model.entity;

import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/** Khóa chính ghép của MucGioHang: (gio_hang_id, bien_the_id) – mỗi biến thể chỉ có một dòng trong một giỏ. */
@Embeddable
@Getter
@EqualsAndHashCode
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
public class MucGioHangId implements Serializable {

    private Long gioHangId;
    private Long bienTheId;
}
