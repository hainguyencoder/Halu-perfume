import { createContext, useContext, useState } from 'react'

// Phiên đăng nhập: token, họ tên, vai trò – lưu trong localStorage để tải lại trang không bị đăng xuất
const KHOA = ['token', 'hoTen', 'vaiTro']

export const VAI_TRO_NHAN_VIEN = ['CHU_CUA_HANG', 'NV_BAN_HANG', 'NV_KHO']

export const TEN_VAI_TRO = {
  KHACH_HANG: 'Khách hàng',
  CHU_CUA_HANG: 'Chủ cửa hàng',
  NV_BAN_HANG: 'NV bán hàng',
  NV_KHO: 'NV kho',
}

function docPhien() {
  const token = localStorage.getItem('token')
  if (!token) return null
  return { token, hoTen: localStorage.getItem('hoTen'), vaiTro: localStorage.getItem('vaiTro') }
}

export function xoaPhienDaLuu() {
  KHOA.forEach((k) => localStorage.removeItem(k))
}

const AuthContext = createContext(null)

export function AuthProvider({ children }) {
  const [phien, setPhien] = useState(docPhien)

  // Nhận kết quả đăng nhập / đăng ký từ backend: { token, hoTen, vaiTro }
  const dangNhap = ({ token, hoTen, vaiTro }) => {
    localStorage.setItem('token', token)
    localStorage.setItem('hoTen', hoTen)
    localStorage.setItem('vaiTro', vaiTro)
    setPhien({ token, hoTen, vaiTro })
  }

  const dangXuat = () => {
    xoaPhienDaLuu()
    setPhien(null)
  }

  // Sau khi sửa thông tin cá nhân thì đầu trang hiện tên mới
  const doiHoTen = (hoTen) => {
    localStorage.setItem('hoTen', hoTen)
    setPhien((p) => (p ? { ...p, hoTen } : p))
  }

  // Đổi mật khẩu xong backend trả token mới (token cũ hết hiệu lực)
  const doiToken = (token) => {
    localStorage.setItem('token', token)
    setPhien((p) => (p ? { ...p, token } : p))
  }

  const laNhanVien = !!phien && VAI_TRO_NHAN_VIEN.includes(phien.vaiTro)

  return (
    <AuthContext.Provider value={{ phien, laNhanVien, dangNhap, dangXuat, doiHoTen, doiToken }}>
      {children}
    </AuthContext.Provider>
  )
}

export function useAuth() {
  return useContext(AuthContext)
}
