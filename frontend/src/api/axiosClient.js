import axios from 'axios'
import { docLyDoDangXuat, docPhien, ghiLyDoDangXuat, xoaPhienDaLuu } from '../store/phienLuuTru.js'

// Một chỗ duy nhất gọi backend. Lát 1 nâng cấp bảo mật: token nằm trong cookie HttpOnly `halu_token`;
// trang và backend cùng địa chỉ (proxy Vite /api) nên trình duyệt tự gửi cookie, không cần gắn header.
const axiosClient = axios.create({ baseURL: '/api' })

const CAN_DANG_NHAP = 'Bạn cần đăng nhập'
const HET_HAN = 'Phiên đăng nhập đã hết hạn, vui lòng đăng nhập lại'

// Sự kiện báo "không đủ quyền" (403) – AuthContext nghe để hỏi lại vai trò (sửa lỗi L-07)
export const SU_KIEN_THIEU_QUYEN = 'halu:thieu-quyen'

// 401 = phiên hết hạn / sai / tài khoản bị khóa / mật khẩu đã đổi: xóa phiên, chuyển về trang đăng nhập.
// Trừ chính API đăng nhập, đăng ký (sai mật khẩu cũng trả 401, chỉ cần hiện lỗi).
axiosClient.interceptors.response.use(
  (res) => res,
  (err) => {
    const laApiDangNhap = err.config?.url?.startsWith('/auth/')
    if (err.response?.status === 401 && !laApiDangNhap) {
      const coPhien = !!docPhien()
      xoaPhienDaLuu()
      if (window.location.pathname !== '/dang-nhap') {
        // Sửa lỗi L-04: mang lý do sang trang Đăng nhập. Cookie hết hạn cùng lúc với token nên trình duyệt không gửi gì,
        // máy chủ chỉ báo "Bạn cần đăng nhập" – với người đang đăng nhập thì đó là phiên đã hết hạn.
        // Trang thường gọi nhiều API cùng lúc: lỗi đầu tiên mang lý do thật (và xóa cookie), các lỗi sau chỉ còn
        // "Bạn cần đăng nhập" nên không ghi đè.
        const thongBao = err.response.data?.thongBao
        if (coPhien || !docLyDoDangXuat()) {
          ghiLyDoDangXuat(!thongBao || (coPhien && thongBao === CAN_DANG_NHAP) ? HET_HAN : thongBao)
        }
        window.location.assign('/dang-nhap')
      }
    }
    if (err.response?.status === 403 && !laApiDangNhap) {
      window.dispatchEvent(new Event(SU_KIEN_THIEU_QUYEN))
    }
    return Promise.reject(err)
  },
)

export default axiosClient
