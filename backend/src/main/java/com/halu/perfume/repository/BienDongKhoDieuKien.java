package com.halu.perfume.repository;

import com.halu.perfume.model.entity.BienDongKho;
import com.halu.perfume.model.enums.LoaiBienDong;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Lọc lịch sử kho theo biến thể, loại, mã phiếu chiết (lát 13), khoảng ngày (tính cả ngày cuối). */
public final class BienDongKhoDieuKien {

    private BienDongKhoDieuKien() {
    }

    public static Specification<BienDongKho> theo(Long bienTheId, LoaiBienDong loai, String maPhieu, LocalDate tuNgay,
                                                  LocalDate denNgay) {
        return (root, query, cb) -> {
            List<Predicate> dieuKien = new ArrayList<>();
            if (bienTheId != null) {
                dieuKien.add(cb.equal(root.get("bienThe").get("id"), bienTheId));
            }
            if (loai != null) {
                dieuKien.add(cb.equal(root.get("loai"), loai));
            }
            if (maPhieu != null && !maPhieu.isBlank()) {
                dieuKien.add(cb.equal(root.get("maPhieu"), maPhieu.trim().toUpperCase(java.util.Locale.ROOT)));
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
