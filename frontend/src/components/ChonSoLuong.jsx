import { useEffect, useState } from 'react'

// Ô chọn số lượng: nút − / + và ô gõ số. Gõ xong (rời ô hoặc Enter) mới báo onDoi.
export default function ChonSoLuong({ giaTri, toiDa = 99, onDoi, disabled }) {
  const [dangGo, setDangGo] = useState(String(giaTri))

  useEffect(() => { setDangGo(String(giaTri)) }, [giaTri])

  const chot = () => {
    const so = Math.trunc(Number(dangGo))
    if (!Number.isFinite(so) || so < 1) {
      setDangGo(String(giaTri))
      return
    }
    const moi = Math.min(so, toiDa)
    setDangGo(String(moi))
    if (moi !== giaTri) onDoi(moi)
  }

  return (
    <span className="chon-so-luong">
      <button type="button" className="nut-phu" aria-label="Giảm số lượng"
        disabled={disabled || giaTri <= 1} onClick={() => onDoi(giaTri - 1)}>−</button>
      <input type="number" inputMode="numeric" min={1} max={toiDa} aria-label="Số lượng"
        value={dangGo} disabled={disabled}
        onChange={(e) => setDangGo(e.target.value)}
        onBlur={chot}
        onKeyDown={(e) => { if (e.key === 'Enter') { e.preventDefault(); chot() } }} />
      <button type="button" className="nut-phu" aria-label="Tăng số lượng"
        disabled={disabled || giaTri >= toiDa} onClick={() => onDoi(giaTri + 1)}>+</button>
    </span>
  )
}
