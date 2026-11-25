package com.halu.perfume.model.enums;

/**
 * Lý do tồn kho của một biến thể thay đổi (mỗi lần ghi 1 dòng BienDongKho).
 * NHAP, HONG, DIEU_CHINH do NV kho lập phiếu (sơ đồ hoạt động 2.5);
 * GIU_HANG, NHA_GIU, BAN do hệ thống tự ghi khi đặt / hủy / giao đơn (lát 5, 6); NHAP_TRA khi nhận hàng đổi trả (lát 9).
 * XUAT_CHIET, NHAP_CHIET do NV kho lập phiếu chiết hàng (lát 13, S19b), các dòng của một phiếu cùng maPhieu.
 * Cột MySQL là enum(...): thêm giá trị mới phải ALTER TABLE bien_dong_kho tay (xem THIET-KE mục 8).
 */
public enum LoaiBienDong {
    /** Nhập hàng từ nhà cung cấp: tonThuc tăng. */
    NHAP,
    /** Giữ hàng cho đơn chưa giao: dangGiu tăng. */
    GIU_HANG,
    /** Nhả hàng đang giữ (đơn hủy / quá hạn): dangGiu giảm. */
    NHA_GIU,
    /** Bàn giao shipper: tonThuc và dangGiu cùng giảm. */
    BAN,
    /** Khách trả hàng còn nguyên vẹn, nhập lại kho: tonThuc tăng. */
    NHAP_TRA,
    /** Chai hỏng, vỡ, mất: tonThuc giảm. */
    HONG,
    /** Kiểm kê thấy lệch: tonThuc đặt bằng số đếm thực tế. */
    DIEU_CHINH,
    /** Mở chai nguồn để chiết: tonThuc chai nguồn giảm (không tính là bán, không tính là hỏng). */
    XUAT_CHIET,
    /** Ống chiết làm ra từ chai nguồn: tonThuc biến thể chiết tăng. */
    NHAP_CHIET
}
