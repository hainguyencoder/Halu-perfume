// Tên hiển thị dùng chung cho đổi trả, hoàn tiền (lát 9)

export const HINH_THUC_DT = {
  DOI_HANG: { ten: 'Đổi hàng', moTa: 'Cửa hàng gửi sản phẩm khác cho bạn; giá trị hàng trả được trừ vào, chênh lệch bù khi nhận.' },
  HOAN_TIEN: { ten: 'Trả hàng, hoàn tiền', moTa: 'Cửa hàng chuyển khoản trả lại tiền vào tài khoản bạn cung cấp, sau khi nhận và kiểm tra hàng.' },
}

// Bước xử lý (backend BuocDoiTra); mau = lớp màu của nhãn
export const BUOC_DOI_TRA = {
  CHO_DUYET: { ten: 'Chờ duyệt', mau: 'cam', viec: 'NV bán hàng duyệt' },
  CHO_KIEM_TRA: { ten: 'Chờ nhận hàng', mau: 'cam', viec: 'Kho nhận, kiểm tra hàng' },
  CHO_HOAN_TAT: { ten: 'Chờ hoàn tất', mau: 'cam', viec: 'Hoàn tiền / tạo đơn đổi' },
  HOAN_TAT: { ten: 'Hoàn tất', mau: 'xanh' },
  TU_CHOI: { ten: 'Bị từ chối', mau: 'do' },
}

// Thứ tự các thẻ ở trang quản lý đổi trả
export const THE_BUOC_DOI_TRA = ['CHO_DUYET', 'CHO_KIEM_TRA', 'CHO_HOAN_TAT', 'HOAN_TAT', 'TU_CHOI']

// Các bước khách thấy ở trang chi tiết yêu cầu
export const TIEN_TRINH_DOI_TRA = [
  { ma: 'CHO_DUYET', ten: 'Gửi yêu cầu' },
  { ma: 'CHO_KIEM_TRA', ten: 'Được duyệt, gửi hàng về' },
  { ma: 'CHO_HOAN_TAT', ten: 'Cửa hàng đã nhận hàng' },
  { ma: 'HOAN_TAT', ten: 'Hoàn tất' },
]

// Lý do khách hay chọn
export const LY_DO_DOI_TRA = [
  'Chai bị vỡ / rò rỉ khi nhận',
  'Giao sai sản phẩm / sai dung tích',
  'Sản phẩm có dấu hiệu không chính hãng',
  'Mùi hương khác mô tả',
  'Thiếu hàng so với đơn',
  'Không còn nhu cầu', // (lát 9 nâng cấp 2026-11-24)
]

export const KET_QUA_KT = {
  NGUYEN_VEN: { ten: 'Nguyên vẹn', mau: 'xanh' },
  HONG: { ten: 'Có chai hỏng', mau: 'do' },
}

// (Lát 9 nâng cấp 2026-11-20) Gợi ý tên ngân hàng cho ô "Ngân hàng" ở form đổi trả hoàn tiền (khách vẫn gõ tự do được)
export const NGAN_HANG_PHO_BIEN = [
  'Vietcombank', 'VietinBank', 'BIDV', 'Agribank', 'Techcombank', 'MB Bank', 'ACB', 'VPBank', 'TPBank', 'Sacombank',
  'HDBank', 'VIB', 'SHB', 'MSB', 'OCB', 'SeABank', 'Eximbank', 'LPBank', 'Nam A Bank', 'Bac A Bank', 'Cake by VPBank',
  'Timo', 'MoMo (ví)', 'ZaloPay (ví)',
]
