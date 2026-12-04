import { useEffect, useState } from 'react'
import axiosClient from '../../api/axiosClient.js'
import { KhoaSo } from '../../components/BieuTuong.jsx'
import KhungTaiKhoan from '../../components/KhungTaiKhoan.jsx'
import ONhap from '../../components/ONhap.jsx'
import { TEN_VAI_TRO, useAuth } from '../../store/AuthContext.jsx'
import { docLoi } from '../../utils/loi.js'
import KhungCho from '../../components/KhungCho.jsx'

// Xem / sửa thông tin cá nhân và đổi mật khẩu (UC08, sơ đồ S2)
export default function TaiKhoan() {
  const { doiHoTen } = useAuth()
  const [nguoiDung, setNguoiDung] = useState(null)
  const [loiTai, setLoiTai] = useState(null)

  const [thongTin, setThongTin] = useState({ hoTen: '', soDienThoai: '' })
  const [kqThongTin, setKqThongTin] = useState(null)

  const [matKhau, setMatKhau] = useState({ matKhauCu: '', matKhauMoi: '', nhapLai: '' })
  const [kqMatKhau, setKqMatKhau] = useState(null)

  useEffect(() => {
    axiosClient.get('/tai-khoan/toi')
      .then(({ data }) => {
        setNguoiDung(data)
        setThongTin({ hoTen: data.hoTen, soDienThoai: data.soDienThoai || '' })
      })
      .catch((err) => setLoiTai(docLoi(err).thongBao))
  }, [])

  const luuThongTin = async (e) => {
    e.preventDefault()
    setKqThongTin(null)
    try {
      const { data } = await axiosClient.put('/tai-khoan/toi', thongTin)
      setNguoiDung(data)
      doiHoTen(data.hoTen)
      setKqThongTin({ thanhCong: 'Đã lưu thông tin' })
    } catch (err) {
      setKqThongTin({ loi: docLoi(err) })
    }
  }

  const luuMatKhau = async (e) => {
    e.preventDefault()
    setKqMatKhau(null)
    if (matKhau.matKhauMoi !== matKhau.nhapLai) {
      setKqMatKhau({ loi: { thongBao: 'Mật khẩu nhập lại không khớp', chiTiet: { nhapLai: 'Không khớp mật khẩu mới' } } })
      return
    }
    try {
      const { data } = await axiosClient.put('/tai-khoan/mat-khau', {
        matKhauCu: matKhau.matKhauCu,
        matKhauMoi: matKhau.matKhauMoi,
      })
      // Backend đã gửi cookie token mới, thiết bị này không bị đăng xuất
      setMatKhau({ matKhauCu: '', matKhauMoi: '', nhapLai: '' })
      setKqMatKhau({ thanhCong: data.thongBao })
    } catch (err) {
      setKqMatKhau({ loi: docLoi(err) })
    }
  }

  if (loiTai) return <KhungTaiKhoan tieuDe="Tài khoản của tôi"><p className="thong-bao loi">{loiTai}</p></KhungTaiKhoan>
  if (!nguoiDung) return <KhungTaiKhoan tieuDe="Tài khoản của tôi"><KhungCho kieu="chu" /></KhungTaiKhoan>

  const loiTT = kqThongTin?.loi?.chiTiet || {}
  const loiMK = kqMatKhau?.loi?.chiTiet || {}

  return (
    <KhungTaiKhoan tieuDe="Tài khoản của tôi" duongDan={[{ nhan: 'Tài khoản' }]}>
      <dl className="tk-tom-tat">
        <div><dt>Email</dt><dd>{nguoiDung.email}</dd></div>
        <div><dt>Loại tài khoản</dt><dd>{TEN_VAI_TRO[nguoiDung.vaiTro]}</dd></div>
        <div><dt>Tham gia</dt><dd>{new Date(nguoiDung.ngayTao).toLocaleDateString('vi-VN')}</dd></div>
      </dl>

      <div className="tk-hai-cot">
        <form className="tk-the" onSubmit={luuThongTin} noValidate>
          <h2>Thông tin cá nhân</h2>
          {kqThongTin?.thanhCong && <p className="thong-bao thanh-cong">{kqThongTin.thanhCong}</p>}
          {kqThongTin?.loi && <p className="thong-bao loi">{kqThongTin.loi.thongBao}</p>}
          <ONhap nhan="Email (dùng để đăng nhập)" value={nguoiDung.email} disabled />
          <ONhap nhan="Họ tên" value={thongTin.hoTen} loi={loiTT.hoTen} autoComplete="name"
            onChange={(e) => setThongTin({ ...thongTin, hoTen: e.target.value })} />
          <ONhap nhan="Số điện thoại" type="tel" value={thongTin.soDienThoai} loi={loiTT.soDienThoai} autoComplete="tel"
            onChange={(e) => setThongTin({ ...thongTin, soDienThoai: e.target.value })} />
          <button type="submit">Lưu thông tin</button>
        </form>

        <form className="tk-the" onSubmit={luuMatKhau} noValidate>
          <h2><KhoaSo co={22} />Đổi mật khẩu</h2>
          {kqMatKhau?.thanhCong && <p className="thong-bao thanh-cong">{kqMatKhau.thanhCong}</p>}
          {kqMatKhau?.loi && <p className="thong-bao loi">{kqMatKhau.loi.thongBao}</p>}
          <ONhap nhan="Mật khẩu hiện tại" type="password" autoComplete="current-password"
            value={matKhau.matKhauCu} loi={loiMK.matKhauCu}
            onChange={(e) => setMatKhau({ ...matKhau, matKhauCu: e.target.value })} />
          <ONhap nhan="Mật khẩu mới (ít nhất 8 ký tự)" type="password" autoComplete="new-password"
            value={matKhau.matKhauMoi} loi={loiMK.matKhauMoi}
            onChange={(e) => setMatKhau({ ...matKhau, matKhauMoi: e.target.value })} />
          <ONhap nhan="Nhập lại mật khẩu mới" type="password" autoComplete="new-password"
            value={matKhau.nhapLai} loi={loiMK.nhapLai}
            onChange={(e) => setMatKhau({ ...matKhau, nhapLai: e.target.value })} />
          <button type="submit">Đổi mật khẩu</button>
        </form>
      </div>
    </KhungTaiKhoan>
  )
}
