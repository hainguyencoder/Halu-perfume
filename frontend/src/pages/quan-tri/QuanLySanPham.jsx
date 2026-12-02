import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import axiosClient from '../../api/axiosClient.js'
import PhanTrang from '../../components/PhanTrang.jsx'
import { dinhDangTien } from '../../utils/sanPham.js'
import { docLoi } from '../../utils/loi.js'
import { useHopThoai } from '../../store/HopThoaiContext.jsx'

// Danh sách sản phẩm cho chủ cửa hàng: tìm, lọc đang bán / đang ẩn, ẩn / hiện, xóa (sơ đồ 2.4)
export default function QuanLySanPham() {
  const { xacNhan } = useHopThoai()
  const [tuKhoa, setTuKhoa] = useState('')
  const [dieuKien, setDieuKien] = useState({ tuKhoa: '', dangBan: '', trang: 0 })
  const [ketQua, setKetQua] = useState(null)
  const [loi, setLoi] = useState(null)
  const [thongBao, setThongBao] = useState(null)

  const tai = () => {
    const params = { trang: dieuKien.trang, kichThuoc: 20 }
    if (dieuKien.tuKhoa) params.tuKhoa = dieuKien.tuKhoa
    if (dieuKien.dangBan) params.dangBan = dieuKien.dangBan
    return axiosClient.get('/quan-tri/san-pham', { params })
      .then(({ data }) => setKetQua(data))
      .catch((err) => setLoi(docLoi(err).thongBao))
  }

  // eslint-disable-next-line react-hooks/exhaustive-deps
  useEffect(() => { tai() }, [dieuKien])

  const doiTrangThai = async (sp) => {
    setLoi(null)
    setThongBao(null)
    try {
      await axiosClient.patch(`/quan-tri/san-pham/${sp.id}/trang-thai`, { dangBan: !sp.dangBan })
      setThongBao(sp.dangBan ? `Đã ẩn "${sp.ten}"` : `Đã hiện "${sp.ten}" trên trang bán`)
      tai()
    } catch (err) {
      setLoi(docLoi(err).thongBao)
    }
  }

  const xoa = async (sp) => {
    if (!(await xacNhan({ tieuDe: 'Xóa sản phẩm?', noiDung: `"${sp.ten}" sẽ bị xóa. Sản phẩm đã có đơn hàng hoặc đã nhập kho sẽ chỉ bị ẩn.`, nutDongY: 'Xóa', nguyHiem: true }))) return
    setLoi(null)
    setThongBao(null)
    try {
      const { data } = await axiosClient.delete(`/quan-tri/san-pham/${sp.id}`)
      setThongBao(data.thongBao)
      tai()
    } catch (err) {
      setLoi(docLoi(err).thongBao)
    }
  }

  return (
    <div className="trang-quan-tri">
      <div className="tieu-de-trang">
        <h1>Sản phẩm</h1>
        <Link to="/quan-tri/san-pham/moi" className="nut">+ Thêm sản phẩm</Link>
      </div>
      {thongBao && <p className="thong-bao thanh-cong">{thongBao}</p>}
      {loi && <p className="thong-bao loi">{loi}</p>}

      <form className="bo-loc" role="search"
        onSubmit={(e) => { e.preventDefault(); setDieuKien({ ...dieuKien, tuKhoa: tuKhoa.trim(), trang: 0 }) }}>
        <input type="search" placeholder="Tên sản phẩm, thương hiệu…" value={tuKhoa}
          onChange={(e) => setTuKhoa(e.target.value)} aria-label="Từ khóa" />
        <select value={dieuKien.dangBan} aria-label="Trạng thái"
          onChange={(e) => setDieuKien({ ...dieuKien, dangBan: e.target.value, trang: 0 })}>
          <option value="">Tất cả trạng thái</option>
          <option value="true">Đang bán</option>
          <option value="false">Đang ẩn</option>
        </select>
        <button type="submit">Tìm</button>
      </form>

      {!ketQua ? <p>Đang tải…</p> : (
        <>
          <p>{ketQua.tongSo} sản phẩm</p>
          <div className="bang-cuon">
            <table className="bang">
              <thead>
                <tr>
                  <th>Ảnh</th><th>Tên</th><th>Thương hiệu</th><th>Danh mục</th>
                  <th>Giá từ</th><th>Biến thể</th><th>Trạng thái</th><th></th>
                </tr>
              </thead>
              <tbody>
                {ketQua.noiDung.length === 0 && <tr><td colSpan={8} className="trong">Không có sản phẩm</td></tr>}
                {ketQua.noiDung.map((sp) => (
                  <tr key={sp.id} className={sp.dangBan ? '' : 'mo'}>
                    <td>{sp.anhChinh ? <img className="anh-bang" src={sp.anhChinh} alt="" /> : '—'}</td>
                    <td><Link to={`/quan-tri/san-pham/${sp.id}`}>{sp.ten}</Link></td>
                    <td>{sp.thuongHieu}</td>
                    <td>{sp.danhMuc}</td>
                    <td>{dinhDangTien(sp.giaThapNhat)}</td>
                    <td>{sp.soBienThe}</td>
                    <td>
                      {sp.dangBan ? <span className="nhan xanh">Đang bán</span> : <span className="nhan xam">Đang ẩn</span>}
                      {sp.dangBan && !sp.conHang && <span className="nhan cam">Hết hàng</span>}
                    </td>
                    <td className="nhom-nut">
                      <Link to={`/quan-tri/san-pham/${sp.id}`} className="nut-phu">Sửa</Link>
                      <button type="button" className="nut-phu" onClick={() => doiTrangThai(sp)}>
                        {sp.dangBan ? 'Ẩn' : 'Hiện'}
                      </button>
                      <button type="button" className="nut-phu nut-nguy-hiem" onClick={() => xoa(sp)}>Xóa</button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <PhanTrang trang={ketQua.trang} tongTrang={ketQua.tongTrang}
            doiTrang={(trang) => setDieuKien({ ...dieuKien, trang })} />
        </>
      )}
    </div>
  )
}
