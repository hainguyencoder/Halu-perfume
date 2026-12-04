// Phiên đăng nhập lưu trong localStorage: chỉ họ tên và vai trò (để tải lại trang vẫn biết đang đăng nhập).
// Lát 1 nâng cấp bảo mật: token KHÔNG còn ở đây – backend giữ trong cookie HttpOnly, script trên trang không đọc được.
const KHOA = ['hoTen', 'vaiTro']
// Khóa của bản cũ (token trong localStorage) – còn sót thì xóa
const KHOA_CU = 'token'

export function docPhien() {
  if (localStorage.getItem(KHOA_CU)) {
    // Phiên kiểu cũ: không có cookie nên coi như chưa đăng nhập, mời đăng nhập lại
    xoaPhienDaLuu()
    return null
  }
  const vaiTro = localStorage.getItem('vaiTro')
  if (!vaiTro) return null
  return { hoTen: localStorage.getItem('hoTen'), vaiTro }
}

export function luuPhien({ hoTen, vaiTro }) {
  localStorage.setItem('hoTen', hoTen)
  localStorage.setItem('vaiTro', vaiTro)
}

export function luuHoTen(hoTen) {
  localStorage.setItem('hoTen', hoTen)
}

export function xoaPhienDaLuu() {
  ;[...KHOA, KHOA_CU].forEach((k) => localStorage.removeItem(k))
}

// Sửa lỗi L-04: lý do bị đưa về trang Đăng nhập (tài khoản bị khóa, mật khẩu đã đổi, phiên hết hạn).
// Trang tải lại khi chuyển nên giữ tạm trong sessionStorage; trang Đăng nhập hiện một lần rồi xóa.
const KHOA_LY_DO = 'lyDoDangXuat'

export function ghiLyDoDangXuat(thongBao) {
  try { sessionStorage.setItem(KHOA_LY_DO, thongBao) } catch { /* trình duyệt chặn lưu trữ: bỏ qua */ }
}

// Đọc và xóa tách riêng: React (StrictMode) có thể gọi hàm khởi tạo state hai lần
export function docLyDoDangXuat() {
  try { return sessionStorage.getItem(KHOA_LY_DO) } catch { return null }
}

export function xoaLyDoDangXuat() {
  try { sessionStorage.removeItem(KHOA_LY_DO) } catch { /* bỏ qua */ }
}
