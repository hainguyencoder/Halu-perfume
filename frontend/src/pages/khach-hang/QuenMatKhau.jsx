import { useState } from 'react'
import { Link, Navigate } from 'react-router-dom'
import axiosClient from '../../api/axiosClient.js'
import KhungXacThuc from '../../components/KhungXacThuc.jsx'
import ONhap from '../../components/ONhap.jsx'
import { useAuth } from '../../store/AuthContext.jsx'
import { docLoi } from '../../utils/loi.js'

// Quên mật khẩu (UC09, sơ đồ S1): nhập email → cửa hàng gửi link đặt lại mật khẩu
export default function QuenMatKhau() {
  const { phien } = useAuth()
  const [email, setEmail] = useState('')
  const [loi, setLoi] = useState(null)
  const [daGui, setDaGui] = useState(null)
  const [dangGui, setDangGui] = useState(false)

  if (phien) return <Navigate to="/tai-khoan" replace />

  const gui = async (e) => {
    e.preventDefault()
    setDangGui(true)
    setLoi(null)
    try {
      const { data } = await axiosClient.post('/auth/quen-mat-khau', { email })
      setDaGui(data.thongBao)
    } catch (err) {
      setLoi(docLoi(err))
    } finally {
      setDangGui(false)
    }
  }

  return (
    <KhungXacThuc tieuDe="Quên mật khẩu"
      moTa={daGui ? null : 'Nhập email bạn dùng để đăng nhập, chúng tôi sẽ gửi link đặt lại mật khẩu.'}>
      {daGui ? (
        <div className="xt-form">
          <p className="thong-bao thanh-cong">{daGui}</p>
          <p className="xt-ghi-chu">Link có hạn dùng ngắn và chỉ dùng được một lần. Không nhận được email?
            Kiểm tra cả thư rác, hoặc đợi khoảng 1 phút rồi gửi lại.</p>
          <button type="button" className="nut-phu xt-nut" onClick={() => setDaGui(null)}>Gửi lại</button>
        </div>
      ) : (
        <form className="xt-form" onSubmit={gui} noValidate>
          {loi && <p className="thong-bao loi">{loi.thongBao}</p>}
          <ONhap nhan="Email" name="email" type="email" autoComplete="email" placeholder="ban@email.com"
            value={email} onChange={(e) => setEmail(e.target.value)} loi={loi?.chiTiet.email} />
          <button type="submit" className="xt-nut" disabled={dangGui}>{dangGui ? 'Đang gửi…' : 'Gửi link đặt lại'}</button>
        </form>
      )}
      <p className="xt-quay-lai"><Link to="/dang-nhap">← Quay lại đăng nhập</Link></p>
    </KhungXacThuc>
  )
}
