import { useEffect, useState } from 'react'
import { Link, useNavigate, useSearchParams } from 'react-router-dom'
import axiosClient from '../../api/axiosClient.js'
import PhanTrang from '../../components/PhanTrang.jsx'
import { dinhDangThoiGian } from '../../utils/kho.js'
import { BUOC_DOI_TRA, HINH_THUC_DT, THE_BUOC_DOI_TRA } from '../../utils/doiTra.js'
import { docLoi } from '../../utils/loi.js'
import { dinhDangTien } from '../../utils/sanPham.js'

// Lát 9 (UC20, sơ đồ S18): danh sách yêu cầu đổi trả theo bước – NV bán hàng duyệt, NV kho kiểm tra hàng về,
// NV bán hàng hoàn tiền / tạo đơn đổi. Bộ lọc trên URL (?buoc=CHO_DUYET) để Tổng quan dẫn thẳng tới.
export default function QuanLyDoiTra() {
  const navigate = useNavigate()
  const [params, setParams] = useSearchParams()
  const dieuKien = {
    buoc: params.get('buoc') || '',
    hinhThuc: params.get('hinhThuc') || '',
    tuKhoa: params.get('tuKhoa') || '',
    trang: Number(params.get('trang')) || 0,
  }
  const [tuKhoa, setTuKhoa] = useState(dieuKien.tuKhoa)
  const [ketQua, setKetQua] = useState(null)
  const [dem, setDem] = useState(null)
  const [loi, setLoi] = useState(null)

  const doi = (moi) => {
    const tron = { ...dieuKien, trang: 0, ...moi }
    const p = {}
    for (const k of ['buoc', 'hinhThuc', 'tuKhoa']) if (tron[k]) p[k] = tron[k]
    if (tron.trang) p.trang = String(tron.trang)
    setParams(p)
  }

  useEffect(() => {
    const p = { trang: dieuKien.trang, kichThuoc: 20 }
    for (const k of ['buoc', 'hinhThuc', 'tuKhoa']) if (dieuKien[k]) p[k] = dieuKien[k]
    axiosClient.get('/quan-tri/doi-tra', { params: p })
      .then(({ data }) => { setKetQua(data); setLoi(null) })
      .catch((err) => setLoi(docLoi(err).thongBao))
    axiosClient.get('/quan-tri/doi-tra/dem').then(({ data }) => setDem(data)).catch(() => {})
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [params])

  const tong = dem ? Object.values(dem).reduce((a, b) => a + b, 0) : null

  return (
    <div className="trang-quan-tri">
      <h1>Đổi trả</h1>
      {loi && <p className="thong-bao loi">{loi}</p>}

      <div className="the-trang-thai" role="tablist">
        <button type="button" role="tab" aria-selected={!dieuKien.buoc} className={!dieuKien.buoc ? 'dang-chon' : ''}
          onClick={() => doi({ buoc: '' })}>Tất cả{tong !== null && <span>{tong}</span>}</button>
        {THE_BUOC_DOI_TRA.map((b) => (
          <button key={b} type="button" role="tab" aria-selected={dieuKien.buoc === b}
            className={dieuKien.buoc === b ? 'dang-chon' : ''} onClick={() => doi({ buoc: b })}>
            {BUOC_DOI_TRA[b].ten}
            {dem && <span className={dem[b] > 0 && BUOC_DOI_TRA[b].viec ? 'can-xu-ly' : ''}>{dem[b]}</span>}
          </button>
        ))}
      </div>

      <form className="bo-loc" onSubmit={(e) => { e.preventDefault(); doi({ tuKhoa: tuKhoa.trim() }) }}>
        <input type="search" placeholder="Mã đơn, tên, SĐT người nhận" value={tuKhoa} onChange={(e) => setTuKhoa(e.target.value)} />
        <select value={dieuKien.hinhThuc} onChange={(e) => doi({ hinhThuc: e.target.value })} aria-label="Hình thức">
          <option value="">Đổi hàng và hoàn tiền</option>
          {Object.entries(HINH_THUC_DT).map(([k, v]) => <option key={k} value={k}>{v.ten}</option>)}
        </select>
        <button type="submit">Tìm</button>
      </form>

      {!ketQua ? <p>Đang tải…</p> : (
        <>
          <div className="bang-cuon">
            <table className="bang">
              <thead>
                <tr><th>Yêu cầu</th><th>Gửi lúc</th><th>Khách</th><th>Hình thức</th><th>Lý do</th><th className="so">Giá trị trả</th><th>Bước</th></tr>
              </thead>
              <tbody>
                {ketQua.noiDung.length === 0 && <tr><td colSpan={7} className="trong">Không có yêu cầu nào</td></tr>}
                {ketQua.noiDung.map((y) => {
                  const b = BUOC_DOI_TRA[y.buoc]
                  return (
                    <tr key={y.id} className="dong-bam" onClick={() => navigate(`/quan-tri/doi-tra/${y.id}`)}>
                      <td>
                        <Link to={`/quan-tri/doi-tra/${y.id}`} onClick={(e) => e.stopPropagation()}><strong>#{y.id}</strong></Link>
                        <small className="goi-y">đơn <code>{y.maDon}</code> · {y.soSanPham} chai</small>
                      </td>
                      <td className="khong-xuong-dong">{dinhDangThoiGian(y.ngayTao)}</td>
                      <td>{y.nguoiNhan}<small className="goi-y">{y.sdtNhan}</small></td>
                      <td>{HINH_THUC_DT[y.hinhThuc].ten}</td>
                      <td>{y.lyDo}</td>
                      <td className="so">
                        {dinhDangTien(y.giaTriHangTra)}
                        {y.soTienHoan > 0 && <small className="goi-y">đã hoàn {dinhDangTien(y.soTienHoan)}</small>}
                        {y.maDonDoi && <small className="goi-y">đơn đổi {y.maDonDoi}</small>}
                      </td>
                      <td><span className={`nhan ${b.mau}`}>{b.ten}</span>{b.viec && <small className="goi-y">{b.viec}</small>}</td>
                    </tr>
                  )
                })}
              </tbody>
            </table>
          </div>
          <PhanTrang trang={ketQua.trang} tongTrang={ketQua.tongTrang} doiTrang={(t) => doi({ trang: t })} />
        </>
      )}
    </div>
  )
}
