import { NavLink, useNavigate } from 'react-router-dom'
import { useAuth } from '../store/AuthContext.jsx'
import { DangXuat, DoiTra, GhimBanDo, GoiHang, NguoiDung, TraiTim } from './BieuTuong.jsx'
import DuongDan from './DuongDan.jsx'

// UI-5: khung các trang tài khoản của khách (không có trong Figma): breadcrumb, menu trái, tiêu đề + nút bên phải.
// Điện thoại: menu thành dải chạm trượt ngang phía trên.
const MUC = [
  { den: '/tai-khoan', nhan: 'Tài khoản', Icon: NguoiDung, dung: true },
  { den: '/don-hang', nhan: 'Đơn hàng của tôi', Icon: GoiHang },
  { den: '/doi-tra', nhan: 'Đổi trả', Icon: DoiTra },
  { den: '/tai-khoan/dia-chi', nhan: 'Sổ địa chỉ', Icon: GhimBanDo },
  { den: '/yeu-thich', nhan: 'Yêu thích', Icon: TraiTim },
]

// Chữ cái đầu của tên gọi (từ cuối của họ tên: "Nguyễn Văn An" → "A")
export function chuCaiDau(hoTen) {
  const tu = (hoTen || '').trim().split(/\s+/)
  return (tu[tu.length - 1] || '?').charAt(0).toUpperCase()
}

export default function KhungTaiKhoan({ tieuDe, duongDan, thaoTac, children }) {
  const { phien, dangXuat } = useAuth()
  const navigate = useNavigate()
  const thoat = () => { dangXuat(); navigate('/') }

  return (
    <div className="tk">
      <DuongDan muc={duongDan || [{ nhan: tieuDe }]} />
      <div className="tk-luoi">
        <aside className="tk-menu">
          <div className="tk-nguoi">
            <span className="dg-anh" aria-hidden="true">{chuCaiDau(phien?.hoTen)}</span>
            <span><small>Xin chào,</small><strong>{phien?.hoTen}</strong></span>
          </div>
          <nav aria-label="Tài khoản">
            {MUC.map(({ den, nhan, Icon, dung }) => (
              <NavLink key={den} to={den} end={dung}><Icon co={20} />{nhan}</NavLink>
            ))}
            <button type="button" className="tk-thoat" onClick={thoat}><DangXuat co={20} />Đăng xuất</button>
          </nav>
        </aside>
        <section className="tk-noi-dung">
          <div className="tk-dau">
            <h1>{tieuDe}</h1>
            {thaoTac}
          </div>
          {children}
        </section>
      </div>
    </div>
  )
}
