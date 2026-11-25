package com.halu.perfume.repository;

import com.halu.perfume.model.entity.BienThe;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

/**
 * Lọc danh sách tồn kho (UC21).
 * "Đang bán" = biến thể đang bán và sản phẩm đang bán; chỉ những biến thể này mới bị cảnh báo sắp hết / hết hàng
 * (biến thể đã ngừng bán thì hết hàng là bình thường).
 */
public final class BienTheDieuKien {

    /** Lọc theo tình trạng tồn. */
    public enum TinhTrang {
        /** Biến thể và sản phẩm đều đang bán. */
        DANG_BAN,
        /** Đang bán và số bán được ≤ ngưỡng cảnh báo (gồm cả hết hàng). */
        SAP_HET,
        /** Đang bán và số bán được = 0. */
        HET_HANG,
        /** Biến thể hoặc sản phẩm đã ngừng bán. */
        NGUNG_BAN
    }

    /** TEN: theo tên sản phẩm rồi dung tích. CON_LAI_TANG: ít hàng nhất lên đầu. */
    public enum SapXep { TEN, CON_LAI_TANG }

    private BienTheDieuKien() {
    }

    public static Specification<BienThe> theo(String tuKhoa, TinhTrang tinhTrang, int nguong, SapXep sapXep) {
        return (root, query, cb) -> {
            List<Predicate> dieuKien = new ArrayList<>();
            Path<Object> sp = root.get("sanPham");
            Expression<Integer> conLai = cb.diff(root.<Integer>get("tonThuc"), root.<Integer>get("dangGiu"));
            Predicate dangBan = cb.and(cb.isTrue(root.get("dangBan")), cb.isTrue(sp.get("dangBan")));

            // Mỗi từ phải có trong tên sản phẩm, tên thương hiệu hoặc SKU (không phân biệt hoa thường, dấu)
            String tk = tuKhoa == null ? "" : tuKhoa.trim();
            if (!tk.isEmpty()) {
                for (String tu : tk.split("\\s+", 6)) {
                    String mau = "%" + tu.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
                    dieuKien.add(cb.or(
                            cb.like(sp.get("ten"), mau, '\\'),
                            cb.like(sp.get("thuongHieu").get("ten"), mau, '\\'),
                            cb.like(root.get("sku"), mau, '\\')));
                }
            }
            if (tinhTrang != null) {
                switch (tinhTrang) {
                    case DANG_BAN -> dieuKien.add(dangBan);
                    case SAP_HET -> dieuKien.add(cb.and(dangBan, cb.le(conLai, nguong)));
                    case HET_HANG -> dieuKien.add(cb.and(dangBan, cb.le(conLai, 0)));
                    case NGUNG_BAN -> dieuKien.add(cb.not(dangBan));
                }
            }

            // Câu đếm tổng số (phân trang) không cần sắp xếp
            if (query != null && !Long.class.equals(query.getResultType())) {
                if (sapXep == SapXep.CON_LAI_TANG) {
                    query.orderBy(cb.asc(conLai), cb.asc(sp.get("ten")), cb.asc(root.get("dungTichMl")));
                } else {
                    query.orderBy(cb.asc(sp.get("ten")), cb.asc(root.get("dungTichMl")), cb.asc(root.get("id")));
                }
            }
            return cb.and(dieuKien.toArray(Predicate[]::new));
        };
    }
}
