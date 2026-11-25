package com.halu.perfume.repository;

import com.halu.perfume.dto.request.BoLocSanPham;
import com.halu.perfume.model.entity.BienThe;
import com.halu.perfume.model.entity.MucDonHang;
import com.halu.perfume.model.entity.SanPham;
import com.halu.perfume.model.enums.TrangThaiDon;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

/**
 * Đổi bộ lọc thành câu truy vấn sản phẩm.
 * Giá, còn hàng nằm ở biến thể nên lọc bằng "có ít nhất 1 biến thể đang bán thỏa điều kiện";
 * sắp xếp theo giá dùng giá thấp nhất của các biến thể đang bán; sắp bán chạy dùng tổng số chai đã giao tới khách.
 * MySQL dùng collation utf8mb4_0900_ai_ci: tìm từ khóa không phân biệt hoa thường và dấu ("chanel" = "Chanel", "go" = "gỗ").
 */
public final class SanPhamDieuKien {

    private SanPhamDieuKien() {
    }

    /**
     * @param congKhai true = trang khách: chỉ sản phẩm đang bán và có ít nhất 1 biến thể đang bán.
     */
    public static Specification<SanPham> theo(BoLocSanPham boLoc, boolean congKhai) {
        return (root, query, cb) -> {
            List<Predicate> dieuKien = new ArrayList<>();

            if (congKhai) {
                dieuKien.add(cb.isTrue(root.get("dangBan")));
            } else if (boLoc.dangBan() != null) {
                dieuKien.add(cb.equal(root.get("dangBan"), boLoc.dangBan()));
            }

            // Mỗi từ khóa phải có trong tên sản phẩm, tên thương hiệu hoặc nhóm hương ("dior hoa" = Dior + nhóm Hoa cỏ)
            String tuKhoa = boLoc.tuKhoa() == null ? "" : boLoc.tuKhoa().trim();
            if (!tuKhoa.isEmpty()) {
                for (String tu : tuKhoa.split("\\s+", 6)) {
                    String mau = "%" + tu.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
                    dieuKien.add(cb.or(
                            cb.like(root.get("ten"), mau, '\\'),
                            cb.like(root.get("thuongHieu").get("ten"), mau, '\\'),
                            cb.like(root.get("nhomHuong"), mau, '\\')));
                }
            }
            if (boLoc.danhMucId() != null) {
                dieuKien.add(cb.equal(root.get("danhMuc").get("id"), boLoc.danhMucId()));
            }
            if (boLoc.thuongHieuId() != null) {
                dieuKien.add(cb.equal(root.get("thuongHieu").get("id"), boLoc.thuongHieuId()));
            }
            if (boLoc.gioiTinh() != null) {
                dieuKien.add(cb.equal(root.get("gioiTinh"), boLoc.gioiTinh()));
            }
            if (boLoc.nongDo() != null) {
                dieuKien.add(cb.equal(root.get("nongDo"), boLoc.nongDo()));
            }
            if (boLoc.nhomHuong() != null && !boLoc.nhomHuong().isBlank()) {
                dieuKien.add(cb.equal(root.get("nhomHuong"), boLoc.nhomHuong().trim()));
            }

            // Điều kiện trên biến thể: giá trong khoảng, còn hàng (cùng một biến thể phải thỏa hết)
            boolean locBienThe = congKhai || boLoc.giaTu() != null || boLoc.giaDen() != null
                    || Boolean.TRUE.equals(boLoc.conHang());
            if (locBienThe) {
                Subquery<Long> sq = query.subquery(Long.class);
                Root<BienThe> bt = sq.from(BienThe.class);
                List<Predicate> dkBt = new ArrayList<>();
                dkBt.add(cb.equal(bt.get("sanPham"), root));
                dkBt.add(cb.isTrue(bt.get("dangBan")));
                if (boLoc.giaTu() != null) {
                    dkBt.add(cb.ge(giaHienTai(bt, cb), boLoc.giaTu()));
                }
                if (boLoc.giaDen() != null) {
                    dkBt.add(cb.le(giaHienTai(bt, cb), boLoc.giaDen()));
                }
                if (Boolean.TRUE.equals(boLoc.conHang())) {
                    dkBt.add(cb.gt(cb.diff(bt.<Integer>get("tonThuc"), bt.<Integer>get("dangGiu")), 0));
                }
                sq.select(bt.get("id")).where(dkBt.toArray(Predicate[]::new));
                dieuKien.add(cb.exists(sq));
            }

            sapXepTheoGia(boLoc.sapXep(), root, query, cb);
            sapXepTheoBanChay(boLoc.sapXep(), root, query, cb);
            return cb.and(dieuKien.toArray(Predicate[]::new));
        };
    }

    /** Sắp theo giá thấp nhất của sản phẩm. Câu đếm tổng số (phân trang) thì không cần sắp xếp. */
    private static void sapXepTheoGia(BoLocSanPham.SapXep sapXep, Root<SanPham> root,
                                      CriteriaQuery<?> query, CriteriaBuilder cb) {
        boolean theoGia = sapXep == BoLocSanPham.SapXep.GIA_TANG || sapXep == BoLocSanPham.SapXep.GIA_GIAM;
        if (!theoGia || query == null || Long.class.equals(query.getResultType())) {
            return;
        }
        Subquery<Long> giaMin = query.subquery(Long.class);
        Root<BienThe> bt = giaMin.from(BienThe.class);
        giaMin.select(cb.min(giaHienTai(bt, cb)))
                .where(cb.equal(bt.get("sanPham"), root), cb.isTrue(bt.get("dangBan")));
        query.orderBy(
                sapXep == BoLocSanPham.SapXep.GIA_TANG ? cb.asc(giaMin) : cb.desc(giaMin),
                cb.desc(root.get("id")));
    }

    /**
     * (UI-1) Bán chạy: tổng số chai của sản phẩm (mọi dung tích) trong các đơn đã tới tay khách (DA_GIAO / HOAN_TAT),
     * như báo cáo bán chạy lát 11 nhưng tính mọi thời gian và không trừ hàng trả lại. Chưa bán chai nào thì xếp sau, mới trước.
     */
    private static void sapXepTheoBanChay(BoLocSanPham.SapXep sapXep, Root<SanPham> root,
                                          CriteriaQuery<?> query, CriteriaBuilder cb) {
        if (sapXep != BoLocSanPham.SapXep.BAN_CHAY || query == null || Long.class.equals(query.getResultType())) {
            return;
        }
        Subquery<Long> daBan = query.subquery(Long.class);
        Root<MucDonHang> m = daBan.from(MucDonHang.class);
        daBan.select(cb.coalesce(cb.sumAsLong(m.<Integer>get("soLuong")), 0L))
                .where(cb.equal(m.get("bienThe").get("sanPham"), root),
                        m.get("donHang").get("trangThai").in(TrangThaiDon.DA_GIAO, TrangThaiDon.HOAN_TAT));
        query.orderBy(cb.desc(daBan), cb.desc(root.get("ngayTao")), cb.desc(root.get("id")));
    }

    /** Giống BienThe.giaHienTai(): giá khuyến mãi nếu hợp lệ, không thì giá gốc. */
    private static Expression<Long> giaHienTai(Root<BienThe> bt, CriteriaBuilder cb) {
        Expression<Long> gia = bt.get("gia");
        Expression<Long> giaKm = bt.get("giaKhuyenMai");
        return cb.<Long>selectCase()
                .when(cb.and(cb.isNotNull(giaKm), cb.gt(giaKm, 0L), cb.lt(giaKm, gia)), giaKm)
                .otherwise(gia);
    }
}
