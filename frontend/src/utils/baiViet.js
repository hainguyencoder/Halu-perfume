// UI-4: đọc nội dung bài viết (chữ thường, không HTML) thành các khối để hiển thị.
// Quy ước viết (ghi ở form quản trị):
//   dòng trống  → tách đoạn          "## "  → tiêu đề mục        "### " → ý con (cột / khối đánh số)
//   "- "        → gạch đầu dòng      "---"  → đường kẻ ngăn (ở trang Giới thiệu / Dịch vụ: kết thúc các ý con)
import { useEffect, useState } from 'react'
import axiosClient from '../api/axiosClient.js'
import { docLoi } from './loi.js'

// Nội dung → [{ loai: 'p' | 'ul' | 'h2' | 'h3' | 'hr', dong: [chuỗi] }]
export function tachKhoi(noiDung) {
  const khoi = []
  let doan = []
  let ds = []
  const dongDoan = () => { if (doan.length) khoi.push({ loai: 'p', dong: doan }); doan = [] }
  const dongDs = () => { if (ds.length) khoi.push({ loai: 'ul', dong: ds }); ds = [] }
  for (const dongGoc of (noiDung || '').split('\n')) {
    const dong = dongGoc.trimEnd()
    if (/^###+\s+/.test(dong)) {
      dongDoan(); dongDs()
      khoi.push({ loai: 'h3', dong: [dong.replace(/^###+\s+/, '')] })
    } else if (/^##\s+/.test(dong)) {
      dongDoan(); dongDs()
      khoi.push({ loai: 'h2', dong: [dong.replace(/^##\s+/, '')] })
    } else if (/^\s*-{3,}\s*$/.test(dong)) {
      dongDoan(); dongDs()
      khoi.push({ loai: 'hr', dong: [] })
    } else if (/^\s*-\s+/.test(dong)) {
      dongDoan()
      ds.push(dong.replace(/^\s*-\s+/, ''))
    } else if (!dong.trim()) {
      dongDoan(); dongDs()
    } else {
      dongDs()
      doan.push(dong)
    }
  }
  dongDoan(); dongDs()
  return khoi
}

// Chia bài theo mục cho trang Giới thiệu / Dịch vụ:
// { mo: khối trước "## " / "### " đầu tiên, muc: [{ tieuDe, truoc, y: [{ tieuDe, khoi }], sau }] }
// - "## " mở mục mới; "### " mở ý con trong mục; "---" kết thúc ý con, phần sau thuộc `sau` của mục.
export function chiaMuc(noiDung) {
  const kq = { mo: [], muc: [] }
  let muc = null
  let y = null
  const mucMoi = (tieuDe) => { muc = { tieuDe, truoc: [], y: [], sau: [] }; kq.muc.push(muc); y = null }
  for (const k of tachKhoi(noiDung)) {
    if (k.loai === 'h2') { mucMoi(k.dong[0]); continue }
    if (k.loai === 'h3') {
      if (!muc) mucMoi(null)
      y = { tieuDe: k.dong[0], khoi: [] }
      muc.y.push(y)
      continue
    }
    if (k.loai === 'hr') { y = null; continue }
    if (y) y.khoi.push(k)
    else if (!muc) kq.mo.push(k)
    else if (muc.y.length) muc.sau.push(k)
    else muc.truoc.push(k)
  }
  return kq
}

// Đọc một bài viết theo slug. Trả { bai, loi, khongCo } – khongCo = bài chưa được tạo / đang ẩn (404).
export function useBaiViet(slug) {
  const [kq, setKq] = useState({ bai: null, loi: null, khongCo: false, slug: null })

  useEffect(() => {
    let huy = false
    axiosClient.get(`/bai-viet/${encodeURIComponent(slug)}`)
      .then(({ data }) => { if (!huy) setKq({ bai: data, loi: null, khongCo: false, slug }) })
      .catch((err) => {
        if (huy) return
        const l = docLoi(err)
        setKq({ bai: null, loi: l.thongBao, khongCo: err.response?.status === 404, slug })
      })
    return () => { huy = true }
  }, [slug])

  // Kết quả của slug cũ (đang chuyển trang) coi như đang tải
  return kq.slug === slug ? kq : { bai: null, loi: null, khongCo: false }
}

// Trang có slug cố định (Giới thiệu, Dịch vụ): bài chưa được tạo / đang ẩn (404) thì dùng nội dung `macDinh`
export function useBaiVietCoDinh(slug, macDinh) {
  const { bai, loi, khongCo } = useBaiViet(slug)
  return khongCo ? { bai: macDinh, loi: null } : { bai, loi }
}

// Đặt tiêu đề tab trình duyệt khi có tiêu đề, trả lại tên web khi rời trang
export function useTieuDeTab(tieuDe) {
  useEffect(() => {
    if (!tieuDe) return undefined
    document.title = `${tieuDe} – HALU Perfume`
    return () => { document.title = 'HALU Perfume' }
  }, [tieuDe])
}
