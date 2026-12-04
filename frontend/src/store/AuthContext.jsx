import { createContext, useCallback, useContext, useEffect, useState } from 'react'
import axiosClient, { SU_KIEN_THIEU_QUYEN } from '../api/axiosClient.js'
import { docPhien, luuHoTen, luuPhien, xoaPhienDaLuu } from './phienLuuTru.js'

// Phiên đăng nhập: họ tên, vai trò. Token nằm trong cookie HttpOnly do backend quản lý (lát 1 nâng cấp bảo mật).

export const VAI_TRO_NHAN_VIEN = ['CHU_CUA_HANG', 'NV_BAN_HANG', 'NV_KHO']

export const TEN_VAI_TRO = {
  KHACH_HANG: 'Khách hàng',
  CHU_CUA_HANG: 'Chủ cửa hàng',
  NV_BAN_HANG: 'NV bán hàng',
  NV_KHO: 'NV kho',
}

const AuthContext = createContext(null)

export function AuthProvider({ children }) {
  const [phien, setPhien] = useState(docPhien)

  // Nhận kết quả đăng nhập / đăng ký từ backend: { hoTen, vaiTro } (cookie token đã được backend gửi kèm)
  const dangNhap = ({ hoTen, vaiTro }) => {
    luuPhien({ hoTen, vaiTro })
    setPhien({ hoTen, vaiTro })
  }

  // Xóa phiên trên trang ngay, đồng thời nhờ backend xóa cookie token
  const dangXuat = () => {
    axiosClient.post('/auth/dang-xuat').catch(() => {})
    xoaPhienDaLuu()
    setPhien(null)
  }

  // Sau khi sửa thông tin cá nhân thì đầu trang hiện tên mới
  const doiHoTen = (hoTen) => {
    luuHoTen(hoTen)
    setPhien((p) => (p ? { ...p, hoTen } : p))
  }

  // Sửa lỗi L-07: chủ cửa hàng đổi vai trò thì máy chủ áp ngay, còn trình duyệt vẫn nhớ vai trò cũ.
  // Hỏi lại tài khoản của mình (khung quản trị gọi mỗi lần chuyển trang, và khi gặp lỗi 403) rồi cập nhật phiên nếu khác.
  const lamMoiPhien = useCallback(() => {
    if (!docPhien()) return
    axiosClient.get('/tai-khoan/toi').then(({ data }) => {
      setPhien((p) => {
        if (!p || (p.hoTen === data.hoTen && p.vaiTro === data.vaiTro)) return p
        luuPhien({ hoTen: data.hoTen, vaiTro: data.vaiTro })
        return { hoTen: data.hoTen, vaiTro: data.vaiTro }
      })
    }).catch(() => {}) // 401 đã được axiosClient xử lý (về trang đăng nhập)
  }, [])

  useEffect(() => {
    window.addEventListener(SU_KIEN_THIEU_QUYEN, lamMoiPhien)
    return () => window.removeEventListener(SU_KIEN_THIEU_QUYEN, lamMoiPhien)
  }, [lamMoiPhien])

  const laNhanVien = !!phien && VAI_TRO_NHAN_VIEN.includes(phien.vaiTro)

  return (
    <AuthContext.Provider value={{ phien, laNhanVien, dangNhap, dangXuat, doiHoTen, lamMoiPhien }}>
      {children}
    </AuthContext.Provider>
  )
}

export function useAuth() {
  return useContext(AuthContext)
}
