import { useEffect, useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import axiosClient from '../../api/axiosClient.js'
import PhanTrang from '../../components/PhanTrang.jsx'
import { dinhDangNgay } from '../../utils/donHang.js'
import { dinhDangThoiGian } from '../../utils/kho.js'
import { docLoi } from '../../utils/loi.js'

// Danh sách phiếu nhập kho (S19c): tìm theo mã phiếu / nhà cung cấp / số chứng từ, lọc theo ngày lập.
export default function DanhSachPhieuNhap() {
  const [params, setParams] = useSearchParams()
  const dieuKien = {
    tuKhoa: params.get('tuKhoa') || '',
    tuNgay: params.get('tuNgay') || '',
    denNgay: params.get('denNgay') || '',
    trang: Number(params.get('trang')) || 0,
  }
  const [tuKhoa, setTuKhoa] = useState(dieuKien.tuKhoa)
  const [ketQua, setKetQua] = useState(null)
  const [loi, setLoi] = useState(null)

  const doiDieuKien = (moi) => {
    const tron = { ...dieuKien, trang: 0, ...moi }
    const p = {}
    Object.entries(tron).forEach(([k, v]) => { if (v) p[k] = String(v) })
    setParams(p)
  }

  useEffect(() => {
    const p = { trang: dieuKien.trang, kichThuoc: 20 }
    ;['tuKhoa', 'tuNgay', 'denNgay'].forEach((k) => { if (dieuKien[k]) p[k] = dieuKien[k] })
    setLoi(null)
    axiosClient.get('/quan-tri/kho/phieu-nhap', { params: p })
      .then(({ data }) => setKetQua(data))
      .catch((err) => setLoi(docLoi(err).thongBao))
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [params])

  return (
    <div className="trang-quan-tri">
      <p className="duong-dan"><Link to="/quan-tri/kho">Tồn kho</Link> › Phiếu nhập</p>
      <div className="tieu-de-trang">
        <h1>Phiếu nhập kho</h1>
        <div className="nhom-nut">
          <Link to="/quan-tri/kho/phieu-nhap/moi" className="nut">Lập phiếu nhập</Link>
        </div>
      </div>
      {loi && <p className="thong-bao loi">{loi}</p>}

      <form className="bo-loc" role="search"
        onSubmit={(e) => { e.preventDefault(); doiDieuKien({ tuKhoa: tuKhoa.trim() }) }}>
        <input type="search" placeholder="Mã phiếu, nhà cung cấp, số chứng từ…" value={tuKhoa}
          onChange={(e) => setTuKhoa(e.target.value)} aria-label="Từ khóa" />
        <label className="o-ngay">Từ <input type="date" value={dieuKien.tuNgay}
          onChange={(e) => doiDieuKien({ tuNgay: e.target.value })} /></label>
        <label className="o-ngay">đến <input type="date" value={dieuKien.denNgay}
          onChange={(e) => doiDieuKien({ denNgay: e.target.value })} /></label>
        <button type="submit">Tìm</button>
      </form>

      {!ketQua ? (!loi && <p>Đang tải…</p>) : (
        <>
          <p>{ketQua.tongSo} phiếu nhập</p>
          <div className="bang-cuon">
            <table className="bang">
              <thead>
                <tr>
                  <th>Mã phiếu</th><th>Ngày lập</th><th>Nhà cung cấp</th><th>Chứng từ</th>
                  <th className="so">Số dòng</th><th className="so">Tổng SL</th><th>Người lập</th>
                </tr>
              </thead>
              <tbody>
                {ketQua.noiDung.length === 0 && <tr><td colSpan={7} className="trong">Chưa có phiếu nhập nào</td></tr>}
                {ketQua.noiDung.map((p) => (
                  <tr key={p.id}>
                    <td><Link to={`/quan-tri/kho/phieu-nhap/${p.maPhieu}`}><code>{p.maPhieu}</code></Link></td>
                    <td className="khong-xuong-dong">{dinhDangThoiGian(p.thoiGian)}</td>
                    <td>{p.nhaCungCap}</td>
                    <td>
                      {p.soChungTu || <span className="goi-y">Không có</span>}
                      {p.ngayChungTu && <small className="goi-y">ngày {dinhDangNgay(p.ngayChungTu)}</small>}
                    </td>
                    <td className="so">{p.soDong}</td>
                    <td className="so"><strong>{p.tongSoLuong}</strong></td>
                    <td>{p.nguoiLap}</td>
                  </tr>
                ))}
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
