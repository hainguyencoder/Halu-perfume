import { createContext, useCallback, useContext, useEffect, useRef, useState } from 'react'
import { Link } from 'react-router-dom'
import { Dong } from '../components/BieuTuong.jsx'

// Thông báo nhỏ góc màn hình (UI-M nâng cấp 2026-11-24): thêm vào giỏ, thêm / bỏ yêu thích, áp mã giảm giá.
// Tự tắt sau ~3 giây, có nút × để tắt sớm. Lỗi của form vẫn hiện tại chỗ như cũ.
// bao(noiDung, { loai: 'thanh-cong' | 'loi', lienKet: { den, nhan } })
const ThongBaoNhanhContext = createContext({ bao: () => {} })
const THOI_GIAN_HIEN = 3000
const SO_TOI_DA = 3

let soThuTu = 0

export function ThongBaoNhanhProvider({ children }) {
  const [ds, setDs] = useState([])
  const hen = useRef(new Map())

  const tat = useCallback((id) => {
    clearTimeout(hen.current.get(id))
    hen.current.delete(id)
    setDs((cu) => cu.filter((t) => t.id !== id))
  }, [])

  const bao = useCallback((noiDung, { loai = 'thanh-cong', lienKet = null } = {}) => {
    const id = ++soThuTu
    setDs((cu) => [...cu, { id, noiDung, loai, lienKet }].slice(-SO_TOI_DA))
    hen.current.set(id, setTimeout(() => tat(id), THOI_GIAN_HIEN))
  }, [tat])

  useEffect(() => {
    const ds = hen.current
    return () => ds.forEach(clearTimeout)
  }, [])

  return (
    <ThongBaoNhanhContext.Provider value={{ bao }}>
      {children}
      <div className="khay-thong-bao" role="status" aria-live="polite">
        {ds.map((t) => (
          <div key={t.id} className={`thong-bao-nhanh ${t.loai}`}>
            <span className="tbn-chu">
              {t.noiDung}
              {t.lienKet && <> <Link to={t.lienKet.den} onClick={() => tat(t.id)}>{t.lienKet.nhan}</Link></>}
            </span>
            <button type="button" className="tbn-dong" onClick={() => tat(t.id)} aria-label="Đóng thông báo">
              <Dong co={16} />
            </button>
          </div>
        ))}
      </div>
    </ThongBaoNhanhContext.Provider>
  )
}

export function useThongBaoNhanh() {
  return useContext(ThongBaoNhanhContext)
}
