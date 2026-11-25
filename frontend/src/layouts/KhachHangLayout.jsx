import { useEffect, useRef, useState } from 'react'
import { Outlet, Link, NavLink, useLocation, useNavigate } from 'react-router-dom'
import axiosClient from '../api/axiosClient.js'
import { useAuth } from '../store/AuthContext.jsx'
import { useGioHang } from '../store/GioHangContext.jsx'
import { DanhSach, Dong, NguoiDung, TimKiem, TraiTim, TuiXach } from '../components/BieuTuong.jsx'

// Menu chính theo Figma (Home · Shop · About us · Services · Blog)
const MENU = [
  { den: '/', nhan: 'Trang chủ', dung: true },
  { den: '/san-pham', nhan: 'Sản phẩm' },
  { den: '/gioi-thieu', nhan: 'Giới thiệu' },
  { den: '/dich-vu', nhan: 'Dịch vụ' },
  { den: '/tin-tuc', nhan: 'Tin tức' },
]

// Khung chung cho trang khách hàng (giao diện tối theo Figma): đầu trang, nội dung, chân trang
export default function KhachHangLayout() {
  const location = useLocation()

  // Đổi trang thì cuộn lên đầu (trừ khi chỉ đổi bộ lọc trên cùng một trang)
  useEffect(() => { window.scrollTo(0, 0) }, [location.pathname])

  return (
    <div className="giao-dien-khach">
      <DauTrang />
      <main className="noi-dung">
        <Outlet />
      </main>
      <ChanTrang />
    </div>
  )
}

function Logo() {
  return <Link to="/" className="logo" aria-label="HALU Perfume – về trang chủ">HALU Perfume</Link>
}

// Đóng một ô bật lên khi bấm ra ngoài hoặc nhấn Esc
function useDongKhiRaNgoai(mo, dong) {
  const ref = useRef(null)
  useEffect(() => {
    if (!mo) return undefined
    const bam = (e) => { if (ref.current && !ref.current.contains(e.target)) dong() }
    const phim = (e) => { if (e.key === 'Escape') dong() }
    document.addEventListener('mousedown', bam)
    document.addEventListener('keydown', phim)
    return () => {
      document.removeEventListener('mousedown', bam)
      document.removeEventListener('keydown', phim)
    }
  }, [mo, dong])
  return ref
}

function DauTrang() {
  const { phien, laNhanVien, dangXuat } = useAuth()
  const { soLuong } = useGioHang()
  const navigate = useNavigate()
  const location = useLocation()
  const [moMenu, setMoMenu] = useState(false)
  const [moTim, setMoTim] = useState(false)
  const [moTaiKhoan, setMoTaiKhoan] = useState(false)
  const [tuKhoa, setTuKhoa] = useState('')
  const refTim = useDongKhiRaNgoai(moTim, () => setMoTim(false))
  const refTaiKhoan = useDongKhiRaNgoai(moTaiKhoan, () => setMoTaiKhoan(false))

  // Sang trang khác thì đóng hết menu đang mở
  useEffect(() => {
    setMoMenu(false)
    setMoTim(false)
    setMoTaiKhoan(false)
  }, [location.pathname, location.search])

  const tim = (e) => {
    e.preventDefault()
    const tk = tuKhoa.trim()
    navigate(tk ? `/san-pham?tuKhoa=${encodeURIComponent(tk)}` : '/san-pham')
    setTuKhoa('')
  }

  const thoat = () => {
    dangXuat()
    navigate('/')
  }

  return (
    <header className="dau-trang">
      <div className="khung-dau-trang">
        <button type="button" className="nut-bieu-tuong nut-menu" onClick={() => setMoMenu((m) => !m)}
          aria-expanded={moMenu} aria-controls="menu-chinh" aria-label={moMenu ? 'Đóng menu' : 'Mở menu'}>
          {moMenu ? <Dong /> : <DanhSach />}
        </button>
        <Logo />
        <nav id="menu-chinh" className={`menu-chinh ${moMenu ? 'mo' : ''}`} aria-label="Menu chính">
          {MENU.map((m) => (
            <NavLink key={m.den} to={m.den} end={m.dung}>{m.nhan}</NavLink>
          ))}
        </nav>
        <div className="cum-bieu-tuong">
          <div className="o-bat-len" ref={refTim}>
            <button type="button" className="nut-bieu-tuong" onClick={() => setMoTim((m) => !m)}
              aria-expanded={moTim} aria-label="Tìm sản phẩm">
              <TimKiem />
            </button>
            {moTim && (
              <form className="hop-bat-len hop-tim" role="search" onSubmit={tim}>
                <input type="search" autoFocus value={tuKhoa} onChange={(e) => setTuKhoa(e.target.value)}
                  placeholder="Tên nước hoa, thương hiệu…" aria-label="Từ khóa tìm kiếm" />
                <button type="submit">Tìm</button>
              </form>
            )}
          </div>

          {phien ? (
            <div className="o-bat-len" ref={refTaiKhoan}>
              <button type="button" className="nut-bieu-tuong" onClick={() => setMoTaiKhoan((m) => !m)}
                aria-expanded={moTaiKhoan} aria-haspopup="true" aria-label="Tài khoản của tôi">
                <NguoiDung />
              </button>
              {moTaiKhoan && (
                <div className="hop-bat-len menu-tai-khoan">
                  <p>Xin chào, <strong>{phien.hoTen}</strong></p>
                  <Link to="/tai-khoan">Tài khoản</Link>
                  <Link to="/don-hang">Đơn hàng của tôi</Link>
                  <Link to="/doi-tra">Đổi trả của tôi</Link>
                  <Link to="/tai-khoan/dia-chi">Sổ địa chỉ</Link>
                  {laNhanVien && <Link to="/quan-tri">Trang quản trị</Link>}
                  <button type="button" className="nut-chu-thuong" onClick={thoat}>Đăng xuất</button>
                </div>
              )}
            </div>
          ) : (
            <Link to="/dang-nhap" className="nut-bieu-tuong" aria-label="Đăng nhập" title="Đăng nhập">
              <NguoiDung />
            </Link>
          )}

          <Link to="/yeu-thich" className="nut-bieu-tuong" aria-label="Sản phẩm yêu thích" title="Yêu thích">
            <TraiTim />
          </Link>
          <Link to="/gio-hang" className="nut-bieu-tuong lien-ket-gio"
            aria-label={soLuong > 0 ? `Giỏ hàng, ${soLuong} sản phẩm` : 'Giỏ hàng'} title="Giỏ hàng">
            <TuiXach />
            {soLuong > 0 && <span className="so-tren-gio" aria-hidden="true">{soLuong > 99 ? '99+' : soLuong}</span>}
          </Link>
        </div>
      </div>
    </header>
  )
}

// Chân trang: thay khối "đăng ký nhận tin" của Figma (chưa có chức năng) bằng lời giới thiệu + lối vào gợi ý mùi hương
function ChanTrang() {
  // Lát 10: trang giới thiệu, chính sách do quản trị viết
  const [lienKet, setLienKet] = useState([])
  const [danhMuc, setDanhMuc] = useState([])

  useEffect(() => {
    axiosClient.get('/bai-viet/lien-ket').then(({ data }) => setLienKet(data)).catch(() => {})
    axiosClient.get('/danh-muc').then(({ data }) => setDanhMuc(data)).catch(() => {})
  }, [])

  const chinhSach = lienKet.filter((b) => b.loai === 'CHINH_SACH')
  // Bài giới thiệu khác (ngoài 2 trang cố định trên menu)
  const gioiThieuKhac = lienKet.filter((b) => b.loai === 'GIOI_THIEU' && !['gioi-thieu', 'dich-vu'].includes(b.slug))

  return (
    <footer className="chan-trang">
      <div className="khung-chan-trang">
        <div className="cot-thuong-hieu">
          <Logo />
          <p className="khau-hieu">Nước hoa chính hãng cho mọi dịp</p>
          <p>Đủ dung tích từ chiết mini đến full size, tư vấn chọn mùi theo phong cách của bạn.</p>
          <Link to="/goi-y" className="nut">Tìm mùi hương của bạn</Link>
        </div>
        <div className="cot-lien-ket">
          <nav aria-label="Danh mục">
            <h2>Danh mục</h2>
            <Link to="/san-pham">Tất cả sản phẩm</Link>
            {danhMuc.slice(0, 5).map((d) => <Link key={d.id} to={`/san-pham?danhMucId=${d.id}`}>{d.ten}</Link>)}
          </nav>
          <nav aria-label="Mua sắm">
            <h2>Mua sắm</h2>
            <Link to="/goi-y">Gợi ý mùi hương</Link>
            <Link to="/san-pham?gioiTinh=NAM">Nước hoa nam</Link>
            <Link to="/san-pham?gioiTinh=NU">Nước hoa nữ</Link>
            <Link to="/san-pham?gioiTinh=UNISEX">Unisex</Link>
            <Link to="/gio-hang">Giỏ hàng</Link>
          </nav>
          <nav aria-label="Chăm sóc khách hàng">
            <h2>Chăm sóc khách hàng</h2>
            <Link to="/hoi-dap">Câu hỏi thường gặp</Link>
            <Link to="/don-hang">Theo dõi đơn hàng</Link>
            <Link to="/doi-tra">Đổi trả</Link>
            {chinhSach.map((b) => <Link key={b.id} to={`/bai-viet/${b.slug}`}>{b.tieuDe}</Link>)}
          </nav>
          <nav aria-label="Về HALU">
            <h2>Về HALU</h2>
            <Link to="/gioi-thieu">Giới thiệu</Link>
            <Link to="/dich-vu">Dịch vụ</Link>
            <Link to="/tin-tuc">Tin tức</Link>
            {gioiThieuKhac.map((b) => <Link key={b.id} to={`/bai-viet/${b.slug}`}>{b.tieuDe}</Link>)}
          </nav>
        </div>
      </div>
      <p className="ban-quyen">© {new Date().getFullYear()} HALU Perfume. Bảo lưu mọi quyền.</p>
    </footer>
  )
}
