import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import axiosClient from '../api/axiosClient.js'
import NutYeuThich from './NutYeuThich.jsx'
import { SoSao } from './SoSao.jsx'
import { useAuth } from '../store/AuthContext.jsx'
import { useGioHang } from '../store/GioHangContext.jsx'
import { useThongBaoNhanh } from '../store/ThongBaoNhanhContext.jsx'
import { dinhDangTien } from '../utils/sanPham.js'
import { docLoi } from '../utils/loi.js'

// Một ô sản phẩm trong lưới (kiểu thẻ Figma): ảnh dọc, tên, sao + số đánh giá, giá "từ …" kèm nồng độ,
// nhãn hết hàng / khuyến mãi, trái tim yêu thích.
// Trái tim và nút "Thêm vào giỏ" nằm ngoài thẻ <a> (nút không được lồng trong liên kết) và đè lên ảnh.
// (UI-M nâng cấp 2026-11-24) Rê chuột: nút "Thêm vào giỏ" trượt lên đáy ảnh. Sản phẩm có 1 dung tích và đã đăng nhập
// → thêm thẳng 1 cái (API giỏ đang có); nhiều dung tích / chưa đăng nhập → mở trang chi tiết như bấm thẻ.
export default function TheSanPham({ sanPham: sp }) {
  const { phien } = useAuth()
  const { them } = useGioHang()
  const { bao } = useThongBaoNhanh()
  const navigate = useNavigate()
  const [dangThem, setDangThem] = useState(false)
  const duongDan = `/san-pham/${sp.slug}`

  const themNhanh = async () => {
    if (!phien || sp.soBienThe !== 1) {
      navigate(duongDan)
      return
    }
    setDangThem(true)
    try {
      // Thẻ tóm tắt không có mã dung tích: hỏi trang chi tiết (API đang có) để lấy dung tích duy nhất
      const { data } = await axiosClient.get(`/san-pham/${encodeURIComponent(sp.slug)}`)
      const bt = data.bienThe.find((b) => b.conHang)
      if (!bt) throw new Error('Sản phẩm vừa hết hàng')
      await them(bt.id, 1)
      bao(`Đã thêm ${sp.ten} vào giỏ hàng.`, { lienKet: { den: '/gio-hang', nhan: 'Xem giỏ →' } })
    } catch (err) {
      bao(err instanceof Error && !err.response ? err.message : docLoi(err).thongBao, { loai: 'loi' })
    } finally {
      setDangThem(false)
    }
  }

  return (
    <div className="o-san-pham">
      <Link to={duongDan} className="the-san-pham">
        <div className="anh-the">
          {sp.anhChinh ? <img src={sp.anhChinh} alt={sp.ten} loading="lazy" /> : <span>Chưa có ảnh</span>}
          {!sp.conHang && <em className="nhan-tren-anh">Hết hàng</em>}
          {sp.conHang && sp.giaGoc && <em className="nhan-tren-anh khuyen-mai">Khuyến mãi</em>}
        </div>
        <div className="chu-the">
          <small className="thuong-hieu">{sp.thuongHieu}</small>
          <strong className="ten-san-pham">{sp.ten}</strong>
          {sp.soDanhGia > 0 && (
            <span className="dong-sao"><SoSao diem={sp.diemTrungBinh} nho /> <small>({sp.soDanhGia})</small></span>
          )}
          <span className="gia">
            <span>
              {sp.soBienThe > 1 && <small>từ </small>}
              {dinhDangTien(sp.giaThapNhat)}
            </span>
            {sp.giaGoc && <s>{dinhDangTien(sp.giaGoc)}</s>}
            {sp.nongDo && <span className="phu">{sp.nongDo === 'PARFUM' ? 'Parfum' : sp.nongDo}</span>}
          </span>
        </div>
      </Link>
      {sp.conHang && (
        <div className="lop-anh-the">
          <button type="button" className="nut-them-nhanh" onClick={themNhanh} disabled={dangThem}
            title={phien && sp.soBienThe === 1 ? 'Thêm 1 chai vào giỏ' : 'Chọn dung tích ở trang sản phẩm'}>
            {dangThem ? 'Đang thêm…' : 'Thêm vào giỏ'}
          </button>
        </div>
      )}
      <NutYeuThich sanPhamId={sp.id} className="tren-anh" />
    </div>
  )
}
