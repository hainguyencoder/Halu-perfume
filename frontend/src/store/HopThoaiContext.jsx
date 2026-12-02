import { createContext, useCallback, useContext, useEffect, useId, useRef, useState } from 'react'

// Hộp thoại xác nhận / thông báo của HALU, thay window.confirm / alert / prompt của trình duyệt (nâng cấp 2026-12-02).
// const { xacNhan, thongBao } = useHopThoai()
//   if (!(await xacNhan({ tieuDe, noiDung, nutDongY: 'Xóa', nguyHiem: true }))) return
//   await thongBao({ tieuDe, noiDung })                     // một nút "Đã hiểu"
//   await thongBao({ tieuDe, noiDung, lienKet: url })       // kèm ô chứa liên kết để khách tự chép
// Dùng thẻ <dialog> (showModal): nền mờ phía sau, giữ tiêu điểm trong hộp, Esc hoặc bấm ra ngoài = Hủy.
const HopThoaiContext = createContext(null)

export function HopThoaiProvider({ children }) {
  const [hop, setHop] = useState(null) // { tuyChon, traLoi }
  const refHop = useRef(null)
  const refNutDau = useRef(null)
  const refO = useRef(null)
  const idTieuDe = useId()
  const idNoiDung = useId()

  const mo = useCallback((tuyChon) => new Promise((traLoi) => {
    setHop((cu) => {
      cu?.traLoi(false) // hộp cũ chưa trả lời (hiếm khi xảy ra) coi như Hủy
      return { tuyChon, traLoi }
    })
  }), [])

  const xacNhan = useCallback((tuyChon) => mo({ nutDongY: 'Đồng ý', nutHuy: 'Hủy', ...tuyChon }), [mo])
  const thongBao = useCallback((tuyChon) => mo({ nutDongY: 'Đã hiểu', ...tuyChon, nutHuy: null }).then(() => undefined), [mo])

  useEffect(() => {
    const d = refHop.current
    if (!hop || !d) return
    if (!d.open) d.showModal()
    if (refO.current) refO.current.select()
    else refNutDau.current?.focus()
  }, [hop])

  const dong = (ketQua) => {
    refHop.current?.close()
    hop?.traLoi(ketQua)
    setHop(null)
  }

  const t = hop?.tuyChon
  const coHuy = Boolean(t?.nutHuy)
  return (
    <HopThoaiContext.Provider value={{ xacNhan, thongBao }}>
      {children}
      <dialog ref={refHop} className="hop-thoai" aria-labelledby={idTieuDe} aria-describedby={t?.noiDung ? idNoiDung : undefined}
        onCancel={(e) => { e.preventDefault(); dong(false) }}
        onClick={(e) => { if (e.target === e.currentTarget) dong(false) }}>
        {t && (
          <div className="hop-thoai-khung">
            <h2 id={idTieuDe}>{t.tieuDe}</h2>
            {t.noiDung && <p id={idNoiDung}>{t.noiDung}</p>}
            {t.lienKet && (
              <input ref={refO} className="hop-thoai-lien-ket" readOnly value={t.lienKet} aria-label="Liên kết"
                onFocus={(e) => e.target.select()} />
            )}
            <div className="hop-thoai-nut">
              {/* Thao tác nguy hiểm (xóa…): tiêu điểm đặt sẵn ở nút Hủy để lỡ nhấn Enter không xóa nhầm */}
              {coHuy && (
                <button type="button" className="nut-phu" ref={t.nguyHiem ? refNutDau : undefined} onClick={() => dong(false)}>
                  {t.nutHuy}
                </button>
              )}
              <button type="button" className={t.nguyHiem ? 'nut-nguy-hiem-dac' : ''}
                ref={t.nguyHiem && coHuy ? undefined : refNutDau} onClick={() => dong(true)}>
                {t.nutDongY}
              </button>
            </div>
          </div>
        )}
      </dialog>
    </HopThoaiContext.Provider>
  )
}

export function useHopThoai() {
  return useContext(HopThoaiContext)
}
