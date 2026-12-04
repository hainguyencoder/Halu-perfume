import { useEffect, useState } from 'react'
import { Link, Navigate, useLocation } from 'react-router-dom'
import axiosClient from '../../api/axiosClient.js'
import KhungXacThuc from '../../components/KhungXacThuc.jsx'
import ONhap from '../../components/ONhap.jsx'
import { useAuth, VAI_TRO_NHAN_VIEN } from '../../store/AuthContext.jsx'
import { docLyDoDangXuat, xoaLyDoDangXuat } from '../../store/phienLuuTru.js'
import { docLoi } from '../../utils/loi.js'

export default function DangNhap() {
  const { phien, dangNhap } = useAuth()
  const location = useLocation()
  const [form, setForm] = useState({ email: '', matKhau: '' })
  const [loi, setLoi] = useState(null)
  const [dangGui, setDangGui] = useState(false)
  // Sửa lỗi L-04: vì sao bị đưa về đây (tài khoản bị khóa, mật khẩu đã đổi, phiên hết hạn) – hiện một lần
  const [lyDo] = useState(docLyDoDangXuat)
  useEffect(() => { xoaLyDoDangXuat() }, [])

  // Đã đăng nhập (kể cả ngay sau khi bấm Đăng nhập): về trang đang muốn vào trước đó; nhân viên mặc định vào trang quản trị.
  // Chỉ chuyển trang ở đây – gọi thêm navigate() trong gui() thì hai lần chuyển đua nhau và nhân viên bị đưa về trang chủ.
  if (phien) {
    const macDinh = VAI_TRO_NHAN_VIEN.includes(phien.vaiTro) ? '/quan-tri' : '/'
    return <Navigate to={location.state?.tu || macDinh} replace />
  }

  const doi = (e) => setForm({ ...form, [e.target.name]: e.target.value })

  const gui = async (e) => {
    e.preventDefault()
    setDangGui(true)
    setLoi(null)
    try {
      const { data } = await axiosClient.post('/auth/dang-nhap', form)
      dangNhap(data) // trang vẽ lại với phien → chuyển trang ở phần đầu hàm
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
        {!loi && !location.state?.thongBao && lyDo && <p className="thong-bao canh-bao" role="alert">{lyDo}</p>}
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
