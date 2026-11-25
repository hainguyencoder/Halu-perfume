import axios from 'axios'
import { xoaPhienDaLuu } from '../store/AuthContext.jsx'

// Một chỗ duy nhất gọi backend: tự gắn token đăng nhập vào mỗi yêu cầu
const axiosClient = axios.create({ baseURL: '/api' })

axiosClient.interceptors.request.use((config) => {
  const token = localStorage.getItem('token')
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

// 401 = token hết hạn / sai / tài khoản bị khóa: xóa phiên, chuyển về trang đăng nhập.
// Trừ chính API đăng nhập, đăng ký (sai mật khẩu cũng trả 401, chỉ cần hiện lỗi).
axiosClient.interceptors.response.use(
  (res) => res,
  (err) => {
    const laApiDangNhap = err.config?.url?.startsWith('/auth/')
    if (err.response?.status === 401 && !laApiDangNhap) {
      xoaPhienDaLuu()
      if (window.location.pathname !== '/dang-nhap') {
        window.location.assign('/dang-nhap')
      }
    }
    return Promise.reject(err)
  },
)

export default axiosClient
