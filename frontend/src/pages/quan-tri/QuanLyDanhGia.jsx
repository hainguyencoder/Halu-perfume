import { useCallback, useEffect, useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import axiosClient from '../../api/axiosClient.js'
import PhanTrang from '../../components/PhanTrang.jsx'
import { SoSao } from '../../components/SoSao.jsx'
import { dinhDangThoiGian } from '../../utils/kho.js'
import { LY_DO_AN_DANH_GIA, TINH_TRANG_DANH_GIA, tenLyDoAn } from '../../utils/noiDung.js'
import { docLoi } from '../../utils/loi.js'
import { useHopThoai } from '../../store/HopThoaiContext.jsx'

// Thẻ lọc: "Cần trả lời" = đang hiện, ≤ 3 sao, cửa hàng chưa trả lời (cũ nhất trước)
const THE_LOC = [
  { ma: 'CAN_TRA_LOI', ten: 'Cần trả lời', canhBao: true },
  { ma: 'DANG_HIEN', ten: TINH_TRANG_DANH_GIA.DANG_HIEN.ten },
  { ma: 'DA_AN', ten: TINH_TRANG_DANH_GIA.DA_AN.ten },
  { ma: '', ten: 'Tất cả' },
]

// Chủ cửa hàng quản lý đánh giá (UC15, S14). Đánh giá của khách đã mua hiện ngay; ở đây chỉ:
// trả lời công khai, ẩn khi vi phạm quy định nội dung (bắt buộc chọn lý do), hiện lại khi ẩn nhầm.
export default function QuanLyDanhGia() {
  const [thamSo, setThamSo] = useSearchParams()
  const loc = thamSo.get('loc') ?? 'DANG_HIEN'
  const soSao = thamSo.get('soSao') || ''
  const tuKhoa = thamSo.get('tuKhoa') || ''
  const trang = Number(thamSo.get('trang') || 0)
  const [oTim, setOTim] = useState(tuKhoa)
  const [duLieu, setDuLieu] = useState(null)
  const [dem, setDem] = useState(null)
  const [loi, setLoi] = useState(null)
  const [thongBao, setThongBao] = useState(null)

  const tai = useCallback(() => {
    const params = { soSao: soSao || undefined, tuKhoa: tuKhoa || undefined, trang }
    if (loc === 'CAN_TRA_LOI') params.canTraLoi = true
    else if (loc) params.tinhTrang = loc
    axiosClient.get('/quan-tri/danh-gia', { params })
      .then(({ data }) => setDuLieu(data))
      .catch((err) => setLoi(docLoi(err).thongBao))
    axiosClient.get('/quan-tri/danh-gia/dem').then(({ data }) => setDem(data)).catch(() => {})
  }, [loc, soSao, tuKhoa, trang])

  useEffect(() => { tai() }, [tai])

  const doiLoc = (moi) => {
    const p = { loc, soSao, tuKhoa, ...moi }
    const q = { loc: p.loc }
    if (p.soSao) q.soSao = p.soSao
    if (p.tuKhoa) q.tuKhoa = p.tuKhoa
    if (moi.trang) q.trang = String(moi.trang)
    setThamSo(q)
  }

  const sauKhiLam = (tb) => {
    setLoi(null)
    setThongBao(tb)
    tai()
  }

  return (
    <div className="trang-quan-tri">
      <h1>Đánh giá sản phẩm</h1>
      <p className="goi-y">
        Đánh giá của khách đã mua hiện ngay trên trang sản phẩm. Chỉ ẩn khi vi phạm quy định nội dung – không ẩn vì khách chê;
        với đánh giá chưa tốt, hãy trả lời để khách khác thấy cửa hàng xử lý thế nào.
      </p>
      <div className="the-trang-thai">
        {THE_LOC.map((t) => (
          <button key={t.ma || 'tat-ca'} type="button" className={loc === t.ma ? 'dang-chon' : ''} onClick={() => doiLoc({ loc: t.ma })}>
            {t.ten} {dem && t.ma && <span className={t.canhBao && dem[t.ma] > 0 ? 'can-xu-ly' : ''}>{dem[t.ma]}</span>}
          </button>
        ))}
      </div>

      <form className="bo-loc" onSubmit={(e) => { e.preventDefault(); doiLoc({ tuKhoa: oTim.trim() }) }}>
        <input type="search" placeholder="Tìm tên sản phẩm, khách, email, nội dung…" value={oTim} onChange={(e) => setOTim(e.target.value)} />
        <select value={soSao} onChange={(e) => doiLoc({ soSao: e.target.value })} aria-label="Số sao">
          <option value="">Mọi số sao</option>
          {[5, 4, 3, 2, 1].map((s) => <option key={s} value={s}>{s} sao</option>)}
        </select>
        <button type="submit" className="nut-phu">Tìm</button>
      </form>

      {thongBao && <p className="thong-bao thanh-cong">{thongBao}</p>}
      {loi && <p className="thong-bao loi">{loi}</p>}
      {!duLieu ? <p>Đang tải…</p> : (
        <>
          {duLieu.noiDung.length === 0 && (
            <p className="trong">
              {loc === 'CAN_TRA_LOI' && !tuKhoa && !soSao ? 'Không có đánh giá thấp nào đang chờ cửa hàng trả lời.' : 'Không có đánh giá phù hợp.'}
            </p>
          )}
          <ul className="ds-danh-gia ds-danh-gia-quan-tri">
            {duLieu.noiDung.map((d) => <DongDanhGia key={d.id} d={d} onXong={sauKhiLam} onLoi={setLoi} />)}
          </ul>
          <PhanTrang trang={duLieu.trang} tongTrang={duLieu.tongTrang} doiTrang={(t) => doiLoc({ trang: t })} />
        </>
      )}
    </div>
  )
}

// Một đánh giá: nội dung, câu trả lời của cửa hàng, nút Trả lời / Ẩn (chọn lý do) / Hiện lại
function DongDanhGia({ d, onXong, onLoi }) {
  const { xacNhan } = useHopThoai()
  const [moTraLoi, setMoTraLoi] = useState(false)
  const [traLoi, setTraLoi] = useState(d.traLoi || '')
  const [moAn, setMoAn] = useState(false)
  const [lyDo, setLyDo] = useState('')
  const [dangLam, setDangLam] = useState(false)
  const tt = TINH_TRANG_DANH_GIA[d.tinhTrang]

  const lam = async (goi, thongBao) => {
    setDangLam(true)
    onLoi(null)
    try {
      await goi()
      setMoTraLoi(false)
      setMoAn(false)
      onXong(thongBao)
    } catch (err) {
      onLoi(docLoi(err).thongBao)
    } finally {
      setDangLam(false)
    }
  }

  const guiTraLoi = (e) => {
    e.preventDefault()
    lam(() => axiosClient.put(`/quan-tri/danh-gia/${d.id}/tra-loi`, { noiDung: traLoi }),
      `Đã đăng câu trả lời cho đánh giá của ${d.hoTen}.`)
  }

  const xoaTraLoi = async () => {
    if (!(await xacNhan({ tieuDe: 'Xóa câu trả lời?', noiDung: 'Câu trả lời của cửa hàng dưới đánh giá này sẽ bị xóa.', nutDongY: 'Xóa', nguyHiem: true }))) return
    lam(() => axiosClient.delete(`/quan-tri/danh-gia/${d.id}/tra-loi`), 'Đã xóa câu trả lời.')
  }

  const an = (e) => {
    e.preventDefault()
    if (!lyDo) { onLoi('Vui lòng chọn lý do ẩn'); return }
    lam(() => axiosClient.post(`/quan-tri/danh-gia/${d.id}/an`, { lyDo }),
      `Đã ẩn đánh giá của ${d.hoTen} (${LY_DO_AN_DANH_GIA[lyDo]}). Khách sẽ thấy lý do này.`)
  }

  const hienLai = () => lam(() => axiosClient.post(`/quan-tri/danh-gia/${d.id}/hien-lai`),
    `Đã hiện lại đánh giá của ${d.hoTen}.`)

  return (
    <li className="khung">
      <div className="dau-danh-gia">
        {d.anhSanPham && <img src={d.anhSanPham} alt="" className="anh-bang" />}
        <div>
          {d.sanPhamDangBan
            ? <Link to={`/san-pham/${d.slug}#danh-gia`} target="_blank">{d.tenSanPham}</Link>
            : <span>{d.tenSanPham} <span className="nhan xam">Sản phẩm đang ẩn</span></span>}
          <br />
          <small>{d.hoTen} · {d.email}{!d.taiKhoanHoatDong && <span className="nhan do">Tài khoản bị khóa</span>}</small>
        </div>
        <span className={`nhan ${tt.mau}`}>{tt.ten}</span>
      </div>
      <div className="dong-sao"><SoSao diem={d.soSao} /> <small className="goi-y">
        {dinhDangThoiGian(d.ngayTao)}{d.ngaySua && ` · khách sửa lúc ${dinhDangThoiGian(d.ngaySua)}`}
      </small></div>
      <p className="noi-dung-danh-gia">{d.noiDung}</p>

      {d.tinhTrang === 'DA_AN' && (
        <p className="thong-bao canh-bao">
          Ẩn vì: <strong>{tenLyDoAn(d.lyDoAn)}</strong>
          {d.nguoiXuLy && <> · bởi {d.nguoiXuLy} lúc {dinhDangThoiGian(d.ngayXuLy)}</>}
        </p>
      )}
      {d.tinhTrang === 'DANG_HIEN' && d.nguoiXuLy && (
        <small className="goi-y">Hiện lại bởi {d.nguoiXuLy} lúc {dinhDangThoiGian(d.ngayXuLy)}</small>
      )}

      {d.traLoi && !moTraLoi && (
        <div className="dg-tra-loi">
          <strong>Phản hồi từ HALU Perfume</strong>{' '}
          <small className="goi-y">{d.nguoiTraLoi} · {dinhDangThoiGian(d.ngayTraLoi)}</small>
          <p>{d.traLoi}</p>
        </div>
      )}

      {moTraLoi && (
        <form className="form-thao-tac" onSubmit={guiTraLoi}>
          <label className="o-nhap">
            <span>Trả lời công khai (khách thấy dưới tên "HALU Perfume")</span>
            <textarea rows={3} maxLength={1000} value={traLoi} onChange={(e) => setTraLoi(e.target.value)} disabled={dangLam} />
          </label>
          <div className="nhom-nut">
            <button type="submit" disabled={dangLam || !traLoi.trim()}>{dangLam ? 'Đang lưu…' : 'Đăng trả lời'}</button>
            <button type="button" className="nut-phu" onClick={() => { setMoTraLoi(false); setTraLoi(d.traLoi || '') }}>Hủy</button>
          </div>
        </form>
      )}

      {moAn && (
        <form className="form-thao-tac" onSubmit={an}>
          <label className="o-nhap">
            <span>Lý do ẩn (khách viết đánh giá sẽ thấy lý do này)</span>
            <select value={lyDo} onChange={(e) => setLyDo(e.target.value)} disabled={dangLam}>
              <option value="">– Chọn lý do vi phạm –</option>
              {Object.entries(LY_DO_AN_DANH_GIA).map(([k, v]) => <option key={k} value={k}>{v}</option>)}
            </select>
          </label>
          <p className="goi-y">Không ẩn đánh giá chỉ vì khách chê sản phẩm – hãy trả lời thay vì ẩn.</p>
          <div className="nhom-nut">
            <button type="submit" className="nut-nguy-hiem-dac" disabled={dangLam || !lyDo}>Xác nhận ẩn</button>
            <button type="button" className="nut-phu" onClick={() => { setMoAn(false); setLyDo('') }}>Hủy</button>
          </div>
        </form>
      )}

      {!moTraLoi && !moAn && (
        <div className="nhom-nut">
          <button type="button" className={d.traLoi ? 'nut-phu' : ''} disabled={dangLam} onClick={() => setMoTraLoi(true)}>
            {d.traLoi ? 'Sửa trả lời' : 'Trả lời'}
          </button>
          {d.traLoi && <button type="button" className="nut-phu" disabled={dangLam} onClick={xoaTraLoi}>Xóa trả lời</button>}
          {d.tinhTrang === 'DANG_HIEN'
            ? <button type="button" className="nut-phu nut-nguy-hiem" disabled={dangLam} onClick={() => setMoAn(true)}>Ẩn…</button>
            : <button type="button" className="nut-phu" disabled={dangLam} onClick={hienLai}>Hiện lại</button>}
        </div>
      )}
    </li>
  )
}
