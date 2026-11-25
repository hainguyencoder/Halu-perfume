import { useEffect, useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import axiosClient from '../../api/axiosClient.js'
import { DoiTra } from '../../components/BieuTuong.jsx'
import KhungTaiKhoan from '../../components/KhungTaiKhoan.jsx'
import PhanTrang from '../../components/PhanTrang.jsx'
import { dinhDangThoiGian } from '../../utils/kho.js'
import { BUOC_DOI_TRA, HINH_THUC_DT } from '../../utils/doiTra.js'
import { docLoi } from '../../utils/loi.js'
import { dinhDangTien } from '../../utils/sanPham.js'
import KhungCho from '../../components/KhungCho.jsx'

// Lát 9: danh sách yêu cầu đổi trả của khách, mới gửi trước. Gửi yêu cầu mới từ trang chi tiết đơn đã giao.
export default function DoiTraCuaToi() {
  const [params, setParams] = useSearchParams()
  const trang = Number(params.get('trang')) || 0
  const [ketQua, setKetQua] = useState(null)
  const [loi, setLoi] = useState(null)

  useEffect(() => {
    axiosClient.get('/doi-tra', { params: { trang, kichThuoc: 10 } })
      .then(({ data }) => { setKetQua(data); setLoi(null) })
      .catch((err) => setLoi(docLoi(err).thongBao))
  }, [trang])

  return (
    <KhungTaiKhoan tieuDe="Đổi trả của tôi" duongDan={[{ nhan: 'Đổi trả của tôi' }]}>
      {loi && <p className="thong-bao loi">{loi}</p>}
      <p className="tk-ghi-chu">Muốn đổi trả? Mở đơn đã nhận hàng trong <Link to="/don-hang?nhom=DA_GIAO">Đơn hàng của tôi</Link> và bấm "Yêu cầu đổi trả".</p>
      {!ketQua ? <KhungCho kieu="dong" /> : ketQua.noiDung.length === 0 ? (
        <div className="trang-trong">
          <span className="trang-trong-icon"><DoiTra co={40} /></span>
          <h2>Bạn chưa gửi yêu cầu đổi trả nào</h2>
        </div>
      ) : (
        <>
          <ul className="don-ds">
            {ketQua.noiDung.map((y) => {
              const b = BUOC_DOI_TRA[y.buoc]
              return (
                <li key={y.id} className="don-the">
                  <div className="don-the-dau">
                    <span>
                      <Link to={`/doi-tra/${y.id}`} className="don-ma">Yêu cầu #{y.id}</Link>
                      <small>{HINH_THUC_DT[y.hinhThuc].ten} · đơn {y.maDon} · gửi lúc {dinhDangThoiGian(y.ngayTao)}</small>
                    </span>
                    <span className={`nhan ${b.mau}`}>{b.ten}</span>
                  </div>
                  <p className="don-ly-do">{y.soSanPham} chai · {y.lyDo}</p>
                  <div className="don-the-chan">
                    <span className="goi-y">
                      {y.soTienHoan > 0 && <>Đã hoàn <strong>{dinhDangTien(y.soTienHoan)}</strong></>}
                      {y.maDonDoi && <>Đơn đổi <Link to={`/don-hang/${y.maDonDoi}`}>{y.maDonDoi}</Link></>}
                    </span>
                    <Link to={`/doi-tra/${y.id}`} className="nut-phu">Xem chi tiết</Link>
                  </div>
                </li>
              )
            })}
          </ul>
          <PhanTrang trang={ketQua.trang} tongTrang={ketQua.tongTrang} doiTrang={(t) => setParams(t ? { trang: String(t) } : {})} />
        </>
      )}
    </KhungTaiKhoan>
  )
}
