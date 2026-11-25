package com.halu.perfume.repository;

import com.halu.perfume.model.entity.PhieuNhap;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Lọc phiếu nhập: từ khóa (mã phiếu, nhà cung cấp, số chứng từ), khoảng ngày lập (tính cả ngày cuối). */
public final class PhieuNhapDieuKien {

    private PhieuNhapDieuKien() {
    }

    public static Specification<PhieuNhap> theo(String tuKhoa, LocalDate tuNgay, LocalDate denNgay) {
        return (root, query, cb) -> {
            List<Predicate> dieuKien = new ArrayList<>();
            if (tuKhoa != null && !tuKhoa.isBlank()) {
                String mau = "%" + tuKhoa.trim().toLowerCase().replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
                dieuKien.add(cb.or(
                        cb.like(cb.lower(root.get("maPhieu")), mau, '\\'),
                        cb.like(cb.lower(root.get("nhaCungCap")), mau, '\\'),
                        cb.like(cb.lower(root.get("soChungTu")), mau, '\\')));
            }
            if (tuNgay != null) {
                dieuKien.add(cb.greaterThanOrEqualTo(root.get("thoiGian"), tuNgay.atStartOfDay()));
            }
            if (denNgay != null) {
                dieuKien.add(cb.lessThan(root.get("thoiGian"), denNgay.plusDays(1).atStartOfDay()));
            }
            return cb.and(dieuKien.toArray(Predicate[]::new));
        };
    }
}
