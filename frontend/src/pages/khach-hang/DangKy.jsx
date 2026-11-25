import { useState } from 'react'
import { Link, Navigate, useLocation, useNavigate } from 'react-router-dom'
import axiosClient from '../../api/axiosClient.js'
import KhungXacThuc from '../../components/KhungXacThuc.jsx'
import ONhap from '../../components/ONhap.jsx'
import { useAuth } from '../../store/AuthContext.jsx'
import { docLoi } from '../../utils/loi.js'

export default function DangKy() {
  const { phien, dangNhap } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const [form, setForm] = useState({ hoTen: '', email: '', soDienThoai: '', matKhau: '', nhapLai: '' })
  const [loi, setLoi] = useState(null)
  const [dangGui, setDangGui] = useState(false)

  if (phien) return <Navigate to="/" replace />

  const doi = (e) => setForm({ ...form, [e.target.name]: e.target.value })

  const gui = async (e) => {
    e.preventDefault()
    if (form.matKhau !== form.nhapLai) {
      setLoi({ thongBao: 'Mật khẩu nhập lại không khớp', chiTiet: { nhapLai: 'Mật khẩu nhập lại không khớp' } })
      return
    }
    setDangGui(true)
    setLoi(null)
    try {
      const { nhapLai, ...duLieu } = form
      const { data } = await axiosClient.post('/auth/dang-ky', duLieu)
      dangNhap(data) // đăng ký xong là đăng nhập luôn
      navigate(location.state?.tu || '/', { replace: true }) // từ trang đăng nhập: về trang khách đang muốn vào
    } catch (err) {
      setLoi(docLoi(err))
    } finally {
      setDangGui(false)
    }
  }

  const c = loi?.chiTiet || {}
  return (
    <KhungXacThuc tieuDe="Tạo tài khoản" moTa="Chỉ mất một phút, đăng ký xong là mua hàng được ngay.">
      <form className="xt-form" onSubmit={gui} noValidate>
        {loi && <p className="thong-bao loi">{loi.thongBao}</p>}
        <ONhap nhan="Họ tên" name="hoTen" value={form.hoTen} onChange={doi} loi={c.hoTen} autoComplete="name" />
        <ONhap nhan="Email" name="email" type="email" value={form.email} onChange={doi} loi={c.email} autoComplete="email" />
        <ONhap nhan="Số điện thoại (không bắt buộc)" name="soDienThoai" type="tel" value={form.soDienThoai}
          onChange={doi} loi={c.soDienThoai} autoComplete="tel" />
        <div className="xt-hai-o">
          <ONhap nhan="Mật khẩu (ít nhất 8 ký tự)" name="matKhau" type="password" value={form.matKhau}
            onChange={doi} loi={c.matKhau} autoComplete="new-password" />
          <ONhap nhan="Nhập lại mật khẩu" name="nhapLai" type="password" value={form.nhapLai}
            onChange={doi} loi={c.nhapLai} autoComplete="new-password" />
        </div>
        <button type="submit" className="xt-nut" disabled={dangGui}>{dangGui ? 'Đang đăng ký…' : 'Đăng ký'}</button>
      </form>
      <p className="xt-ngan"><span>Đã có tài khoản?</span></p>
      <Link to="/dang-nhap" state={location.state} className="nut-phu xt-nut">Đăng nhập</Link>
    </KhungXacThuc>
  )
}
