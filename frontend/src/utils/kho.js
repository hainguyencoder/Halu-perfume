// Tên hiển thị dùng chung cho chức năng Tồn kho (lát 3)

export const TEN_LOAI_PHIEU = {
  NHAP_KHO: 'Nhập kho', // phiếu nhập nhiều dòng theo chứng từ NCC (S19c), trang /quan-tri/kho/phieu-nhap/moi
  HANG_HONG: 'Hàng hỏng',
  KIEM_KE: 'Kiểm kê',
  CHIET: 'Chiết hàng', // lát 13: phiếu riêng (PhieuChiet), gửi tới /quan-tri/kho/phieu-chiet
}

// Loại biến động trong lịch sử kho; mau = lớp màu của nhãn
export const LOAI_BIEN_DONG = {
  NHAP: { ten: 'Nhập kho', mau: 'xanh' },
  GIU_HANG: { ten: 'Giữ cho đơn', mau: 'xam' },
  NHA_GIU: { ten: 'Nhả hàng giữ', mau: 'xam' },
  BAN: { ten: 'Xuất bán', mau: 'xam' },
  NHAP_TRA: { ten: 'Nhập hàng trả', mau: 'xanh' },
  HONG: { ten: 'Hàng hỏng', mau: 'do' },
  DIEU_CHINH: { ten: 'Điều chỉnh kiểm kê', mau: 'cam' },
  XUAT_CHIET: { ten: 'Mở chai chiết', mau: 'xam' }, // lát 13: không tính là bán, không tính là hỏng
  NHAP_CHIET: { ten: 'Nhập hàng chiết', mau: 'xanh' },
}

export const TINH_TRANG_TON = {
  CON_HANG: { ten: 'Còn hàng', mau: 'xanh' },
  SAP_HET: { ten: 'Sắp hết', mau: 'cam' },
  HET_HANG: { ten: 'Hết hàng', mau: 'do' },
  NGUNG_BAN: { ten: 'Ngừng bán', mau: 'xam' },
}

// Bộ lọc tình trạng trên trang tồn kho (giá trị gửi lên backend)
export const LOC_TINH_TRANG = {
  DANG_BAN: 'Đang bán',
  SAP_HET: 'Cần nhập thêm (sắp hết + hết)',
  HET_HANG: 'Hết hàng',
  NGUNG_BAN: 'Ngừng bán',
}

// Mã phiếu trong lịch sử kho: PN… = phiếu nhập (có trang chi tiết), CH… = phiếu chiết (lọc lịch sử)
export const laPhieuNhap = (maPhieu) => !!maPhieu && maPhieu.startsWith('PN')

// "2026-11-08T14:05:09.123" -> "14:05 08/11/2026"
export function dinhDangThoiGian(chuoi) {
  if (!chuoi) return '—'
  const d = new Date(chuoi)
  if (Number.isNaN(d.getTime())) return chuoi
  return d.toLocaleString('vi-VN', { hour: '2-digit', minute: '2-digit', day: '2-digit', month: '2-digit', year: 'numeric' })
}

// +5 / -3 / 0
export function soCoDau(n) {
  return n > 0 ? `+${n}` : String(n)
}
