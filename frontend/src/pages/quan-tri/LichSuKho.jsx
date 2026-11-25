import { useEffect, useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import axiosClient from '../../api/axiosClient.js'
import PhanTrang from '../../components/PhanTrang.jsx'
import { LOAI_BIEN_DONG, dinhDangThoiGian, laPhieuNhap, soCoDau } from '../../utils/kho.js'
import { docLoi } from '../../utils/loi.js'

// Lịch sử kho (BienDongKho): mọi lần tồn kho thay đổi, ai làm, lúc nào. Chỉ xem, không sửa / xóa.
// ?bienTheId=… để xem riêng một biến thể; ?maPhieu=… để xem các dòng của một phiếu chiết CH… (lát 13) / phiếu nhập PN….
export default function LichSuKho() {
  const [params, setParams] = useSearchParams()
  const dieuKien = {
    bienTheId: params.get('bienTheId') || '',
    loai: params.get('loai') || '',
    maPhieu: params.get('maPhieu') || '',
    tuNgay: params.get('tuNgay') || '',
    denNgay: params.get('denNgay') || '',
    trang: Number(params.get('trang')) || 0,
  }
  const [bienThe, setBienThe] = useState(null)
  const [ketQua, setKetQua] = useState(null)
  const [loi, setLoi] = useState(null)

  const doiDieuKien = (moi) => {
    const tron = { ...dieuKien, trang: 0, ...moi }
    const p = {}
    Object.entries(tron).forEach(([k, v]) => { if (v) p[k] = String(v) })
    setParams(p)
  }

  useEffect(() => {
    const p = { trang: dieuKien.trang, kichThuoc: 30 }
    ;['bienTheId', 'loai', 'maPhieu', 'tuNgay', 'denNgay'].forEach((k) => { if (dieuKien[k]) p[k] = dieuKien[k] })
    setLoi(null)
    axiosClient.get('/quan-tri/kho/lich-su', { params: p })
      .then(({ data }) => setKetQua(data))
      .catch((err) => setLoi(docLoi(err).thongBao))
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [params])

  useEffect(() => {
    if (!dieuKien.bienTheId) { setBienThe(null); return }
    axiosClient.get(`/quan-tri/kho/bien-the/${dieuKien.bienTheId}`)
      .then(({ data }) => setBienThe(data))
      .catch((err) => setLoi(docLoi(err).thongBao))
  }, [dieuKien.bienTheId])

  return (
    <div className="trang-quan-tri">
      <p className="duong-dan"><Link to="/quan-tri/kho">Tồn kho</Link> › Lịch sử kho</p>
      <div className="tieu-de-trang">
        <h1>Lịch sử kho</h1>
        <div className="nhom-nut">
          <Link to="/quan-tri/kho/phieu-nhap" className="nut-phu">Phiếu nhập</Link>
        </div>
      </div>

      {bienThe && (
        <p className="thong-bao loc-dang-ap">
          Đang xem: <strong>{bienThe.tenSanPham} {bienThe.dungTichMl}ml</strong> ({bienThe.sku}) · tồn thật {bienThe.tonThuc}
          {' '}· đang giữ {bienThe.dangGiu} · bán được {bienThe.conLai}{' '}
          <button type="button" className="nut-phu" onClick={() => doiDieuKien({ bienTheId: '' })}>Xem tất cả</button>
        </p>
      )}
      {dieuKien.maPhieu && (
        <p className="thong-bao loc-dang-ap">
          Đang xem {laPhieuNhap(dieuKien.maPhieu) ? 'phiếu nhập' : 'phiếu chiết'} <strong>{dieuKien.maPhieu}</strong>{' '}
          {laPhieuNhap(dieuKien.maPhieu) && (
            <><Link to={`/quan-tri/kho/phieu-nhap/${dieuKien.maPhieu}`}>Xem phiếu</Link>{' '}</>
          )}
          <button type="button" className="nut-phu" onClick={() => doiDieuKien({ maPhieu: '' })}>Xem tất cả</button>
        </p>
      )}
      {loi && <p className="thong-bao loi">{loi}</p>}

      <div className="bo-loc">
        <select value={dieuKien.loai} aria-label="Loại" onChange={(e) => doiDieuKien({ loai: e.target.value })}>
          <option value="">Tất cả loại</option>
          {Object.entries(LOAI_BIEN_DONG).map(([gt, { ten }]) => <option key={gt} value={gt}>{ten}</option>)}
        </select>
        <label className="o-ngay">Từ <input type="date" value={dieuKien.tuNgay}
          onChange={(e) => doiDieuKien({ tuNgay: e.target.value })} /></label>
        <label className="o-ngay">đến <input type="date" value={dieuKien.denNgay}
          onChange={(e) => doiDieuKien({ denNgay: e.target.value })} /></label>
      </div>

      {!ketQua ? (!loi && <p>Đang tải…</p>) : (
        <>
          <p>{ketQua.tongSo} lần thay đổi</p>
          <div className="bang-cuon">
            <table className="bang">
              <thead>
                <tr>
                  <th>Thời gian</th><th>Biến thể</th><th>Loại</th>
                  <th className="so">Số lượng</th><th className="so">Tồn sau</th>
                  <th>Ghi chú</th><th>Người thực hiện</th>
                </tr>
              </thead>
              <tbody>
                {ketQua.noiDung.length === 0 && <tr><td colSpan={7} className="trong">Chưa có thay đổi nào</td></tr>}
                {ketQua.noiDung.map((d) => {
                  const loai = LOAI_BIEN_DONG[d.loai] || { ten: d.loai, mau: 'xam' }
                  return (
                    <tr key={d.id}>
                      <td className="khong-xuong-dong">{dinhDangThoiGian(d.thoiGian)}</td>
                      <td>
                        <Link to={`?bienTheId=${d.bienTheId}`}>{d.tenSanPham} {d.dungTichMl}ml</Link>
                        <small className="goi-y">{d.sku}</small>
                      </td>
                      <td>
                        <span className={`nhan ${loai.mau}`}>{loai.ten}</span>
                        {d.maPhieu && (
                          <small className="goi-y">
                            <Link to={laPhieuNhap(d.maPhieu) ? `/quan-tri/kho/phieu-nhap/${d.maPhieu}` : `?maPhieu=${d.maPhieu}`}>
                              {d.maPhieu}
                            </Link>
                          </small>
                        )}
                      </td>
                      <td className={`so ${d.soLuong < 0 ? 'giam' : 'tang'}`}>{soCoDau(d.soLuong)}</td>
                      <td className="so">{d.tonSau}</td>
                      <td>
                        {d.ghiChu || '—'}
                        {d.anh && <small><a href={d.anh} target="_blank" rel="noreferrer">Xem ảnh</a></small>}
                      </td>
                      <td>{d.nguoiThucHien}</td>
                    </tr>
                  )
                })}
              </tbody>
            </table>
          </div>
          <PhanTrang trang={ketQua.trang} tongTrang={ketQua.tongTrang}
            doiTrang={(trang) => doiDieuKien({ trang })} />
        </>
      )}
    </div>
  )
}
