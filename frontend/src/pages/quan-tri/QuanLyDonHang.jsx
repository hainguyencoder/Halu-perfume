import { useEffect, useState } from 'react'
import { Link, useNavigate, useSearchParams } from 'react-router-dom'
import axiosClient from '../../api/axiosClient.js'
import PhanTrang from '../../components/PhanTrang.jsx'
import { useAuth } from '../../store/AuthContext.jsx'
import { dinhDangThoiGian } from '../../utils/kho.js'
import {
  KENH_BAN, PHUONG_THUC, THE_TRANG_THAI, TRANG_THAI_DON, TRANG_THAI_TT, TRANG_THAI_VD,
} from '../../utils/donHang.js'
import { docLoi } from '../../utils/loi.js'
import { dinhDangTien } from '../../utils/sanPham.js'

// Bộ lọc giữ trên URL. Sửa lỗi L-05: thêm lọc theo ngày đặt (từ – đến, tính cả hai ngày)
const LOC = ['trangThai', 'kenh', 'phuongThuc', 'tuKhoa', 'tuNgay', 'denNgay']

const TEN_PHUONG_THUC_NGAN = { COD: 'COD', CHUYEN_KHOAN: 'Chuyển khoản', VNPAY: 'VNPay' }

// Danh sách đơn cho nhân viên (UC17, UC22; sơ đồ S16, S20): thẻ đếm theo trạng thái, lọc, mở chi tiết để xử lý.
// NV bán hàng thường làm ở thẻ "Chờ xác nhận", NV kho ở "Đã xác nhận" / "Đang đóng gói" / "Đang giao".
// Bộ lọc nằm trên URL (?trangThai=DA_XAC_NHAN) để trang Tổng quan dẫn thẳng tới.
export default function QuanLyDonHang() {
  const { phien } = useAuth()
  const navigate = useNavigate()
  const taoDuoc = ['CHU_CUA_HANG', 'NV_BAN_HANG'].includes(phien.vaiTro)
  const [params, setParams] = useSearchParams()
  const dieuKien = {
    trangThai: params.get('trangThai') || '',
    kenh: params.get('kenh') || '',
    phuongThuc: params.get('phuongThuc') || '',
    tuKhoa: params.get('tuKhoa') || '',
    tuNgay: params.get('tuNgay') || '',
    denNgay: params.get('denNgay') || '',
    sapXep: params.get('sapXep') || 'MOI_NHAT',
    trang: Number(params.get('trang')) || 0,
  }
  const [tuKhoa, setTuKhoa] = useState(dieuKien.tuKhoa)
  const [ketQua, setKetQua] = useState(null)
  const [dem, setDem] = useState(null)
  const [loi, setLoi] = useState(null)

  const doiDieuKien = (moi) => {
    const tron = { ...dieuKien, trang: 0, ...moi }
    const p = {}
    for (const k of LOC) if (tron[k]) p[k] = tron[k]
    if (tron.sapXep !== 'MOI_NHAT') p.sapXep = tron.sapXep
    if (tron.trang) p.trang = String(tron.trang)
    setParams(p)
  }

  useEffect(() => {
    const p = { trang: dieuKien.trang, kichThuoc: 20, sapXep: dieuKien.sapXep }
    for (const k of LOC) if (dieuKien[k]) p[k] = dieuKien[k]
    axiosClient.get('/quan-tri/don-hang', { params: p })
      .then(({ data }) => { setKetQua(data); setLoi(null) })
      .catch((err) => setLoi(docLoi(err).thongBao))
    axiosClient.get('/quan-tri/don-hang/dem').then(({ data }) => setDem(data)).catch(() => {})
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [params])

  const tong = dem ? Object.values(dem).reduce((a, b) => a + b, 0) : null

  return (
    <div className="trang-quan-tri">
      <div className="tieu-de-trang">
        <h1>Đơn hàng</h1>
        {taoDuoc && <Link to="/quan-tri/don-hang/moi" className="nut">+ Tạo đơn tại quầy</Link>}
      </div>
      {loi && <p className="thong-bao loi">{loi}</p>}

      <div className="the-trang-thai" role="tablist">
        <button type="button" role="tab" aria-selected={!dieuKien.trangThai}
          className={!dieuKien.trangThai ? 'dang-chon' : ''} onClick={() => doiDieuKien({ trangThai: '' })}>
          Tất cả{tong !== null && <span>{tong}</span>}
        </button>
        {THE_TRANG_THAI.map((t) => (
          <button key={t} type="button" role="tab" aria-selected={dieuKien.trangThai === t}
            className={dieuKien.trangThai === t ? 'dang-chon' : ''} onClick={() => doiDieuKien({ trangThai: t })}>
            {TRANG_THAI_DON[t].ten}{dem && <span className={dem[t] > 0 && ['CHO_XAC_NHAN', 'DA_XAC_NHAN'].includes(t) ? 'can-xu-ly' : ''}>{dem[t]}</span>}
          </button>
        ))}
      </div>

      <form className="bo-loc" onSubmit={(e) => { e.preventDefault(); doiDieuKien({ tuKhoa: tuKhoa.trim() }) }}>
        <input type="search" placeholder="Mã đơn, tên, SĐT, mã vận đơn" value={tuKhoa}
          onChange={(e) => setTuKhoa(e.target.value)} />
        <select value={dieuKien.kenh} onChange={(e) => doiDieuKien({ kenh: e.target.value })} aria-label="Kênh bán">
          <option value="">Mọi kênh</option>
          {Object.entries(KENH_BAN).map(([k, ten]) => <option key={k} value={k}>{ten}</option>)}
        </select>
        <select value={dieuKien.phuongThuc} onChange={(e) => doiDieuKien({ phuongThuc: e.target.value })} aria-label="Thanh toán">
          <option value="">Mọi cách thanh toán</option>
          {Object.keys(PHUONG_THUC).map((k) => <option key={k} value={k}>{TEN_PHUONG_THUC_NGAN[k]}</option>)}
        </select>
        <label className="o-ngay">Đặt từ <input type="date" value={dieuKien.tuNgay} max={dieuKien.denNgay || undefined}
          onChange={(e) => doiDieuKien({ tuNgay: e.target.value })} /></label>
        <label className="o-ngay">đến <input type="date" value={dieuKien.denNgay} min={dieuKien.tuNgay || undefined}
          onChange={(e) => doiDieuKien({ denNgay: e.target.value })} /></label>
        <select value={dieuKien.sapXep} onChange={(e) => doiDieuKien({ sapXep: e.target.value })} aria-label="Sắp xếp">
          <option value="MOI_NHAT">Mới đặt trước</option>
          <option value="CU_NHAT">Cũ nhất trước (xử lý theo lượt)</option>
        </select>
        <button type="submit">Tìm</button>
      </form>

      {!ketQua ? <p>Đang tải…</p> : (
        <>
          <div className="bang-cuon">
            <table className="bang bang-don">
              <thead>
                <tr>
                  <th>Mã đơn</th><th>Đặt lúc</th><th>Người nhận</th><th className="so">Tổng tiền</th>
                  <th>Thanh toán</th><th>Trạng thái</th><th>Vận đơn</th>
                </tr>
              </thead>
              <tbody>
                {ketQua.noiDung.length === 0 && <tr><td colSpan={7} className="trong">Không có đơn nào</td></tr>}
                {ketQua.noiDung.map((d) => {
                  const ttDon = TRANG_THAI_DON[d.trangThai]
                  const ttTien = TRANG_THAI_TT[d.trangThaiTT]
                  const ttVd = d.trangThaiVD ? TRANG_THAI_VD[d.trangThaiVD] : null
                  const moChiTiet = () => navigate(`/quan-tri/don-hang/${d.id}`)
                  return (
                    <tr key={d.id} className="dong-bam" onClick={moChiTiet}>
                      <td>
                        <Link to={`/quan-tri/don-hang/${d.id}`} onClick={(e) => e.stopPropagation()}><code>{d.maDon}</code></Link>
                        <small className="goi-y">{KENH_BAN[d.kenh]} · {d.soSanPham} sp</small>
                      </td>
                      <td className="khong-xuong-dong">{dinhDangThoiGian(d.ngayDat)}</td>
                      <td>{d.nguoiNhan}<small className="goi-y">{d.sdtNhan}</small></td>
                      <td className="so">{dinhDangTien(d.tongTien)}</td>
                      <td>
                        {TEN_PHUONG_THUC_NGAN[d.phuongThuc]}
                        <small><span className={`nhan ${ttTien.mau}`}>{ttTien.ten}</span></small>
                      </td>
                      <td><span className={`nhan ${ttDon.mau}`}>{ttDon.ten}</span></td>
                      <td>
                        {d.maVanDon ? <><code>{d.maVanDon}</code><small><span className={`nhan ${ttVd.mau}`}>{ttVd.ten}</span></small></> : '—'}
                      </td>
                    </tr>
                  )
                })}
              </tbody>
            </table>
          </div>
          <PhanTrang trang={ketQua.trang} tongTrang={ketQua.tongTrang} doiTrang={(t) => doiDieuKien({ trang: t })} />
        </>
      )}
    </div>
  )
}
