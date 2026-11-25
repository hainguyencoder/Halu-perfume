package com.halu.perfume.repository;

import com.halu.perfume.model.entity.DonHang;
import com.halu.perfume.model.enums.KenhBan;
import com.halu.perfume.model.enums.PhuongThuc;
import com.halu.perfume.model.enums.TrangThaiDon;
import com.halu.perfume.model.enums.TrangThaiTT;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Lọc đơn ở trang quản trị (UC17, UC22): trạng thái, kênh, cách thanh toán, khoảng ngày đặt (tính cả ngày cuối),
 * từ khóa (mã đơn, tên người nhận, số điện thoại, mã vận đơn).
 */
public final class DonHangDieuKien {

    private DonHangDieuKien() {
    }

    public static Specification<DonHang> theo(TrangThaiDon trangThai, KenhBan kenh, PhuongThuc phuongThuc,
                                              String tuKhoa, LocalDate tuNgay, LocalDate denNgay) {
        return (root, query, cb) -> {
            // Danh sách (không phải câu đếm): nạp luôn thanh toán, vận đơn trong cùng câu truy vấn
            boolean laCauDem = Long.class.equals(query.getResultType()) || long.class.equals(query.getResultType());
            // (Hibernate: Fetch cũng là Join nên ép kiểu được để lọc theo cột của bảng nạp kèm)
            Join<?, ?> tt = laCauDem ? root.join("thanhToan") : (Join<?, ?>) root.fetch("thanhToan");
            Join<?, ?> vd = laCauDem ? root.join("vanDon", JoinType.LEFT)
                    : (Join<?, ?>) root.fetch("vanDon", JoinType.LEFT);

            List<Predicate> dieuKien = new ArrayList<>();
            if (trangThai != null) {
                dieuKien.add(cb.equal(root.get("trangThai"), trangThai));
            }
            if (kenh != null) {
                dieuKien.add(cb.equal(root.get("kenh"), kenh));
            }
            if (phuongThuc != null) {
                dieuKien.add(cb.equal(tt.get("phuongThuc"), phuongThuc));
            }
            String tk = tuKhoa == null ? "" : tuKhoa.trim();
            if (!tk.isEmpty()) {
                String mau = "%" + tk.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
                dieuKien.add(cb.or(
                        cb.like(root.get("maDon"), mau, '!'),
                        cb.like(root.get("nguoiNhan"), mau, '!'),
                        cb.like(root.get("sdtNhan"), mau, '!'),
                        cb.like(vd.get("maVanDon"), mau, '!')));
            }
            if (tuNgay != null) {
                dieuKien.add(cb.greaterThanOrEqualTo(root.get("ngayDat"), tuNgay.atStartOfDay()));
            }
            if (denNgay != null) {
                dieuKien.add(cb.lessThan(root.get("ngayDat"), denNgay.plusDays(1).atStartOfDay()));
            }
            return cb.and(dieuKien.toArray(Predicate[]::new));
        };
    }

    /** Lát 7 – "Đơn hàng của tôi": đơn của một khách, lọc theo nhóm trạng thái (rỗng = tất cả). */
    public static Specification<DonHang> cuaKhach(Long nguoiDungId, Collection<TrangThaiDon> trangThai) {
        return (root, query, cb) -> {
            if (!laCauDem(query)) {
                root.fetch("thanhToan");
                root.fetch("vanDon", JoinType.LEFT);
            }
            Predicate p = cb.equal(root.get("nguoiDung").get("id"), nguoiDungId);
            return trangThai == null || trangThai.isEmpty() ? p : cb.and(p, root.get("trangThai").in(trangThai));
        };
    }

    /**
     * Lát 7 – đơn chờ đối soát (S17).
     * chuyenKhoan = true: chuyển khoản chưa nhận tiền, đơn còn chờ xác nhận.
     * chuyenKhoan = false: COD đã thu (CHO_THU_HO); donVi lọc theo đơn vị vận chuyển, donViTaiQuay = tiền mặt tại quầy.
     */
    public static Specification<DonHang> choDoiSoat(boolean chuyenKhoan, String donVi, String donViTaiQuay,
                                                    String tuKhoa) {
        return (root, query, cb) -> {
            boolean dem = laCauDem(query);
            Join<?, ?> tt = dem ? root.join("thanhToan") : (Join<?, ?>) root.fetch("thanhToan");
            Join<?, ?> vd = dem ? root.join("vanDon", JoinType.LEFT)
                    : (Join<?, ?>) root.fetch("vanDon", JoinType.LEFT);
            List<Predicate> dieuKien = new ArrayList<>();
            if (chuyenKhoan) {
                dieuKien.add(cb.equal(tt.get("phuongThuc"), PhuongThuc.CHUYEN_KHOAN));
                dieuKien.add(cb.equal(tt.get("trangThai"), TrangThaiTT.CHUA_THANH_TOAN));
                dieuKien.add(cb.equal(root.get("trangThai"), TrangThaiDon.CHO_XAC_NHAN));
            } else {
                dieuKien.add(cb.equal(tt.get("phuongThuc"), PhuongThuc.COD));
                // Đã thu chờ đối soát, hoặc (2026-11-20) còn đang giao – tiền thu hộ về thì đối soát luôn
                dieuKien.add(cb.or(
                        cb.equal(tt.get("trangThai"), TrangThaiTT.CHO_THU_HO),
                        cb.and(cb.equal(tt.get("trangThai"), TrangThaiTT.CHUA_THANH_TOAN),
                                cb.equal(root.get("trangThai"), TrangThaiDon.DANG_GIAO),
                                cb.equal(vd.get("trangThai"), com.halu.perfume.model.enums.TrangThaiVD.DANG_GIAO))));
                if (donVi != null && !donVi.isBlank()) {
                    dieuKien.add(donVi.equals(donViTaiQuay) ? cb.isNull(vd.get("id"))
                            : cb.equal(vd.get("donVi"), donVi.trim()));
                }
            }
            String tk = tuKhoa == null ? "" : tuKhoa.trim();
            if (!tk.isEmpty()) {
                String mau = "%" + tk.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
                dieuKien.add(cb.or(
                        cb.like(root.get("maDon"), mau, '!'),
                        cb.like(root.get("nguoiNhan"), mau, '!'),
                        cb.like(root.get("sdtNhan"), mau, '!'),
                        cb.like(vd.get("maVanDon"), mau, '!')));
            }
            return cb.and(dieuKien.toArray(Predicate[]::new));
        };
    }

    private static boolean laCauDem(jakarta.persistence.criteria.CriteriaQuery<?> query) {
        return Long.class.equals(query.getResultType()) || long.class.equals(query.getResultType());
    }
}
