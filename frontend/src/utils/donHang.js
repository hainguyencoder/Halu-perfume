// Tên hiển thị dùng chung cho đơn hàng, thanh toán, mã giảm giá (lát 5)

// mau = lớp màu của nhãn (.nhan.xanh / .cam / .do / .xam)
export const TRANG_THAI_DON = {
  CHO_XAC_NHAN: { ten: 'Chờ xác nhận', mau: 'cam' },
  DA_XAC_NHAN: { ten: 'Đã xác nhận', mau: 'xanh' },
  DANG_DONG_GOI: { ten: 'Đang đóng gói', mau: 'xanh' },
  DANG_GIAO: { ten: 'Đang giao', mau: 'xanh' },
  DA_GIAO: { ten: 'Đã giao', mau: 'xanh' },
  HOAN_TAT: { ten: 'Hoàn tất', mau: 'xanh' },
  DA_HUY: { ten: 'Đã hủy', mau: 'do' },
}

export const TRANG_THAI_TT = {
  CHUA_THANH_TOAN: { ten: 'Chưa thanh toán', mau: 'cam' },
  DA_THANH_TOAN: { ten: 'Đã thanh toán', mau: 'xanh' },
  CHO_THU_HO: { ten: 'Shipper đã thu tiền', mau: 'xanh' },
  DA_DOI_SOAT: { ten: 'Đã đối soát', mau: 'xanh' },
  HOAN_TIEN: { ten: 'Đã hoàn tiền', mau: 'xam' },
}

export const PHUONG_THUC = {
  COD: { ten: 'Thanh toán khi nhận hàng (COD)', moTa: 'Trả tiền mặt cho shipper khi nhận hàng.' },
  CHUYEN_KHOAN: { ten: 'Chuyển khoản ngân hàng (QR)', moTa: 'Quét mã VietQR bằng app ngân hàng sau khi đặt.' },
  VNPAY: { ten: 'VNPay', moTa: 'Thẻ ATM / Internet Banking, thẻ quốc tế, QR ngân hàng qua cổng VNPay.', online: true },
  MOMO: { ten: 'Ví MoMo', moTa: 'Quét QR hoặc xác nhận trong app MoMo.', online: true },
}

// Lát 12: chuyển khách sang trang thanh toán của VNPay / MoMo (S8); lỗi thì ném để trang gọi hiện thông báo
export async function moTrangThanhToan(axiosClient, maDon) {
  const { data } = await axiosClient.post(`/don-hang/${maDon}/thanh-toan-online`)
  window.location.assign(data.payUrl)
}

export const LOAI_GIAM = {
  PHAN_TRAM: 'Giảm theo %',
  SO_TIEN: 'Giảm số tiền',
}

export const TINH_TRANG_MA = {
  CHUA_BAT_DAU: { ten: 'Chưa bắt đầu', mau: 'xam' },
  DANG_AP_DUNG: { ten: 'Đang áp dụng', mau: 'xanh' },
  HET_LUOT: { ten: 'Hết lượt', mau: 'cam' },
  HET_HAN: { ten: 'Hết hạn', mau: 'do' },
}

// ----- Lát 6: xử lý đơn, giao vận -----

export const KENH_BAN = {
  WEBSITE: 'Website',
  CUA_HANG: 'Tại cửa hàng',
  ZALO: 'Zalo',
  FACEBOOK: 'Facebook',
}

export const TRANG_THAI_VD = {
  CHO_LAY: { ten: 'Chờ shipper lấy', mau: 'cam' },
  DANG_GIAO: { ten: 'Đang giao', mau: 'xanh' },
  DA_GIAO: { ten: 'Đã giao', mau: 'xanh' },
  HOAN_VE: { ten: 'Hoàn về', mau: 'do' },
}

// Thứ tự các thẻ trạng thái trên trang xử lý đơn
export const THE_TRANG_THAI = ['CHO_XAC_NHAN', 'DA_XAC_NHAN', 'DANG_DONG_GOI', 'DANG_GIAO', 'DA_GIAO', 'HOAN_TAT', 'DA_HUY']

// Đơn khách lấy tại quầy ghi địa chỉ này (backend DatHangService.NHAN_TAI_QUAY)
export const NHAN_TAI_QUAY = 'Nhận tại cửa hàng'

// ----- Lát 7: đơn hàng của tôi, đối soát -----

// Thẻ ở trang "Đơn hàng của tôi" (backend DonHangService.NhomDonKhach)
export const NHOM_DON_KHACH = [
  { ma: 'CHO_XAC_NHAN', ten: 'Chờ xác nhận' },
  { ma: 'DANG_XU_LY', ten: 'Đang chuẩn bị' },
  { ma: 'DANG_GIAO', ten: 'Đang giao' },
  { ma: 'DA_GIAO', ten: 'Đã giao' },
  { ma: 'DA_HUY', ten: 'Đã hủy' },
]

// Các bước đơn đi qua (thanh tiến trình ở trang đơn của khách)
export const BUOC_DON = [
  { ma: 'CHO_XAC_NHAN', ten: 'Đặt hàng' },
  { ma: 'DA_XAC_NHAN', ten: 'Đã xác nhận' },
  { ma: 'DANG_DONG_GOI', ten: 'Đóng gói' },
  { ma: 'DANG_GIAO', ten: 'Đang giao' },
  { ma: 'DA_GIAO', ten: 'Đã nhận hàng' },
]

// Lý do khách hay chọn khi tự hủy đơn
export const LY_DO_KHACH_HUY = [
  'Muốn đổi sản phẩm / dung tích',
  'Muốn đổi địa chỉ giao hàng',
  'Muốn đổi cách thanh toán',
  'Tìm được giá tốt hơn',
  'Không còn nhu cầu',
]

// COD không có vận đơn = tiền mặt thu tại quầy (backend DoiSoatService.TAI_QUAY)
export const TAI_QUAY = 'TAI_QUAY'
export const tenDonViThu = (donVi) => (!donVi || donVi === TAI_QUAY ? 'Tiền mặt tại quầy' : donVi)

// "2026-11-08" -> "08/11/2026"
export function dinhDangNgay(chuoi) {
  if (!chuoi) return '—'
  const [n, t, d] = chuoi.split('-')
  return d ? `${d}/${t}/${n}` : chuoi
}

// Số giây còn lại tới một thời điểm (âm = đã qua)
export function giayConLai(chuoi, bayGio = Date.now()) {
  return Math.floor((new Date(chuoi).getTime() - bayGio) / 1000)
}

// 754 -> "12:34"
export function dinhDangDemNguoc(giay) {
  if (giay <= 0) return '00:00'
  const p = Math.floor(giay / 60)
  const g = giay % 60
  return `${String(p).padStart(2, '0')}:${String(g).padStart(2, '0')}`
}
