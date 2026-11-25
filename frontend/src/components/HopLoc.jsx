import { useEffect, useId, useRef, useState } from 'react'
import { MuiTenXuong } from './BieuTuong.jsx'

// Ô lọc thả xuống kiểu Figma ("Collections ⌄"): chữ + mũi tên, bấm mở danh sách lựa chọn.
// luaChon = [{ giaTri, nhan }]; giá trị '' = không lọc (khi đó nút hiện `nhan` của ô lọc).
// hienNhan: luôn hiện tên ô lọc kèm lựa chọn ("Sắp xếp: Mới nhất"). canPhai: danh sách mở canh mép phải.
export default function HopLoc({ nhan, luaChon, giaTri, doi, hienNhan = false, canPhai = false, macDinh = '' }) {
  const [mo, setMo] = useState(false)
  const goc = useRef(null)
  const nut = useRef(null)
  const idDs = useId()

  useEffect(() => {
    if (!mo) return undefined
    const bamNgoai = (e) => { if (!goc.current?.contains(e.target)) setMo(false) }
    const phim = (e) => { if (e.key === 'Escape') { setMo(false); nut.current?.focus() } }
    document.addEventListener('mousedown', bamNgoai)
    document.addEventListener('keydown', phim)
    // Mở ra thì đưa focus vào lựa chọn đang chọn (hoặc lựa chọn đầu)
    const dangChon = goc.current?.querySelector('[aria-pressed="true"]') || goc.current?.querySelector('li button')
    dangChon?.focus()
    return () => {
      document.removeEventListener('mousedown', bamNgoai)
      document.removeEventListener('keydown', phim)
    }
  }, [mo])

  const hienTai = giaTri || macDinh
  const chon = luaChon.find((l) => l.giaTri === hienTai)
  const dangLoc = Boolean(giaTri) && giaTri !== macDinh

  const chonMuc = (g) => {
    setMo(false)
    nut.current?.focus()
    if (g !== hienTai) doi(g)
  }

  // Mũi tên lên / xuống đi giữa các lựa chọn
  const phimDs = (e) => {
    const buoc = { ArrowDown: 1, ArrowUp: -1 }[e.key]
    if (!buoc) return
    e.preventDefault()
    const ds = [...goc.current.querySelectorAll('li button')]
    const i = ds.indexOf(document.activeElement)
    ds[(i + buoc + ds.length) % ds.length]?.focus()
  }

  return (
    <div className={`hop-loc ${canPhai ? 'can-phai' : ''}`} ref={goc}>
      <button type="button" ref={nut} className={`nut-hop-loc ${dangLoc ? 'dang-loc' : ''}`}
        aria-expanded={mo} aria-controls={idDs} onClick={() => setMo((m) => !m)}
        aria-label={chon && (dangLoc || hienNhan) ? `${nhan}: ${chon.nhan}` : nhan}>
        {hienNhan
          ? <><b>{nhan}</b>{chon && <span className="gia-tri-loc">{chon.nhan}</span>}</>
          : <span>{dangLoc && chon ? chon.nhan : nhan}</span>}
        <MuiTenXuong co={20} className="mui-ten-loc" />
      </button>
      {mo && (
        <ul id={idDs} className="ds-hop-loc" aria-label={nhan} onKeyDown={phimDs}>
          {luaChon.map((l) => (
            <li key={l.giaTri || 'tat-ca'}>
              <button type="button" aria-pressed={l.giaTri === hienTai} onClick={() => chonMuc(l.giaTri)}>
                {l.nhan}
              </button>
            </li>
          ))}
        </ul>
      )}
    </div>
  )
}
