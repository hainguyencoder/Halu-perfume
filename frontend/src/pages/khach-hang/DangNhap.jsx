import { useState } from 'react'
import { Link, Navigate, useLocation, useNavigate } from 'react-router-dom'
import axiosClient from '../../api/axiosClient.js'
import KhungXacThuc from '../../components/KhungXacThuc.jsx'
import ONhap from '../../components/ONhap.jsx'
import { useAuth, VAI_TRO_NHAN_VIEN } from '../../store/AuthContext.jsx'
import { docLoi } from '../../utils/loi.js'

export default function DangNhap() {
  const { phien, dangNhap } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const [form, setForm] = useState({ email: '', matKhau: '' })
  const [loi, setLoi] = useState(null)
  const [dangGui, setDangGui] = useState(false)

  if (phien) return <Navigate to="/" replace />

  const doi = (e) => setForm({ ...form, [e.target.name]: e.target.value })

  const gui = async (e) => {
    e.preventDefault()
    setDangGui(true)
    setLoi(null)
    try {
      const { data } = await axiosClient.post('/auth/dang-nhap', form)
      dangNhap(data)
      // Về trang đang muốn vào trước đó; nhân viên mặc định vào trang quản trị
      const macDinh = VAI_TRO_NHAN_VIEN.includes(data.vaiTro) ? '/quan-tri' : '/'
      navigate(location.state?.tu || macDinh, { replace: true })
    } catch (err) {
      setLoi(docLoi(err))
    } finally {
      setDangGui(false)
    }
  }

  return (
    <KhungXacThuc tieuDe="Đăng nhập" moTa="Chào mừng bạn quay lại HALU Perfume.">
      <form className="xt-form" onSubmit={gui} noValidate>
        {!loi && location.state?.thongBao && <p className="thong-bao thanh-cong">{location.state.thongBao}</p>}
        {loi && <p className="thong-bao loi">{loi.thongBao}</p>}
        <ONhap nhan="Email" name="email" type="email" autoComplete="email" placeholder="ban@email.com"
          value={form.email} onChange={doi} loi={loi?.chiTiet.email} />
        <ONhap nhan="Mật khẩu" name="matKhau" type="password" autoComplete="current-password"
          value={form.matKhau} onChange={doi} loi={loi?.chiTiet.matKhau} />
        <p className="xt-lien-ket-phu"><Link to="/quen-mat-khau">Quên mật khẩu?</Link></p>
        <button type="submit" className="xt-nut" disabled={dangGui}>{dangGui ? 'Đang đăng nhập…' : 'Đăng nhập'}</button>
      </form>
      <p className="xt-ngan"><span>Chưa có tài khoản?</span></p>
      <Link to="/dang-ky" state={location.state?.tu ? { tu: location.state.tu } : undefined} className="nut-phu xt-nut">Tạo tài khoản mới</Link>
    </KhungXacThuc>
  )
}
