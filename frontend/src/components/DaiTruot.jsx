import { Children, useCallback, useEffect, useRef, useState } from 'react'
import { MuiTenPhai, MuiTenTrai } from './BieuTuong.jsx'

// (UI-1, tách ra ở UI-3) Dùng ở trang chủ "Sản phẩm nổi bật" và chi tiết sản phẩm "Khám phá thêm".
// Dải thẻ trượt ngang: cuộn bằng tay / vuốt, hoặc bấm mũi tên (mỗi lần một màn hình)
export default function DaiTruot({ children }) {
  const ref = useRef(null)
  const [dau, setDau] = useState(true)
  const [cuoi, setCuoi] = useState(true)
  const soThe = Children.count(children)

  const capNhat = useCallback(() => {
    const el = ref.current
    if (!el) return
    setDau(el.scrollLeft <= 4)
    setCuoi(el.scrollLeft + el.clientWidth >= el.scrollWidth - 4)
  }, [])

  useEffect(() => {
    capNhat()
    window.addEventListener('resize', capNhat)
    return () => window.removeEventListener('resize', capNhat)
  }, [capNhat, soThe])

  const truot = (huong) => ref.current?.scrollBy({ left: huong * ref.current.clientWidth, behavior: 'smooth' })

  return (
    <div className="tc-dai-truot">
      <button type="button" className="nut-mui-ten" aria-label="Xem các sản phẩm trước" disabled={dau} onClick={() => truot(-1)}>
        <MuiTenTrai co={32} />
      </button>
      <div className="tc-dai" ref={ref} onScroll={capNhat}>{children}</div>
      <button type="button" className="nut-mui-ten" aria-label="Xem các sản phẩm tiếp theo" disabled={cuoi} onClick={() => truot(1)}>
        <MuiTenPhai co={32} />
      </button>
    </div>
  )
}
