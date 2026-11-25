// Lát 11 – tên hiển thị cho trang Người dùng (UC14)

// Các thẻ lọc (khớp NguoiDungDieuKien.Nhom ở backend)
export const NHOM_NGUOI_DUNG = {
  KHACH_HANG: 'Khách hàng',
  NHAN_VIEN: 'Nhân viên',
  BI_KHOA: 'Bị khóa',
}

// Vai trò chọn được khi tạo / lọc nhân viên
export const VAI_TRO_NHAN_VIEN_TAO = ['NV_BAN_HANG', 'NV_KHO', 'CHU_CUA_HANG']

// Mọi vai trò, dùng cho ô đổi vai trò
export const MOI_VAI_TRO = ['KHACH_HANG', 'NV_BAN_HANG', 'NV_KHO', 'CHU_CUA_HANG']

// Lớp màu nhãn vai trò (.nhan.xanh / .cam / .xam)
export const MAU_VAI_TRO = {
  KHACH_HANG: 'xam',
  NV_BAN_HANG: 'xanh',
  NV_KHO: 'xanh',
  CHU_CUA_HANG: 'cam',
}

// Việc mỗi vai trò làm được – hiện cạnh ô đổi vai trò
export const VIEC_CUA_VAI_TRO = {
  KHACH_HANG: 'Mua hàng trên web, không vào trang quản trị.',
  NV_BAN_HANG: 'Xác nhận / hủy đơn, tạo đơn tại quầy, đối soát tiền, duyệt và hoàn tất đổi trả.',
  NV_KHO: 'Tồn kho, đóng gói, vận đơn, bàn giao, kiểm tra hàng đổi trả.',
  CHU_CUA_HANG: 'Toàn quyền: mọi việc của nhân viên, sản phẩm, khuyến mãi, nội dung, người dùng, báo cáo.',
}
