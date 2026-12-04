import { useEffect, useState } from 'react'
import { Outlet, NavLink, Link, useLocation, useNavigate } from 'react-router-dom'
import axiosClient from '../api/axiosClient.js'
import { TEN_VAI_TRO, useAuth } from '../store/AuthContext.jsx'
import { chuCaiDau } from '../components/KhungTaiKhoan.jsx'
import {
  BieuDo, BinhLuan, ChaiNuocHoa, CuaHang, DangXuat, DanhSach, DoiTra, Dong, HinhAnh, HoaDon, LuoiO, NguoiDung,
  NhaKho, NhanHieu, NhomNguoi, TaiLieu, ThuMuc, TienMat, VeGiamGia,
} from '../components/BieuTuong.jsx'

const CHU = 'CHU_CUA_HANG'
const BAN = 'NV_BAN_HANG'
const KHO = 'NV_KHO'

// Menu trái theo nhóm việc (UI-6). `vaiTro` trống = mọi nhân viên; `dem` = khóa số việc cần làm (xem `demViec`)
const NHOM_MENU = [
  {
    ten: 'Bán hàng',
    muc: [
      { den: '/quan-tri', nhan: 'Tổng quan', BieuTuong: LuoiO, dung: true },
      { den: '/quan-tri/don-hang', nhan: 'Đơn hàng', BieuTuong: HoaDon, dem: 'donHang' },
      { den: '/quan-tri/doi-tra', nhan: 'Đổi trả', BieuTuong: DoiTra, dem: 'doiTra' },
      { den: '/quan-tri/doi-soat', nhan: 'Đối soát', BieuTuong: TienMat, vaiTro: [CHU, BAN], dem: 'doiSoat' },
    ],
  },
  {
    ten: 'Hàng hóa',
    muc: [
      { den: '/quan-tri/san-pham', nhan: 'Sản phẩm', BieuTuong: ChaiNuocHoa, vaiTro: [CHU] },
      { den: '/quan-tri/danh-muc', nhan: 'Danh mục', BieuTuong: ThuMuc, vaiTro: [CHU] },
      { den: '/quan-tri/thuong-hieu', nhan: 'Thương hiệu', BieuTuong: NhanHieu, vaiTro: [CHU] },
      { den: '/quan-tri/kho', nhan: 'Tồn kho', BieuTuong: NhaKho, vaiTro: [CHU, KHO], dem: 'kho', dung: true },
      { den: '/quan-tri/kho/phieu-nhap', nhan: 'Phiếu nhập', BieuTuong: TaiLieu, vaiTro: [CHU, KHO] },
    ],
  },
  {
    ten: 'Tiếp thị, nội dung',
    muc: [
      { den: '/quan-tri/ma-giam-gia', nhan: 'Mã giảm giá', BieuTuong: VeGiamGia, vaiTro: [CHU] },
      { den: '/quan-tri/danh-gia', nhan: 'Đánh giá', BieuTuong: BinhLuan, vaiTro: [CHU], dem: 'danhGia' },
      { den: '/quan-tri/banner', nhan: 'Banner', BieuTuong: HinhAnh, vaiTro: [CHU] },
      { den: '/quan-tri/bai-viet', nhan: 'Bài viết', BieuTuong: TaiLieu, vaiTro: [CHU] },
    ],
  },
  {
    ten: 'Cửa hàng',
    muc: [
      { den: '/quan-tri/nguoi-dung', nhan: 'Người dùng', BieuTuong: NhomNguoi, vaiTro: [CHU] },
      { den: '/quan-tri/bao-cao', nhan: 'Báo cáo', BieuTuong: BieuDo, vaiTro: [CHU] },
    ],
  },
]

const tong = (doiTuong, khoa) => khoa.reduce((s, k) => s + (Number(doiTuong?.[k]) || 0), 0)

// Số việc đang chờ đúng vai trò (cùng cách đếm với trang Tổng quan): bán hàng xác nhận đơn, kho đóng gói…
async function demViec(vaiTro) {
  const lay = (url) => axiosClient.get(url).then(({ data }) => data).catch(() => null)
  const [don, doiTra, doiSoat, danhGia, kho] = await Promise.all([
    lay('/quan-tri/don-hang/dem'),
    lay('/quan-tri/doi-tra/dem'),
    [CHU, BAN].includes(vaiTro) ? lay('/quan-tri/doi-soat/tong-quan') : null,
    vaiTro === CHU ? lay('/quan-tri/danh-gia/dem') : null,
    [CHU, KHO].includes(vaiTro) ? lay('/quan-tri/kho/tong-quan') : null,
  ])
  const viecDon = { [CHU]: ['CHO_XAC_NHAN', 'DA_XAC_NHAN'], [BAN]: ['CHO_XAC_NHAN'], [KHO]: ['DA_XAC_NHAN'] }
  const viecDoiTra = { [CHU]: ['CHO_DUYET', 'CHO_KIEM_TRA', 'CHO_HOAN_TAT'], [BAN]: ['CHO_DUYET', 'CHO_HOAN_TAT'], [KHO]: ['CHO_KIEM_TRA'] }
  return {
    donHang: tong(don, viecDon[vaiTro] || []),
    doiTra: tong(doiTra, viecDoiTra[vaiTro] || []),
    doiSoat: tong(doiSoat, ['soChuyenKhoan', 'soCod']),
    danhGia: tong(danhGia, ['CAN_TRA_LOI']),
    kho: tong(kho, ['soSapHet']),
  }
}

// Khung chung cho trang quản trị (UI-6): menu trái nền navy theo vai trò, thanh trên, nội dung nền trắng ánh bạc.
// Dưới 960px menu thành ngăn kéo mở bằng nút ☰.
export default function QuanTriLayout() {
  const { phien, dangXuat, lamMoiPhien } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const [moMenu, setMoMenu] = useState(false)
  const [dem, setDem] = useState({})

  const nhom = NHOM_MENU
    .map((n) => ({ ...n, muc: n.muc.filter((m) => !m.vaiTro || m.vaiTro.includes(phien.vaiTro)) }))
    .filter((n) => n.muc.length > 0)
  const mucHienTai = nhom.flatMap((n) => n.muc)
    .filter((m) => (m.dung ? location.pathname === m.den : location.pathname.startsWith(m.den)))
    .sort((a, b) => b.den.length - a.den.length)[0]

  // Sửa lỗi L-07: mỗi lần chuyển trang hỏi lại vai trò, để menu theo đúng quyền mới khi chủ cửa hàng vừa đổi vai trò
  useEffect(() => { lamMoiPhien() }, [location.pathname, lamMoiPhien])

  // Đổi trang: đóng ngăn kéo, cuộn lên đầu, đếm lại việc cần làm
  useEffect(() => {
    setMoMenu(false)
    window.scrollTo(0, 0)
    let conDung = true
    demViec(phien.vaiTro).then((d) => { if (conDung) setDem(d) })
    return () => { conDung = false }
  }, [location.pathname, phien.vaiTro])

  useEffect(() => {
    if (!moMenu) return
    const dong = (e) => { if (e.key === 'Escape') setMoMenu(false) }
    document.addEventListener('keydown', dong)
    return () => document.removeEventListener('keydown', dong)
  }, [moMenu])

  const thoat = () => {
    dangXuat()
    navigate('/dang-nhap')
  }

  const homNay = new Date().toLocaleDateString('vi-VN', { weekday: 'long', day: '2-digit', month: '2-digit', year: 'numeric' })

  return (
    <div className={`quan-tri${moMenu ? ' mo-menu' : ''}`}>
      <aside className="menu-quan-tri" id="menu-quan-tri" aria-label="Menu quản trị">
        <div className="qt-logo">
          <Link to="/quan-tri" className="logo">HALU</Link>
          <span>Quản trị</span>
          <button type="button" className="nut-bieu-tuong qt-nut-dong" aria-label="Đóng menu" onClick={() => setMoMenu(false)}>
            <Dong />
          </button>
        </div>
        <nav className="qt-menu">
          {nhom.map((n) => (
            <div key={n.ten} className="qt-nhom">
              <p>{n.ten}</p>
              {n.muc.map(({ den, nhan, BieuTuong, dung, dem: khoa }) => (
                <NavLink key={den} to={den} end={dung}>
                  <BieuTuong co={20} />
                  <span>{nhan}</span>
                  {khoa && dem[khoa] > 0 && (
                    <em className="qt-so" title={`${dem[khoa]} việc đang chờ`}>{dem[khoa] > 99 ? '99+' : dem[khoa]}</em>
                  )}
                </NavLink>
              ))}
            </div>
          ))}
        </nav>
        <div className="qt-nguoi">
          <div className="qt-ten">
            <span className="qt-anh" aria-hidden="true">{chuCaiDau(phien.hoTen)}</span>
            <span><strong>{phien.hoTen}</strong><small>{TEN_VAI_TRO[phien.vaiTro]}</small></span>
          </div>
          <Link to="/tai-khoan"><NguoiDung co={20} /><span>Tài khoản</span></Link>
          <Link to="/"><CuaHang co={20} /><span>Về cửa hàng</span></Link>
          <button type="button" onClick={thoat}><DangXuat co={20} /><span>Đăng xuất</span></button>
        </div>
      </aside>
      <div className="qt-phu" aria-hidden="true" onClick={() => setMoMenu(false)} />

      <div className="qt-than">
        <header className="qt-dau">
          <button type="button" className="nut-bieu-tuong qt-nut-menu" aria-label="Mở menu"
            aria-controls="menu-quan-tri" aria-expanded={moMenu} onClick={() => setMoMenu(true)}>
            <DanhSach />
          </button>
          <span className="qt-vi-tri">
            <span className="qt-logo-nho">HALU</span>
            <span>Quản trị</span>
            {mucHienTai && <><span aria-hidden="true">/</span><strong>{mucHienTai.nhan}</strong></>}
          </span>
          <span className="qt-ngay">{homNay}</span>
          <Link to="/" className="nut-phu qt-xem-web"><CuaHang co={18} /><span>Xem cửa hàng</span></Link>
        </header>
        <main className="noi-dung">
          <Outlet />
        </main>
      </div>
    </div>
  )
}
