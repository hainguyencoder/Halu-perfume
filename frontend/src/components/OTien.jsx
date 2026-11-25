import { useLayoutEffect, useRef } from 'react'

const SO_CHU_SO_TOI_DA = 12 // < 1.000 tỷ
const dinhDang = new Intl.NumberFormat('vi-VN')

// "3200000" -> "3.200.000"
function hienThi(chuSo) {
  return chuSo ? dinhDang.format(Number(chuSo)) : ''
}

// Chỉ giữ chữ số, KHÔNG bỏ số 0 đầu (dùng cho từng mảnh: phần sau con trỏ ".000" phải còn "000")
const chuSoThuan = (text) => String(text ?? '').replace(/\D/g, '')

/** Bỏ phần lẻ kiểu ",00" / ".5" ở cuối (1–2 chữ số sau dấu phân cách cuối cùng) – VNĐ không có số lẻ. */
const boPhanLe = (text) => String(text ?? '').trim().replace(/[.,]\d{1,2}(?=\D*$)/, '')

/**
 * Ghép các mảnh chữ số thành giá trị cuối: bỏ số 0 vô nghĩa ở đầu, cắt độ dài tối đa.
 * Trả về [giá trị, số chữ số đứng trước con trỏ] (con trỏ nằm sau mảnh `truocConTro`).
 */
function ghep(truocConTro, sauConTro = '') {
  const du = truocConTro + sauConTro
  const boDau = du.length - du.replace(/^0+(?=\d)/, '').length
  const chuSo = du.slice(boDau).slice(0, SO_CHU_SO_TOI_DA)
  return [chuSo, Math.min(Math.max(0, truocConTro.length - boDau), chuSo.length)]
}

/**
 * Đọc số tiền từ chữ dán vào: "3.200.000", "3,200,000", "3 200 000 ₫", "3.200.000đ", "3,200,000.00 VND" -> "3200000".
 */
export function docSoTienDan(text) {
  return ghep(chuSoThuan(boPhanLe(text)))[0]
}

/**
 * Ô nhập số nguyên có dấu chấm phân cách (tiền VNĐ, cũng dùng cho cân nặng gram): hiện có dấu chấm phân cách khi gõ, dán số đã định dạng (có dấu chấm / phẩy / ₫) vẫn đúng.
 * giaTri / onDoi dùng chuỗi chỉ gồm chữ số ("" = trống), giống ô type="number" cũ.
 */
export default function OTien({ giaTri, onDoi, ...props }) {
  const ref = useRef(null)
  const viTriCho = useRef(null) // số chữ số đứng trước con trỏ, để đặt lại con trỏ sau khi định dạng

  useLayoutEffect(() => {
    const o = ref.current
    if (viTriCho.current === null || !o || document.activeElement !== o) return
    let canDem = viTriCho.current
    let vt = 0
    while (vt < o.value.length && canDem > 0) {
      if (/\d/.test(o.value[vt])) canDem--
      vt++
    }
    o.setSelectionRange(vt, vt)
    viTriCho.current = null
  })

  const ghiNhan = ([chuSo, soChuSoTruocConTro]) => {
    viTriCho.current = soChuSoTruocConTro
    onDoi(chuSo)
  }

  const doi = (e) => {
    const raw = e.target.value
    const conTro = e.target.selectionStart ?? raw.length
    let truoc = chuSoThuan(raw.slice(0, conTro))
    const sau = chuSoThuan(raw.slice(conTro))
    // Xóa trúng dấu chấm (chữ số không đổi): xóa luôn chữ số đứng trước dấu chấm đó
    const cu = String(giaTri ?? '')
    if (truoc + sau === cu && raw.length < hienThi(cu).length && truoc.length > 0) {
      truoc = truoc.slice(0, -1)
    }
    ghiNhan(ghep(truoc, sau))
  }

  // Dán: đọc theo kiểu số tiền đã định dạng rồi chèn vào chỗ đang chọn
  const dan = (e) => {
    const chuDan = e.clipboardData?.getData('text')
    if (chuDan == null) return
    e.preventDefault()
    const o = e.target
    const batDau = o.selectionStart ?? o.value.length
    const ketThuc = o.selectionEnd ?? o.value.length
    const truoc = chuSoThuan(o.value.slice(0, batDau))
    const sau = chuSoThuan(o.value.slice(ketThuc))
    const giua = chuSoThuan(boPhanLe(chuDan))
    ghiNhan(ghep(truoc + giua, sau))
  }

  return (
    <input ref={ref} type="text" inputMode="numeric" autoComplete="off" {...props}
      value={hienThi(giaTri)} onChange={doi} onPaste={dan} />
  )
}
