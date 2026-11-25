// Tên hiển thị và định dạng dùng chung cho sản phẩm

export const TEN_NONG_DO = {
  EDC: 'Eau de Cologne (EDC)',
  EDT: 'Eau de Toilette (EDT)',
  EDP: 'Eau de Parfum (EDP)',
  PARFUM: 'Parfum',
}

export const TEN_GIOI_TINH = {
  NAM: 'Nam',
  NU: 'Nữ',
  UNISEX: 'Unisex',
}

export const TEN_SAP_XEP = {
  MOI_NHAT: 'Mới nhất',
  GIA_TANG: 'Giá tăng dần',
  GIA_GIAM: 'Giá giảm dần',
  TEN: 'Tên A–Z',
  DANH_GIA: 'Đánh giá cao',
  BAN_CHAY: 'Bán chạy',
}

const dinhDang = new Intl.NumberFormat('vi-VN')

// 3500000 -> "3.500.000 ₫"
export function dinhDangTien(soTien) {
  if (soTien === null || soTien === undefined) return '—'
  return `${dinhDang.format(soTien)} ₫` // khoảng trắng không ngắt: "₫" không bị rơi xuống dòng
}
