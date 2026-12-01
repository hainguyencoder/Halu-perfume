import { useEffect, useRef, useState } from 'react'
import { Link, useNavigate, useSearchParams } from 'react-router-dom'
import axiosClient from '../../api/axiosClient.js'
import { docLoi } from '../../utils/loi.js'

// Lát 12 (S8): VNPay đưa khách về đây (Return URL) sau khi thanh toán.
// Tham số trên URL chỉ dùng để biết mã đơn và cổng báo gì; trạng thái tiền lấy từ backend (cập nhật qua IPN),
// rồi chuyển sang trang chi tiết đơn (bỏ tra cứu / hoàn tiền qua API VNPay 2026-12-02: API đó của môi trường sandbox luôn lỗi).
export default function KetQuaThanhToan() {
  const [thamSo] = useSearchParams()
  const navigate = useNavigate()
  const [loi, setLoi] = useState(null)
  const daGoi = useRef(false)

  // vnp_TxnRef = "<mã đơn>-<thời điểm>"
  const maThamChieu = thamSo.get('vnp_TxnRef') || ''
  const maDon = maThamChieu.split('-')[0]
  const congBaoThanhCong = thamSo.get('vnp_ResponseCode') === '00'

  useEffect(() => {
    if (!maDon || daGoi.current) return
    daGoi.current = true
    axiosClient.get(`/don-hang/${maDon}`)
      .then(({ data }) => navigate(`/don-hang/${maDon}`, {
        replace: true, state: { don: data, tuCong: { congBaoThanhCong } },
      }))
      .catch((err) => setLoi(docLoi(err).thongBao))
  }, [maDon, congBaoThanhCong, navigate])

  // UI-5: khối giữa trang (vòng xoay khi đang hỏi backend, thông báo khi lỗi)
  if (!maDon) {
    return (
      <div className="trang-trong kq-tt">
        <h1>Không đọc được kết quả thanh toán</h1>
        <p>Đơn của bạn vẫn được lưu, xem trạng thái thanh toán trong mục đơn hàng.</p>
        <Link to="/don-hang" className="nut nut-lon">Xem đơn hàng của tôi</Link>
      </div>
    )
  }
  if (loi) {
    return (
      <div className="trang-trong kq-tt">
        <h1>Chưa kiểm tra được thanh toán</h1>
        <p className="thong-bao loi">{loi}</p>
        <Link to={`/don-hang/${maDon}`} className="nut nut-lon">Xem đơn {maDon}</Link>
      </div>
    )
  }
  return (
    <div className="trang-trong kq-tt" role="status">
      <span className="vong-xoay" aria-hidden="true" />
      <h1>Đang kiểm tra kết quả thanh toán</h1>
      <p>Đơn <strong>{maDon}</strong>. Vui lòng không đóng trang, việc này chỉ mất vài giây.</p>
    </div>
  )
}
