import { Navigate, Outlet, useLocation } from 'react-router-dom'
import { useAuth } from '../store/AuthContext.jsx'

// Chặn đường dẫn: chưa đăng nhập thì về /dang-nhap (nhớ trang đang muốn vào),
// đăng nhập rồi nhưng vai trò không nằm trong danhSachVaiTro thì về trang chủ (nhân viên về trang Tổng quan quản trị –
// VD vừa bị chủ cửa hàng đổi vai trò, sửa lỗi L-07).
export default function YeuCauDangNhap({ danhSachVaiTro, children }) {
  const { phien, laNhanVien } = useAuth()
  const location = useLocation()

  if (!phien) {
    return <Navigate to="/dang-nhap" replace state={{ tu: location.pathname }} />
  }
  if (danhSachVaiTro && !danhSachVaiTro.includes(phien.vaiTro)) {
    return <Navigate to={laNhanVien ? '/quan-tri' : '/'} replace />
  }
  return children ?? <Outlet />
}
