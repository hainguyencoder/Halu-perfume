import { useState } from 'react'
import { useLocation, useNavigate } from 'react-router-dom'
import { useAuth } from '../store/AuthContext.jsx'
import { useYeuThich } from '../store/YeuThichContext.jsx'
import { useThongBaoNhanh } from '../store/ThongBaoNhanhContext.jsx'
import { TraiTim } from './BieuTuong.jsx'
import { useHopThoai } from '../store/HopThoaiContext.jsx'

// Nút trái tim (sơ đồ S5). Chưa đăng nhập thì chuyển sang trang đăng nhập, xong quay lại trang đang xem.
// coChu = hiện thêm chữ "Yêu thích" / "Đã thích" (dùng ở trang chi tiết).
export default function NutYeuThich({ sanPhamId, coChu = false, className = '' }) {
  const { thongBao } = useHopThoai()
  const { phien } = useAuth()
  const { daThich, doi } = useYeuThich()
  const { bao } = useThongBaoNhanh()
  const navigate = useNavigate()
  const location = useLocation()
  const [dangGui, setDangGui] = useState(false)
  const thich = daThich(sanPhamId)

  const bam = async (e) => {
    e.preventDefault()
    e.stopPropagation()
    if (!phien) {
      navigate('/dang-nhap', { state: { tu: location.pathname + location.search } })
      return
    }
    setDangGui(true)
    try {
      const thichMoi = await doi(sanPhamId)
      bao(thichMoi ? 'Đã thêm vào danh sách yêu thích.' : 'Đã bỏ khỏi danh sách yêu thích.',
        thichMoi ? { lienKet: { den: '/yeu-thich', nhan: 'Xem →' } } : undefined)
    } catch (err) {
      thongBao({ tieuDe: 'Chưa cập nhật được yêu thích', noiDung: err.message })
    } finally {
      setDangGui(false)
    }
  }

  const nhan = thich ? 'Bỏ khỏi danh sách yêu thích' : 'Thêm vào danh sách yêu thích'
  return (
    <button type="button" className={`nut-yeu-thich ${thich ? 'da-thich' : ''} ${className}`}
      onClick={bam} disabled={dangGui} aria-pressed={thich} aria-label={nhan} title={nhan}>
      <TraiTim co={coChu ? 20 : 18} dac={thich} />
      {coChu && <span>{thich ? 'Đã thích' : 'Yêu thích'}</span>}
    </button>
  )
}
