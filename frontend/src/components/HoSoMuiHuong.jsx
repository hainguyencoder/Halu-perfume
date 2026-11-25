import { useState } from 'react'
import { BongTuyet, CaiO, ChoiNon, DongHo, LaPhong, MatTrang, MatTroi, SongToa } from './BieuTuong.jsx'
import { dinhDangMet, mauMuiHuong, moTaLuuHuong, moTaToaHuong } from '../utils/muiHuong.js'

// Mùa / thời điểm: biểu tượng, nhãn, màu thanh (gần với Fragrantica)
const THOI_DIEM = [
  { khoa: 'muaDong', ten: 'Đông', BieuTuong: BongTuyet, mau: '#7CC8E8' },
  { khoa: 'muaXuan', ten: 'Xuân', BieuTuong: ChoiNon, mau: '#8FD37A' },
  { khoa: 'muaHe', ten: 'Hè', BieuTuong: CaiO, mau: '#F07C74' },
  { khoa: 'muaThu', ten: 'Thu', BieuTuong: LaPhong, mau: '#F2A851' },
  { khoa: 'banNgay', ten: 'Ngày', BieuTuong: MatTroi, mau: '#F2D45C' },
  { khoa: 'banDem', ten: 'Đêm', BieuTuong: MatTrang, mau: '#3A5A8C' },
]

// (UI-3 nâng cấp 2026-11-24) Thẻ "hồ sơ mùi hương" dọc cạnh phần mua (giống web tham khảo): logo hãng, mùi hương chính
// (thanh màu dài theo độ mạnh), lưới 4 cột Đông · Xuân · Hè · Thu / Ngày · Đêm · Lưu · Toả. Dữ liệu quản trị nhập tay.
export default function HoSoMuiHuong({ hoSo, thuongHieu }) {
  const [loiLogo, setLoiLogo] = useState(false)
  if (!hoSo) return null
  const mui = [...(hoSo.muiHuongChinh || [])].sort((a, b) => b.doManh - a.doManh)
  const o = THOI_DIEM.filter((t) => hoSo[t.khoa] != null).map(({ khoa, ten, BieuTuong, mau }) => (
    <li key={khoa} title={`${ten}: ${hoSo[khoa]}/100`}>
      <BieuTuong co={26} />
      <span>{ten}</span>
      <span className="hsm-thanh" role="img" aria-label={`${ten}: ${hoSo[khoa]} trên 100`}>
        <span style={{ width: `${hoSo[khoa]}%`, background: mau }} />
      </span>
    </li>
  ))
  if (hoSo.luuHuongGio != null) {
    o.push(
      <li key="luu" title={`Lưu hương: ${moTaLuuHuong(hoSo.luuHuongGio)}`}>
        <DongHo co={26} />
        <span>Lưu</span>
        <strong>~{hoSo.luuHuongGio} giờ</strong>
      </li>,
    )
  }
  if (hoSo.toaHuongMet != null) {
    o.push(
      <li key="toa" title={`Toả hương: ${moTaToaHuong(hoSo.toaHuongMet)}`}>
        <SongToa co={26} />
        <span>Toả</span>
        <strong>~{dinhDangMet(hoSo.toaHuongMet)} mét</strong>
      </li>,
    )
  }
  if (mui.length === 0 && o.length === 0) return null

  return (
    <aside className="ho-so-mui" aria-label="Hồ sơ mùi hương">
      {thuongHieu?.logo && !loiLogo && (
        <div className="hsm-logo">
          <img src={thuongHieu.logo} alt={thuongHieu.ten} onError={() => setLoiLogo(true)} />
        </div>
      )}
      <div className="hsm-than">
        {mui.length > 0 && (
          <div className="hsm-mui">
            <h2>Mùi hương chính</h2>
            <ul>
              {mui.map((m) => {
                const mau = mauMuiHuong(m.ten)
                return (
                  <li key={m.ten}>
                    <span className="hsm-thanh-mui" title={`${m.ten}: độ mạnh ${m.doManh}/100`}
                      style={{ width: `${Math.max(m.doManh, 40)}%`, background: mau.nen, color: mau.chu }}>
                      {m.ten}
                    </span>
                  </li>
                )
              })}
            </ul>
          </div>
        )}
        {o.length > 0 && <ul className="hsm-luoi" aria-label="Hợp dùng khi, độ lưu và toả hương">{o}</ul>}
      </div>
    </aside>
  )
}

/** Thẻ có hiện logo hãng không (để phần thông tin bên cạnh khỏi lặp logo). */
export const coTheHoSo = (hoSo) => Boolean(hoSo && ((hoSo.muiHuongChinh || []).length > 0
  || ['muaDong', 'muaXuan', 'muaHe', 'muaThu', 'banNgay', 'banDem', 'luuHuongGio', 'toaHuongMet'].some((k) => hoSo[k] != null)))
