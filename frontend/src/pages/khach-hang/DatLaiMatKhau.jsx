import { useEffect, useState } from 'react'
import { Link, useNavigate, useSearchParams } from 'react-router-dom'
import axiosClient from '../../api/axiosClient.js'
import KhungXacThuc from '../../components/KhungXacThuc.jsx'
import ONhap from '../../components/ONhap.jsx'
import { useAuth } from '../../store/AuthContext.jsx'
import { docLoi } from '../../utils/loi.js'

// Mở link trong email quên mật khẩu (/dat-lai-mat-khau?ma=...): kiểm tra link rồi nhập mật khẩu mới
export default function DatLaiMatKhau() {
  const [thamSo] = useSearchParams()
  const ma = thamSo.get('ma') || ''
  const navigate = useNavigate()
  const { phien, dangXuat } = useAuth()
  const [thongTin, setThongTin] = useState(null) // { email, hetHan }
  const [loiLink, setLoiLink] = useState(null)
  const [form, setForm] = useState({ matKhauMoi: '', nhapLai: '' })
  const [loi, setLoi] = useState(null)
  const [dangGui, setDangGui] = useState(false)

  useEffect(() => {
    if (!ma) {
      setLoiLink('Link đặt lại mật khẩu không đầy đủ. Vui lòng mở lại link trong email.')
      return
    }
    axiosClient.post('/auth/dat-lai-mat-khau/kiem-tra', { ma })
      .then(({ data }) => setThongTin(data))
      .catch((err) => setLoiLink(docLoi(err).thongBao))
  }, [ma])

  const gui = async (e) => {
    e.preventDefault()
    setLoi(null)
    if (form.matKhauMoi !== form.nhapLai) {
      setLoi({ thongBao: 'Mật khẩu nhập lại không khớp', chiTiet: { nhapLai: 'Không khớp mật khẩu mới' } })
      return
    }
    setDangGui(true)
    try {
      const { data } = await axiosClient.post('/auth/dat-lai-mat-khau', { ma, matKhauMoi: form.matKhauMoi })
      // Mật khẩu đổi thì mọi phiên cũ hết hiệu lực, kể cả phiên đang mở trên trình duyệt này
      if (phien) dangXuat()
      navigate('/dang-nhap', { replace: true, state: { thongBao: data.thongBao } })
    } catch (err) {
      const l = docLoi(err)
      if (l.chiTiet.ma) setLoiLink(l.chiTiet.ma)
      else setLoi(l)
    } finally {
      setDangGui(false)
    }
  }

  if (loiLink) {
    return (
      <KhungXacThuc tieuDe="Đặt lại mật khẩu">
        <p className="thong-bao loi">{loiLink}</p>
        <Link to="/quen-mat-khau" className="nut xt-nut">Gửi link mới</Link>
        <p className="xt-quay-lai"><Link to="/dang-nhap">← Quay lại đăng nhập</Link></p>
      </KhungXacThuc>
    )
  }
  if (!thongTin) return <KhungXacThuc tieuDe="Đặt lại mật khẩu"><p className="xt-ghi-chu">Đang kiểm tra link…</p></KhungXacThuc>

  return (
    <KhungXacThuc tieuDe="Đặt mật khẩu mới"
      moTa={<>Tài khoản <strong>{thongTin.email}</strong>. Link hết hạn lúc{' '}
        {new Date(thongTin.hetHan).toLocaleTimeString('vi-VN', { hour: '2-digit', minute: '2-digit' })}.</>}>
      <form className="xt-form" onSubmit={gui} noValidate>
        {loi && <p className="thong-bao loi">{loi.thongBao}</p>}
        <ONhap nhan="Mật khẩu mới (8–64 ký tự)" type="password" autoComplete="new-password"
          value={form.matKhauMoi} loi={loi?.chiTiet.matKhauMoi}
          onChange={(e) => setForm({ ...form, matKhauMoi: e.target.value })} />
        <ONhap nhan="Nhập lại mật khẩu mới" type="password" autoComplete="new-password"
          value={form.nhapLai} loi={loi?.chiTiet.nhapLai}
          onChange={(e) => setForm({ ...form, nhapLai: e.target.value })} />
        <button type="submit" className="xt-nut" disabled={dangGui}>{dangGui ? 'Đang lưu…' : 'Đặt mật khẩu mới'}</button>
      </form>
    </KhungXacThuc>
  )
}
