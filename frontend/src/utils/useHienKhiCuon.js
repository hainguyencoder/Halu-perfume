import { useCallback, useEffect, useRef } from 'react'

// Khối hiện dần khi cuộn tới (UI-M nâng cấp 2026-11-24): mờ → rõ, trượt lên 16px, 0,5 giây, mỗi khối chỉ một lần.
// Dùng: const ref = useHienKhiCuon(); <section ref={ref}>… (callback ref nên khối hiện ra muộn – chờ dữ liệu – vẫn chạy)
// Máy đặt "giảm chuyển động" (prefers-reduced-motion) hoặc trình duyệt không có IntersectionObserver → khối hiện ngay.
// Lớp .hien-dan được gắn lúc React gắn phần tử (trước khi vẽ) nên khối không nháy hiện rồi ẩn.
export default function useHienKhiCuon() {
  const quan = useRef(null)

  useEffect(() => () => quan.current?.disconnect(), [])

  return useCallback((el) => {
    quan.current?.disconnect()
    quan.current = null
    if (!el || typeof IntersectionObserver === 'undefined') return
    if (window.matchMedia?.('(prefers-reduced-motion: reduce)').matches) return
    if (el.classList.contains('da-hien')) return
    el.classList.add('hien-dan')
    const q = new IntersectionObserver((muc) => {
      if (muc.some((m) => m.isIntersecting)) {
        el.classList.add('da-hien')
        q.disconnect()
      }
    }, { rootMargin: '0px 0px -8% 0px' })
    q.observe(el)
    quan.current = q
  }, [])
}
