// Biểu tượng nét mảnh dùng chung (cùng kiểu bộ Phosphor trong Figma): kích thước theo cỡ chữ, màu theo `color`.
function Khung({ co = 24, children, ...props }) {
  return (
    <svg width={co} height={co} viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.5"
      strokeLinecap="round" strokeLinejoin="round" aria-hidden="true" focusable="false" {...props}>
      {children}
    </svg>
  )
}

export const TimKiem = (p) => (
  <Khung {...p}><circle cx="10.5" cy="10.5" r="7" /><path d="M15.5 15.5 21 21" /></Khung>
)

export const NguoiDung = (p) => (
  <Khung {...p}><circle cx="12" cy="8" r="5" /><path d="M3 21c1.8-3.4 5.1-5.3 9-5.3s7.2 1.9 9 5.3" /></Khung>
)

export const TraiTim = ({ dac, ...p }) => (
  <Khung {...p} fill={dac ? 'currentColor' : 'none'}>
    <path d="M12 20.5S2.5 15 2.5 8.6A4.6 4.6 0 0 1 7.1 4c2 0 3.7 1.1 4.9 2.9C13.2 5.1 14.9 4 16.9 4a4.6 4.6 0 0 1 4.6 4.6C21.5 15 12 20.5 12 20.5Z" />
  </Khung>
)

export const TuiXach = (p) => (
  <Khung {...p}>
    <path d="M3.6 7h16.8l-1.3 12.2a1 1 0 0 1-1 .8H5.9a1 1 0 0 1-1-.8Z" /><path d="M8.5 10V6.5a3.5 3.5 0 0 1 7 0V10" />
  </Khung>
)

export const MuiTenXuong = (p) => <Khung {...p}><path d="m5 9 7 7 7-7" /></Khung>
export const MuiTenTrai = (p) => <Khung {...p}><path d="m15 4-8 8 8 8" /></Khung>
export const MuiTenPhai = (p) => <Khung {...p}><path d="m9 4 8 8-8 8" /></Khung>
export const DanhSach = (p) => <Khung {...p}><path d="M3 6h18M3 12h18M3 18h18" /></Khung>
export const Dong = (p) => <Khung {...p}><path d="M5 5l14 14M19 5 5 19" /></Khung>

// Ngôi sao đặc (đánh giá); viền / đặc do CSS quyết định qua fill và stroke
export const Sao = (p) => (
  <Khung strokeWidth="1.3" {...p}>
    <path d="m12 2.8 2.8 5.9 6.4.8-4.7 4.4 1.2 6.4L12 17.2l-5.7 3.1 1.2-6.4-4.7-4.4 6.4-.8Z" />
  </Khung>
)

// UI-4: chia sẻ bài viết
export const Facebook = (p) => (
  <Khung {...p}>
    <circle cx="12" cy="12" r="9.5" />
    <path d="M15 8h-1.5A2.5 2.5 0 0 0 11 10.5V21M8.5 13h6" />
  </Khung>
)
export const LienKet = (p) => (
  <Khung {...p}>
    <path d="M10 14a4.5 4.5 0 0 0 6.4 0l3.2-3.2a4.5 4.5 0 0 0-6.4-6.4L11.6 6" />
    <path d="M14 10a4.5 4.5 0 0 0-6.4 0l-3.2 3.2a4.5 4.5 0 0 0 6.4 6.4l1.6-1.6" />
  </Khung>
)

// UI-5: tài khoản, giỏ hàng, đơn hàng
export const GoiHang = (p) => (
  <Khung {...p}>
    <path d="M12 2.8 20.5 7.4v9.2L12 21.2l-8.5-4.6V7.4Z" /><path d="M3.5 7.4 12 12l8.5-4.6M12 12v9.2M7.8 5.1l8.4 4.6" />
  </Khung>
)
export const DoiTra = (p) => (
  <Khung {...p}><path d="M4 9h13.5l-3.5-3.5M20 15H6.5l3.5 3.5" /></Khung>
)
export const GhimBanDo = (p) => (
  <Khung {...p}><path d="M12 21s-7-6.2-7-11.5a7 7 0 0 1 14 0C19 14.8 12 21 12 21Z" /><circle cx="12" cy="9.5" r="2.5" /></Khung>
)
export const DangXuat = (p) => (
  <Khung {...p}><path d="M14 4H6a1 1 0 0 0-1 1v14a1 1 0 0 0 1 1h8M10.5 12H21M17.5 8.5 21 12l-3.5 3.5" /></Khung>
)
export const DauTich = (p) => <Khung {...p}><path d="m5 12.5 4.5 4.5L19 7.5" /></Khung>
export const ThungRac = (p) => (
  <Khung {...p}><path d="M4 6.5h16M9.5 6.5V4.5h5v2M6.5 6.5l.9 13a1 1 0 0 0 1 .9h7.2a1 1 0 0 0 1-.9l.9-13M10 10.5v6M14 10.5v6" /></Khung>
)
export const KhoaSo = (p) => (
  <Khung {...p}><rect x="4.5" y="10.5" width="15" height="10" rx="1.5" /><path d="M8 10.5V7.5a4 4 0 0 1 8 0v3" /></Khung>
)

// UI-6: menu quản trị
export const LuoiO = (p) => (
  <Khung {...p}><rect x="3.5" y="3.5" width="7" height="7" rx="1.5" /><rect x="13.5" y="3.5" width="7" height="7" rx="1.5" /><rect x="3.5" y="13.5" width="7" height="7" rx="1.5" /><rect x="13.5" y="13.5" width="7" height="7" rx="1.5" /></Khung>
)
export const HoaDon = (p) => (
  <Khung {...p}><path d="M6 3h12v18l-3-2-3 2-3-2-3 2Z" /><path d="M9 8h6M9 12h6M9 16h3" /></Khung>
)
export const TienMat = (p) => (
  <Khung {...p}><rect x="2.5" y="6" width="19" height="12" rx="1.5" /><circle cx="12" cy="12" r="2.5" /><path d="M6 9.5v5M18 9.5v5" /></Khung>
)
export const ChaiNuocHoa = (p) => (
  <Khung {...p}><path d="M10 2.5h4v3h-4zM9 5.5h6" /><rect x="5.5" y="8" width="13" height="13.5" rx="3" /><path d="M9 14.5h6" /></Khung>
)
export const ThuMuc = (p) => (
  <Khung {...p}><path d="M3.5 6.5a1 1 0 0 1 1-1h4.6l2 2h8.4a1 1 0 0 1 1 1v9.5a1 1 0 0 1-1 1h-15a1 1 0 0 1-1-1Z" /></Khung>
)
export const NhanHieu = (p) => (
  <Khung {...p}><path d="M3.5 12.6V4.5a1 1 0 0 1 1-1h8.1l8 8a1 1 0 0 1 0 1.4l-7.7 7.7a1 1 0 0 1-1.4 0Z" /><circle cx="8.5" cy="8.5" r="1.5" /></Khung>
)
export const NhaKho = (p) => (
  <Khung {...p}><path d="M3 9.5 12 4l9 5.5V20.5H3Z" /><path d="M7 20.5v-7h10v7M7 16.5h10" /></Khung>
)
export const VeGiamGia = (p) => (
  <Khung {...p}><path d="M3.5 7a1 1 0 0 1 1-1h15a1 1 0 0 1 1 1v3a2 2 0 0 0 0 4v3a1 1 0 0 1-1 1h-15a1 1 0 0 1-1-1v-3a2 2 0 0 0 0-4Z" /><path d="m9.5 14.5 5-5M9.75 9.75h.01M14.25 14.25h.01" /></Khung>
)
export const BinhLuan = (p) => (
  <Khung {...p}><path d="M4 5.5a1 1 0 0 1 1-1h14a1 1 0 0 1 1 1v10a1 1 0 0 1-1 1H9l-5 4Z" /><path d="m12 7.8.9 1.9 2 .3-1.5 1.4.4 2-1.8-1-1.8 1 .4-2-1.5-1.4 2-.3Z" /></Khung>
)
export const HinhAnh = (p) => (
  <Khung {...p}><rect x="3" y="4.5" width="18" height="15" rx="1.5" /><circle cx="8.5" cy="9.5" r="1.5" /><path d="m3.5 17 5-5 4 4 3-3 5 5" /></Khung>
)
export const TaiLieu = (p) => (
  <Khung {...p}><path d="M14 3H6.5a1 1 0 0 0-1 1v16a1 1 0 0 0 1 1h11a1 1 0 0 0 1-1V7.5Z" /><path d="M14 3v4.5h4.5M9 12.5h6M9 16.5h6" /></Khung>
)
export const NhomNguoi = (p) => (
  <Khung {...p}><circle cx="9" cy="8" r="3.5" /><path d="M2.5 20a6.5 6.5 0 0 1 13 0M16 4.8a3.5 3.5 0 0 1 0 6.4M18 14.2a6.5 6.5 0 0 1 3.5 5.8" /></Khung>
)
export const BieuDo = (p) => (
  <Khung {...p}><path d="M3.5 3.5v17h17" /><path d="M8 16.5v-5M12.5 16.5v-9M17 16.5v-7" /></Khung>
)
export const CuaHang = (p) => (
  <Khung {...p}><path d="M4 9.5V20.5h16V9.5M3 9.5 4.5 4h15L21 9.5a3 3 0 0 1-6 0 3 3 0 0 1-6 0 3 3 0 0 1-6 0Z" /><path d="M10 20.5v-5h4v5" /></Khung>
)

// UI-3 nâng cấp 2026-11-24: hồ sơ mùi hương (mùa, ngày / đêm, lưu hương, toả hương)
export const BongTuyet = (p) => (
  <Khung {...p}>
    <path d="M12 2.5v19M3.8 7.25l16.4 9.5M20.2 7.25 3.8 16.75" />
    <path d="m9.5 4 2.5 2 2.5-2M9.5 20l2.5-2 2.5 2M4.2 10.2l2.9-1 .6-3.1M19.8 13.8l-2.9 1-.6 3.1M19.8 10.2l-2.9-1-.6-3.1M4.2 13.8l2.9 1 .6 3.1" />
  </Khung>
)
export const ChoiNon = (p) => (
  <Khung {...p}>
    <path d="M12 21v-8" />
    <path d="M12 13C12 8 8.5 5 4 5c0 5 3.5 8 8 8Z" />
    <path d="M12 15c0-4.5 3.2-7.5 8-7.5 0 4.6-3.2 7.5-8 7.5Z" />
  </Khung>
)
export const CaiO = (p) => (
  <Khung {...p}>
    <path d="M2.5 12a9.5 9.5 0 0 1 19 0Z" />
    <path d="M12 2.5V12M12 12v6.5a2 2 0 0 1-4 0" />
  </Khung>
)
export const LaPhong = (p) => (
  <Khung {...p}>
    <path d="m12 2.5 1.8 3.7 3.2-1-.6 3.6 3.6 1.4-3 2.5 1.5 3.3-4-.5L12 19l-2.5-3.5-4 .5L7 12.7 4 10.2l3.6-1.4L7 5.2l3.2 1Z" />
    <path d="M12 12v9.5" />
  </Khung>
)
export const MatTroi = (p) => (
  <Khung {...p}>
    <circle cx="12" cy="12" r="4" />
    <path d="M12 2v2.5M12 19.5V22M2 12h2.5M19.5 12H22M4.9 4.9l1.8 1.8M17.3 17.3l1.8 1.8M4.9 19.1l1.8-1.8M17.3 6.7l1.8-1.8" />
  </Khung>
)
export const MatTrang = (p) => (
  <Khung {...p}><path d="M20 14.5A8.5 8.5 0 1 1 9.5 4a6.8 6.8 0 0 0 10.5 10.5Z" /></Khung>
)
export const DongHo = (p) => (
  <Khung {...p}><circle cx="12" cy="12" r="9" /><path d="M12 7v5l3.2 2" /></Khung>
)
// Toả hương: chai nước hoa đang xịt, các hạt sương toả ra (không dùng vòng sóng – trông giống wifi)
export const SongToa = (p) => (
  <Khung {...p}>
    <rect x="2" y="11.5" width="11" height="9.5" rx="2.5" />
    <path d="M5.5 11.5V9h4v2.5" />
    <rect x="5" y="5" width="5" height="4" rx="1" />
    <path d="M10 7h1.5" />
    <g fill="currentColor" stroke="none">
      <circle cx="15" cy="4.5" r="1.1" /><circle cx="15" cy="9.5" r="1.1" />
      <circle cx="18.5" cy="3" r="1.1" /><circle cx="18.5" cy="7" r="1.1" /><circle cx="18.5" cy="11" r="1.1" />
      <circle cx="22" cy="5" r="1.1" /><circle cx="22" cy="9" r="1.1" />
    </g>
  </Khung>
)
export const MoNgoai = (p) => (
  <Khung {...p}><path d="M14 4h6v6M20 4l-9 9M18 14v5a1 1 0 0 1-1 1H5a1 1 0 0 1-1-1V7a1 1 0 0 1 1-1h5" /></Khung>
)
