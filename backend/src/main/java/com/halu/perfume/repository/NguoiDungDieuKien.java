package com.halu.perfume.repository;

import com.halu.perfume.model.entity.NguoiDung;
import com.halu.perfume.model.enums.VaiTro;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

/**
 * Lát 11 – lọc danh sách người dùng ở trang quản trị (UC14, S13): nhóm (khách / nhân viên / bị khóa), vai trò,
 * từ khóa (họ tên, email, số điện thoại).
 */
public final class NguoiDungDieuKien {

    /** Các thẻ trên trang Người dùng. */
    public enum Nhom {
        KHACH_HANG,
        NHAN_VIEN,
        BI_KHOA
    }

    private NguoiDungDieuKien() {
    }

    public static Specification<NguoiDung> theo(Nhom nhom, VaiTro vaiTro, String tuKhoa) {
        return (root, query, cb) -> {
            List<Predicate> dieuKien = new ArrayList<>();
            if (nhom == Nhom.KHACH_HANG) {
                dieuKien.add(cb.equal(root.get("vaiTro"), VaiTro.KHACH_HANG));
            } else if (nhom == Nhom.NHAN_VIEN) {
                dieuKien.add(cb.notEqual(root.get("vaiTro"), VaiTro.KHACH_HANG));
            } else if (nhom == Nhom.BI_KHOA) {
                dieuKien.add(cb.isFalse(root.get("dangHoatDong")));
            }
            if (vaiTro != null) {
                dieuKien.add(cb.equal(root.get("vaiTro"), vaiTro));
            }
            if (tuKhoa != null && !tuKhoa.isBlank()) {
                // Mỗi từ phải có trong họ tên, email hoặc số điện thoại (không phân biệt hoa thường, dấu – collation MySQL)
                for (String tu : tuKhoa.trim().split("\s+")) {
                    String mau = "%" + tu.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
                    dieuKien.add(cb.or(
                            cb.like(root.get("hoTen"), mau, '!'),
                            cb.like(root.get("email"), mau, '!'),
                            cb.like(root.get("soDienThoai"), mau, '!')));
                }
            }
            return cb.and(dieuKien.toArray(Predicate[]::new));
        };
    }
}
