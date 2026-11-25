// Đọc lỗi backend trả về dạng { thongBao, chiTiet: { tenTruong: 'lỗi' } }
export function docLoi(err) {
  const data = err?.response?.data
  if (data?.thongBao) return { thongBao: data.thongBao, chiTiet: data.chiTiet || {} }
  if (!err?.response) return { thongBao: 'Không kết nối được máy chủ', chiTiet: {} }
  return { thongBao: 'Đã có lỗi xảy ra, vui lòng thử lại', chiTiet: {} }
}
