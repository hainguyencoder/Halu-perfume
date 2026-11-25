// Lát 10: tên hiển thị cho đánh giá, bài viết, gợi ý mùi hương

export const LOAI_BAI_VIET = {
  TIN_TUC: { ten: 'Tin tức', mau: 'xanh' },
  CHINH_SACH: { ten: 'Chính sách', mau: 'cam' },
  FAQ: { ten: 'Hỏi đáp', mau: 'xam' },
  GIOI_THIEU: { ten: 'Giới thiệu', mau: 'xam' },
}

// Đánh giá hiện ngay khi khách gửi; cửa hàng chỉ ẩn khi vi phạm quy định nội dung
export const TINH_TRANG_DANH_GIA = {
  DANG_HIEN: { ten: 'Đang hiện', mau: 'xanh' },
  DA_AN: { ten: 'Đã ẩn', mau: 'xam' },
}

// Lý do được phép ẩn (khớp enum LyDoAnDanhGia). Không có lý do "đánh giá xấu".
export const LY_DO_AN_DANH_GIA = {
  XUC_PHAM: 'Xúc phạm, ngôn từ thô tục',
  THONG_TIN_CA_NHAN: 'Lộ thông tin cá nhân',
  QUANG_CAO_SPAM: 'Quảng cáo, spam',
  KHONG_LIEN_QUAN: 'Không liên quan đến sản phẩm',
}
export const tenLyDoAn = (lyDo) => LY_DO_AN_DANH_GIA[lyDo] || 'Ẩn trước khi có quy định lý do'

// Câu hỏi của trang Gợi ý mùi hương (khớp enum GoiYService.DipDung / MuiHuong ở backend)
export const DANH_CHO = [
  { giaTri: 'NAM', nhan: 'Nam' },
  { giaTri: 'NU', nhan: 'Nữ' },
  { giaTri: 'UNISEX', nhan: 'Unisex' },
  { giaTri: '', nhan: 'Không quan trọng' },
]

export const DIP_DUNG = [
  { giaTri: 'HANG_NGAY', nhan: 'Đi học, đi làm hằng ngày', moTa: 'Nhẹ nhàng, dễ chịu cho người xung quanh' },
  { giaTri: 'HEN_HO', nhan: 'Hẹn hò, gặp gỡ', moTa: 'Lưu hương lâu, cuốn hút khi đứng gần' },
  { giaTri: 'TIEC_TOI', nhan: 'Tiệc tối, sự kiện', moTa: 'Đậm, nổi bật, tỏa hương xa' },
  { giaTri: 'MUA_HE', nhan: 'Ngày nóng, vận động', moTa: 'Mát, sảng khoái, không ngột ngạt' },
]

export const MUI_HUONG = [
  { giaTri: 'HOA_CO', nhan: 'Hoa cỏ', moTa: 'hoa hồng, hoa nhài, diên vĩ' },
  { giaTri: 'GO', nhan: 'Gỗ', moTa: 'đàn hương, tuyết tùng, trầm hương' },
  { giaTri: 'CAM_CHANH', nhan: 'Cam chanh', moTa: 'cam bergamot, chanh vàng, bưởi' },
  { giaTri: 'TUOI_MAT', nhan: 'Tươi mát', moTa: 'hương biển, thảo mộc, bạc hà' },
  { giaTri: 'PHUONG_DONG', nhan: 'Phương Đông, ấm áp', moTa: 'hổ phách, xạ hương, gia vị' },
  { giaTri: 'NGOT_NGAO', nhan: 'Ngọt ngào', moTa: 'vani, caramel, trái cây' },
]

export const NGAN_SACH = [
  { giaTri: '', nhan: 'Không giới hạn' },
  { giaTri: '1000000', nhan: 'Tới 1 triệu' },
  { giaTri: '2000000', nhan: 'Tới 2 triệu' },
  { giaTri: '3500000', nhan: 'Tới 3,5 triệu' },
  { giaTri: '5000000', nhan: 'Tới 5 triệu' },
]

// Liên kết banner: trong web (/…) dùng <Link>, ngoài web (http…) mở tab mới
export const laLienKetNgoai = (lk) => /^https?:\/\//i.test(lk || '')
