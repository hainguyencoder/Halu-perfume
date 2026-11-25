package com.halu.perfume.repository;

import com.halu.perfume.model.entity.YeuCauDoiTra;
import com.halu.perfume.model.enums.BuocDoiTra;
import com.halu.perfume.model.enums.HinhThucDT;
import com.halu.perfume.model.enums.TrangThaiDT;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

/** Lát 9 – lọc yêu cầu đổi trả ở trang quản trị: bước xử lý, hình thức, từ khóa (mã đơn, tên, SĐT người nhận). */
public final class YeuCauDoiTraDieuKien {

    private YeuCauDoiTraDieuKien() {
    }

    public static Specification<YeuCauDoiTra> theo(BuocDoiTra buoc, HinhThucDT hinhThuc, String tuKhoa) {
        return (root, query, cb) -> {
            boolean laCauDem = Long.class.equals(query.getResultType()) || long.class.equals(query.getResultType());
            Join<?, ?> don = laCauDem ? root.join("donHang") : (Join<?, ?>) root.fetch("donHang");
            List<Predicate> dk = new ArrayList<>();
            if (buoc != null) {
                switch (buoc) {
                    case CHO_DUYET -> dk.add(cb.equal(root.get("trangThai"), TrangThaiDT.CHO_DUYET));
                    case CHO_KIEM_TRA -> {
                        dk.add(cb.equal(root.get("trangThai"), TrangThaiDT.DA_DUYET));
                        dk.add(cb.isNull(root.get("ngayKiemTra")));
                    }
                    case CHO_HOAN_TAT -> {
                        dk.add(cb.equal(root.get("trangThai"), TrangThaiDT.DA_DUYET));
                        dk.add(cb.isNotNull(root.get("ngayKiemTra")));
                    }
                    case HOAN_TAT -> dk.add(cb.equal(root.get("trangThai"), TrangThaiDT.HOAN_TAT));
                    case TU_CHOI -> dk.add(cb.equal(root.get("trangThai"), TrangThaiDT.TU_CHOI));
                }
            }
            if (hinhThuc != null) {
                dk.add(cb.equal(root.get("hinhThuc"), hinhThuc));
            }
            String tk = tuKhoa == null ? "" : tuKhoa.trim();
            if (!tk.isEmpty()) {
                String mau = "%" + tk.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
                dk.add(cb.or(
                        cb.like(don.get("maDon"), mau, '!'),
                        cb.like(don.get("nguoiNhan"), mau, '!'),
                        cb.like(don.get("sdtNhan"), mau, '!')));
            }
            return cb.and(dk.toArray(Predicate[]::new));
        };
    }
}
