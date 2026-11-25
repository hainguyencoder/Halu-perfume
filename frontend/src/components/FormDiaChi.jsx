import { useState } from 'react'
import ONhap from './ONhap.jsx'
import { docLoi } from '../utils/loi.js'

const TRONG = { nguoiNhan: '', soDienThoai: '', tinhThanh: '', phuongXa: '', diaChiChiTiet: '', macDinh: false }

// Form thêm / sửa một địa chỉ giao hàng (sổ địa chỉ, trang đặt hàng): gõ tay tỉnh / thành, phường / xã, số nhà.
// onLuu(duLieu) gọi API và trả về địa chỉ đã lưu; lỗi từ backend hiện ngay dưới từng ô.
export default function FormDiaChi({ banDau, onLuu, onHuy, nutLuu = 'Lưu địa chỉ', hienMacDinh = true }) {
  const [form, setForm] = useState(() => ({ ...TRONG, ...banDau }))
  const [loi, setLoi] = useState(null)
  const [dangGui, setDangGui] = useState(false)

  const doi = (truong) => (e) => setForm({ ...form, [truong]: e.target.type === 'checkbox' ? e.target.checked : e.target.value })

  const gui = async (e) => {
    e.preventDefault()
    setLoi(null)
    setDangGui(true)
    try {
      await onLuu({
        nguoiNhan: form.nguoiNhan, soDienThoai: form.soDienThoai, tinhThanh: form.tinhThanh, phuongXa: form.phuongXa,
        diaChiChiTiet: form.diaChiChiTiet, macDinh: form.macDinh,
      })
    } catch (err) {
      setLoi(docLoi(err))
    } finally {
      setDangGui(false)
    }
  }

  const c = loi?.chiTiet || {}
  return (
    <form className="form-dia-chi" onSubmit={gui} noValidate>
      {loi && <p className="thong-bao loi">{c.diaChi || loi.thongBao}</p>}
      <div className="luoi-2">
        <ONhap nhan="Người nhận" value={form.nguoiNhan} loi={c.nguoiNhan} autoComplete="name"
          onChange={doi('nguoiNhan')} />
        <ONhap nhan="Số điện thoại" type="tel" value={form.soDienThoai} loi={c.soDienThoai} autoComplete="tel"
          onChange={doi('soDienThoai')} />
        <ONhap nhan="Tỉnh / thành phố" value={form.tinhThanh} loi={c.tinhThanh} placeholder="Ví dụ: TP. Hồ Chí Minh"
          onChange={doi('tinhThanh')} />
        <ONhap nhan="Phường / xã" value={form.phuongXa} loi={c.phuongXa} placeholder="Ví dụ: Phường Bến Thành"
          onChange={doi('phuongXa')} />
      </div>
      <ONhap nhan="Số nhà, tên đường" value={form.diaChiChiTiet} loi={c.diaChiChiTiet} autoComplete="street-address"
        placeholder="Ví dụ: 12 Lê Lợi" onChange={doi('diaChiChiTiet')} />
      {hienMacDinh && (
        <label className="o-tick">
          <input type="checkbox" checked={!!form.macDinh} onChange={doi('macDinh')} /> Đặt làm địa chỉ mặc định
        </label>
      )}
      <div className="nhom-nut">
        <button type="submit" disabled={dangGui}>{dangGui ? 'Đang lưu…' : nutLuu}</button>
        {onHuy && <button type="button" className="nut-phu" onClick={onHuy} disabled={dangGui}>Hủy</button>}
      </div>
    </form>
  )
}
