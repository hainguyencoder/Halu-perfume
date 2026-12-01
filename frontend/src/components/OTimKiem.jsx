import { useEffect, useId, useRef, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import axiosClient from '../api/axiosClient.js'
import { dinhDangTien } from '../utils/sanPham.js'

// Ô tìm ở đầu trang + gợi ý nước hoa thả xuống (Lát 2 nâng cấp 2026-11-26).
// Gõ từ 2 ký tự: sau 250ms hỏi /api/san-pham?tuKhoa=… (API tìm kiếm đang có, 6 kết quả đầu).
// Mỗi gợi ý: ảnh, thương hiệu, tên, giá dung tích nhỏ nhất → giá dung tích lớn nhất (một dung tích thì một giá).
// Phím ↑ / ↓ chọn gợi ý, Enter mở gợi ý đang chọn, không chọn thì sang trang danh sách với từ khóa như cũ.
const SO_GOI_Y = 6
const TRE_MS = 250
const SO_KY_TU_TOI_THIEU = 2

// "450.000 ₫ (10 ml) – 3.200.000 ₫ (100 ml)"; một dung tích → "3.200.000 ₫ · 100 ml"
export function giaTheoDungTich(sp) {
  if (sp.giaDungTichNho == null) return sp.giaThapNhat == null ? null : dinhDangTien(sp.giaThapNhat)
  if (sp.dungTichNho === sp.dungTichLon) return `${dinhDangTien(sp.giaDungTichNho)} · ${sp.dungTichNho} ml`
  return (
    <>
      {dinhDangTien(sp.giaDungTichNho)} <small>({sp.dungTichNho} ml)</small>
      {' – '}
      {dinhDangTien(sp.giaDungTichLon)} <small>({sp.dungTichLon} ml)</small>
    </>
  )
}

export default function OTimKiem({ onXong }) {
  const navigate = useNavigate()
  const idDs = useId()
  const [tuKhoa, setTuKhoa] = useState('')
  const [ketQua, setKetQua] = useState(null) // { tuKhoa, ds, tongSo } | null
  const [dangTai, setDangTai] = useState(false)
  const [dangChon, setDangChon] = useState(-1)
  const lanHoi = useRef(0)

  const tk = tuKhoa.trim()
  const duTuKhoa = tk.length >= SO_KY_TU_TOI_THIEU

  useEffect(() => {
    setDangChon(-1)
    if (!duTuKhoa) {
      setKetQua(null)
      setDangTai(false)
      return undefined
    }
    setDangTai(true)
    const lan = ++lanHoi.current
    const hen = setTimeout(() => {
      axiosClient.get('/san-pham', { params: { tuKhoa: tk, kichThuoc: SO_GOI_Y } })
        .then(({ data }) => {
          if (lan === lanHoi.current) setKetQua({ tuKhoa: tk, ds: data.noiDung, tongSo: data.tongSo })
        })
        .catch(() => { if (lan === lanHoi.current) setKetQua({ tuKhoa: tk, ds: [], tongSo: 0, loi: true }) })
        .finally(() => { if (lan === lanHoi.current) setDangTai(false) })
    }, TRE_MS)
    return () => clearTimeout(hen)
  }, [tk, duTuKhoa])

  const ds = ketQua?.ds || []
  const moDs = duTuKhoa && (dangTai || ketQua)

  const xemTatCa = () => {
    navigate(tk ? `/san-pham?tuKhoa=${encodeURIComponent(tk)}` : '/san-pham')
    setTuKhoa('')
    onXong?.()
  }

  const gui = (e) => {
    e.preventDefault()
    if (dangChon >= 0 && ds[dangChon]) {
      navigate(`/san-pham/${ds[dangChon].slug}`)
      setTuKhoa('')
      onXong?.()
      return
    }
    xemTatCa()
  }

  const phim = (e) => {
    if (!ds.length) return
    if (e.key === 'ArrowDown') {
      e.preventDefault()
      setDangChon((i) => (i + 1) % ds.length)
    } else if (e.key === 'ArrowUp') {
      e.preventDefault()
      setDangChon((i) => (i <= 0 ? ds.length - 1 : i - 1))
    }
  }

  return (
    <form className="hop-bat-len hop-tim" role="search" onSubmit={gui}>
      <div className="hop-tim-dong">
        <input type="search" autoFocus value={tuKhoa} onChange={(e) => setTuKhoa(e.target.value)} onKeyDown={phim}
          placeholder="Tên nước hoa, thương hiệu…" aria-label="Từ khóa tìm kiếm" autoComplete="off"
          role="combobox" aria-autocomplete="list" aria-expanded={Boolean(moDs && ds.length)} aria-controls={idDs}
          aria-activedescendant={dangChon >= 0 ? `${idDs}-${dangChon}` : undefined} />
        <button type="submit">Tìm</button>
      </div>

      {moDs && (
        <div className="goi-y-tim">
          {dangTai && !ketQua && (
            <div className="goi-y-tim-cho" aria-hidden="true">
              {[0, 1, 2].map((i) => (
                <div key={i} className="goi-y-tim-muc">
                  <span className="kc goi-y-tim-anh" />
                  <span className="kc-cot"><span className="kc kc-dong ngan" /><span className="kc kc-dong vua" /></span>
                </div>
              ))}
            </div>
          )}
          {ketQua && ds.length === 0 && (
            <p className="goi-y-tim-trong">
              {ketQua.loi ? 'Chưa tải được gợi ý, bấm "Tìm" để xem kết quả.' : `Không tìm thấy nước hoa nào cho “${ketQua.tuKhoa}”.`}
            </p>
          )}
          {ds.length > 0 && (
            <>
              <ul id={idDs} role="listbox" aria-label="Gợi ý nước hoa" className={dangTai ? 'dang-tai-lai' : ''}>
                {ds.map((sp, i) => (
                  <li key={sp.id} id={`${idDs}-${i}`} role="option" aria-selected={i === dangChon}>
                    <Link to={`/san-pham/${sp.slug}`} className={`goi-y-tim-muc ${i === dangChon ? 'dang-chon' : ''}`}
                      tabIndex={-1} onMouseEnter={() => setDangChon(i)} onClick={() => { setTuKhoa(''); onXong?.() }}>
                      <span className="goi-y-tim-anh">
                        {sp.anhChinh ? <img src={sp.anhChinh} alt="" loading="lazy" /> : <small>Chưa có ảnh</small>}
                      </span>
                      <span className="goi-y-tim-chu">
                        <small className="thuong-hieu">{sp.thuongHieu}</small>
                        <strong>{sp.ten}</strong>
                        <span className="goi-y-tim-gia">
                          {giaTheoDungTich(sp)}
                          {!sp.conHang && <em> · Hết hàng</em>}
                        </span>
                      </span>
                    </Link>
                  </li>
                ))}
              </ul>
              <button type="button" className="goi-y-tim-tat-ca" onClick={xemTatCa}>
                Xem tất cả {ketQua.tuKhoa === tk ? `${ketQua.tongSo} ` : ''}kết quả cho “{tk}” →
              </button>
            </>
          )}
        </div>
      )}
    </form>
  )
}
