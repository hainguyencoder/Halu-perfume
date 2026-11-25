import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import axiosClient from '../../api/axiosClient.js'
import { TraiTim } from '../../components/BieuTuong.jsx'
import KhungTaiKhoan from '../../components/KhungTaiKhoan.jsx'
import TheSanPham from '../../components/TheSanPham.jsx'
import { useYeuThich } from '../../store/YeuThichContext.jsx'
import { docLoi } from '../../utils/loi.js'
import KhungCho from '../../components/KhungCho.jsx'

// Danh sách yêu thích (UC03, sơ đồ S5). Bỏ thích ở trái tim thì sản phẩm biến khỏi danh sách ngay.
export default function YeuThich() {
  const { daThich } = useYeuThich()
  const [ds, setDs] = useState(null)
  const [loi, setLoi] = useState(null)

  useEffect(() => {
    let huy = false
    axiosClient.get('/yeu-thich')
      .then(({ data }) => { if (!huy) setDs(data) })
      .catch((err) => { if (!huy) setLoi(docLoi(err).thongBao) })
    return () => { huy = true }
  }, [])

  if (loi) return <KhungTaiKhoan tieuDe="Yêu thích"><p className="thong-bao loi">{loi}</p></KhungTaiKhoan>
  if (!ds) return <KhungTaiKhoan tieuDe="Yêu thích"><KhungCho kieu="the" soLuong={4} /></KhungTaiKhoan>

  const conThich = ds.filter((yt) => daThich(yt.sanPham.id))

  return (
    <KhungTaiKhoan tieuDe="Yêu thích"
      thaoTac={conThich.length > 0 && <span className="tk-dem">{conThich.length} sản phẩm</span>}>
      {conThich.length === 0 ? (
        <div className="trang-trong">
          <span className="trang-trong-icon"><TraiTim co={40} /></span>
          <h2>Chưa có sản phẩm yêu thích</h2>
          <p>Bấm biểu tượng trái tim trên sản phẩm để lưu lại, xem và mua sau.</p>
          <Link to="/san-pham" className="nut nut-lon">Xem sản phẩm</Link>
        </div>
      ) : (
        <div className="luoi-san-pham tk-luoi-sp">
          {conThich.map((yt) => <TheSanPham key={yt.sanPham.id} sanPham={yt.sanPham} />)}
        </div>
      )}
    </KhungTaiKhoan>
  )
}
