import { Link } from 'react-router-dom'
import anhNen from '../assets/trang-chu/chao-mung.webp'
import { DauTich } from './BieuTuong.jsx'

// UI-5: khung chung cho đăng nhập, đăng ký, quên / đặt lại mật khẩu (không có trong Figma).
// Trái: dải navy có ảnh và lợi ích khi có tài khoản; phải: form trên nền trắng.
const LOI_ICH = [
  'Theo dõi đơn hàng và lịch sử mua',
  'Lưu sản phẩm yêu thích, sổ địa chỉ giao hàng',
  'Đánh giá sản phẩm đã mua, gửi yêu cầu đổi trả',
  'Thanh toán VNPay, MoMo, chuyển khoản QR hoặc khi nhận hàng',
]

export default function KhungXacThuc({ tieuDe, moTa, children }) {
  return (
    <div className="xt">
      <aside className="xt-anh" style={{ '--anh-nen': `url(${anhNen})` }}>
        <div className="xt-anh-chu">
          <Link to="/" className="logo">HALU Perfume</Link>
          <p className="xt-khau-hieu">Nước hoa chính hãng cho mọi dịp</p>
          <ul>
            {LOI_ICH.map((l) => <li key={l}><DauTich co={18} />{l}</li>)}
          </ul>
        </div>
      </aside>
      <div className="xt-than">
        <h1>{tieuDe}</h1>
        {moTa && <p className="xt-mo-ta">{moTa}</p>}
        {children}
      </div>
    </div>
  )
}
