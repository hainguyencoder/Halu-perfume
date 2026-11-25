import { useEffect, useState } from 'react'
import { Link, useNavigate, useSearchParams } from 'react-router-dom'
import axiosClient from '../../api/axiosClient.js'
import PhanTrang from '../../components/PhanTrang.jsx'
import { dinhDangThoiGian } from '../../utils/kho.js'
import { LOAI_BAI_VIET } from '../../utils/noiDung.js'
import { docLoi } from '../../utils/loi.js'

// Chủ cửa hàng xem danh sách bài viết, trang chính sách, hỏi đáp (UC15). Bấm một dòng để sửa.
export default function QuanLyBaiViet() {
  const navigate = useNavigate()
  const [thamSo, setThamSo] = useSearchParams()
  const loai = thamSo.get('loai') || ''
  const tuKhoa = thamSo.get('tuKhoa') || ''
  const trang = Number(thamSo.get('trang') || 0)
  const [oTim, setOTim] = useState(tuKhoa)
  const [duLieu, setDuLieu] = useState(null)
  const [loi, setLoi] = useState(null)

  useEffect(() => {
    axiosClient.get('/quan-tri/bai-viet', { params: { loai: loai || undefined, tuKhoa: tuKhoa || undefined, trang } })
      .then(({ data }) => setDuLieu(data))
      .catch((err) => setLoi(docLoi(err).thongBao))
  }, [loai, tuKhoa, trang])

  const doiLoc = (moi) => {
    const p = { loai, tuKhoa, ...moi }
    const q = {}
    if (p.loai) q.loai = p.loai
    if (p.tuKhoa) q.tuKhoa = p.tuKhoa
    if (moi.trang) q.trang = String(moi.trang)
    setThamSo(q)
  }

  return (
    <div className="trang-quan-tri">
      <div className="tieu-de-trang">
        <h1>Bài viết &amp; trang nội dung</h1>
        <Link to="/quan-tri/bai-viet/moi" className="nut">+ Viết bài mới</Link>
      </div>
      <p className="goi-y">Trang "Chính sách" và "Giới thiệu" hiện ở chân trang web; "Hỏi đáp" gom ở trang Câu hỏi thường gặp; "Tin tức" ở mục Tin tức.</p>

      <form className="bo-loc" onSubmit={(e) => { e.preventDefault(); doiLoc({ tuKhoa: oTim.trim() }) }}>
        <select value={loai} onChange={(e) => doiLoc({ loai: e.target.value })} aria-label="Loại bài viết">
          <option value="">Mọi loại</option>
          {Object.entries(LOAI_BAI_VIET).map(([k, v]) => <option key={k} value={k}>{v.ten}</option>)}
        </select>
        <input type="search" placeholder="Tìm theo tiêu đề, slug…" value={oTim} onChange={(e) => setOTim(e.target.value)} />
        <button type="submit" className="nut-phu">Tìm</button>
      </form>

      {loi && <p className="thong-bao loi">{loi}</p>}
      {!duLieu ? <p>Đang tải…</p> : (
        <>
          <div className="bang-cuon">
            <table className="bang">
              <thead>
                <tr><th>Tiêu đề</th><th>Loại</th><th>Trạng thái</th><th>Cập nhật</th></tr>
              </thead>
              <tbody>
                {duLieu.noiDung.length === 0 && <tr><td colSpan={4} className="trong">Chưa có bài viết nào.</td></tr>}
                {duLieu.noiDung.map((b) => (
                  <tr key={b.id} className="dong-bam" onClick={() => navigate(`/quan-tri/bai-viet/${b.id}`)}>
                    <td><Link to={`/quan-tri/bai-viet/${b.id}`} onClick={(e) => e.stopPropagation()}>{b.tieuDe}</Link><small><code>/{b.loai === 'FAQ' ? 'hoi-dap' : `bai-viet/${b.slug}`}</code></small></td>
                    <td><span className={`nhan ${LOAI_BAI_VIET[b.loai].mau}`}>{LOAI_BAI_VIET[b.loai].ten}</span></td>
                    <td><span className={`nhan ${b.hienThi ? 'xanh' : 'xam'}`}>{b.hienThi ? 'Đang hiện' : 'Bản nháp'}</span></td>
                    <td className="khong-xuong-dong">{dinhDangThoiGian(b.ngayCapNhat)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <PhanTrang trang={duLieu.trang} tongTrang={duLieu.tongTrang} doiTrang={(t) => doiLoc({ trang: t })} />
        </>
      )}
    </div>
  )
}
