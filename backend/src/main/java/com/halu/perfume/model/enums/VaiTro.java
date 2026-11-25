package com.halu.perfume.model.enums;

/**
 * Vai trò người dùng. Chủ cửa hàng làm được mọi việc của nhân viên (xem RoleHierarchy trong SecurityConfig).
 */
public enum VaiTro {
    KHACH_HANG("Khách hàng"),
    CHU_CUA_HANG("Chủ cửa hàng"),
    NV_BAN_HANG("Nhân viên bán hàng"),
    NV_KHO("Nhân viên kho");

    private final String ten;

    VaiTro(String ten) {
        this.ten = ten;
    }

    /** Tên hiện cho người đọc (email, thông báo). */
    public String ten() {
        return ten;
    }

    /** Nhân viên hoặc chủ cửa hàng: được vào trang quản trị. */
    public boolean laNhanVien() {
        return this != KHACH_HANG;
    }
}
