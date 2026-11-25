package com.halu.perfume.repository;

import com.halu.perfume.model.entity.DanhGia;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

/**
 * Lọc đánh giá ở trang quản trị (S14): theo tình trạng, "cần trả lời" (đang hiện, ≤ 3 sao, chưa trả lời),
 * số sao, từ khóa (tên sản phẩm, tên / email khách, nội dung).
 */
public final class DanhGiaDieuKien {

    private DanhGiaDieuKien() {
    }

    public static Specification<DanhGia> quanTri(DanhGia.TinhTrang tinhTrang, boolean canTraLoi, Integer soSao, String tuKhoa) {
        return (root, query, cb) -> {
            List<Predicate> dk = new ArrayList<>();
            if (tinhTrang != null) {
                dk.add(cb.equal(root.get("dangHien"), tinhTrang == DanhGia.TinhTrang.DANG_HIEN));
            }
            if (canTraLoi) {
                dk.add(cb.isTrue(root.get("dangHien")));
                dk.add(cb.isNull(root.get("traLoi")));
                dk.add(cb.le(root.get("soSao"), DanhGiaRepository.SAO_CAN_TRA_LOI));
            }
            if (soSao != null) {
                dk.add(cb.equal(root.get("soSao"), soSao));
            }
            String tk = tuKhoa == null ? "" : tuKhoa.trim();
            if (!tk.isEmpty()) {
                String mau = "%" + tk.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
                dk.add(cb.or(
                        cb.like(root.get("sanPham").get("ten"), mau, '\\'),
                        cb.like(root.get("nguoiDung").get("hoTen"), mau, '\\'),
                        cb.like(root.get("nguoiDung").get("email"), mau, '\\'),
                        cb.like(root.get("noiDung"), mau, '\\')));
            }
            return cb.and(dk.toArray(Predicate[]::new));
        };
    }
}
