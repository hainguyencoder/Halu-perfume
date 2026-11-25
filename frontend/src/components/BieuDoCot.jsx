import { useEffect, useRef, useState } from 'react'

// Biểu đồ cột một chuỗi số (lát 11 – doanh thu theo ngày / tháng). Vẽ bằng SVG, không dùng thư viện.
// diem = [{ moc, giaTri, ... }]; nhanMoc(moc) = chữ dưới trục; nhanNgan(moc) = chữ ngắn khi nhiều cột;
// chuGiaTri(so) = định dạng đầy đủ; noiDungGoiY(diem) = nội dung khung gợi ý khi rê chuột / chạm.
// Cột ≤ 24px, đầu cột bo 4px, chân cột vuông trên đường 0; lưới mảnh, chỉ ghi số trên cột cao nhất.
const CAO = 240
const LE = { trai: 60, phai: 12, tren: 22, duoi: 28 }

export function soGon(so) {
  const a = Math.abs(so)
  const dau = so < 0 ? '−' : ''
  const gon = (x) => (Number.isInteger(x) ? String(x) : x.toFixed(1).replace('.', ','))
  if (a >= 1e9) return `${dau}${gon(a / 1e9)} tỷ`
  if (a >= 1e6) return `${dau}${gon(a / 1e6)} tr`
  if (a >= 1e3) return `${dau}${gon(a / 1e3)} N`
  return `${dau}${a}`
}

// Bước chia trục tròn: 1, 2, 5 × 10^n
function buocTron(khoang, soVach) {
  const tho = khoang / soVach
  const mu = 10 ** Math.floor(Math.log10(tho))
  const b = [1, 2, 5, 10].find((x) => x * mu >= tho)
  return b * mu
}

export default function BieuDoCot({ diem, nhanMoc, nhanNgan, chuGiaTri, noiDungGoiY, moTa }) {
  const khung = useRef(null)
  const [rong, setRong] = useState(640)
  const [chon, setChon] = useState(null)

  useEffect(() => {
    const el = khung.current
    if (!el) return undefined
    const ro = new ResizeObserver(([e]) => setRong(Math.max(280, Math.floor(e.contentRect.width))))
    ro.observe(el)
    return () => ro.disconnect()
  }, [])

  const giaTri = diem.map((d) => d.giaTri)
  const lonNhat = Math.max(0, ...giaTri)
  const nhoNhat = Math.min(0, ...giaTri)
  const buoc = buocTron(Math.max(lonNhat - nhoNhat, 1), 4)
  const tren = Math.max(buoc, Math.ceil(lonNhat / buoc) * buoc)
  const duoi = Math.floor(nhoNhat / buoc) * buoc
  const vach = []
  for (let v = duoi; v <= tren + buoc / 2; v += buoc) vach.push(v)

  const rongVe = rong - LE.trai - LE.phai
  const caoVe = CAO - LE.tren - LE.duoi
  const y = (v) => LE.tren + ((tren - v) / (tren - duoi)) * caoVe
  const bang = rongVe / Math.max(diem.length, 1)
  const rongCot = Math.max(1, Math.min(24, bang - 2))
  const moiNhan = Math.max(1, Math.ceil(diem.length / Math.max(1, Math.floor(rongVe / 56))))
  const iLonNhat = lonNhat > 0 ? giaTri.indexOf(lonNhat) : -1

  // Cột từ đường 0 lên (hoặc xuống khi âm), đầu cột bo 4px, chân vuông
  const duongCot = (i, v) => {
    const x0 = LE.trai + i * bang + (bang - rongCot) / 2
    const y0 = y(0)
    const y1 = y(v)
    const h = Math.abs(y0 - y1)
    if (h < 0.5) return null
    const r = Math.min(4, rongCot / 2, h)
    if (v >= 0) {
      return `M${x0},${y0} V${y1 + r} Q${x0},${y1} ${x0 + r},${y1} H${x0 + rongCot - r} Q${x0 + rongCot},${y1} ${x0 + rongCot},${y1 + r} V${y0} Z`
    }
    return `M${x0},${y0} V${y1 - r} Q${x0},${y1} ${x0 + r},${y1} H${x0 + rongCot - r} Q${x0 + rongCot},${y1} ${x0 + rongCot},${y1 - r} V${y0} Z`
  }

  const d = chon === null ? null : diem[chon]
  const xGoiY = chon === null ? 0 : LE.trai + (chon + 0.5) * bang
  const nam = (e) => {
    const r = e.currentTarget.getBoundingClientRect()
    const i = Math.floor((e.clientX - r.left - LE.trai) / bang)
    setChon(i >= 0 && i < diem.length ? i : null)
  }

  return (
    <div className="bieu-do-cot" ref={khung}>
      <svg width={rong} height={CAO} role="img" aria-label={moTa}
        onPointerMove={nam} onPointerDown={nam} onPointerLeave={() => setChon(null)}>
        {vach.map((v) => (
          <g key={v}>
            <line x1={LE.trai} x2={rong - LE.phai} y1={y(v)} y2={y(v)} className={v === 0 ? 'truc' : 'luoi'} />
            <text x={LE.trai - 8} y={y(v)} dy="0.32em" textAnchor="end" className="chu-truc">{soGon(v)}</text>
          </g>
        ))}
        {chon !== null && (
          <rect x={LE.trai + chon * bang} y={LE.tren} width={bang} height={caoVe} className="nen-chon" />
        )}
        {diem.map((p, i) => {
          const duong = duongCot(i, p.giaTri)
          return duong && <path key={p.moc} d={duong} className="cot" />
        })}
        {iLonNhat >= 0 && (
          <text x={LE.trai + (iLonNhat + 0.5) * bang} y={y(lonNhat) - 6} textAnchor="middle" className="chu-dinh">
            {soGon(lonNhat)}
          </text>
        )}
        {diem.map((p, i) => (i % moiNhan === 0 ? (
          <text key={p.moc} x={LE.trai + (i + 0.5) * bang} y={CAO - 8} textAnchor="middle" className="chu-truc">
            {moiNhan > 1 || diem.length > 12 ? nhanNgan(p.moc) : nhanMoc(p.moc)}
          </text>
        ) : null))}
      </svg>
      {d && (
        <div className="goi-y-bieu-do" style={{ left: Math.min(Math.max(xGoiY, 90), rong - 90), top: 4 }}>
          <strong>{nhanMoc(d.moc)}</strong>
          <span>{chuGiaTri(d.giaTri)}</span>
          {noiDungGoiY && noiDungGoiY(d)}
        </div>
      )}
    </div>
  )
}
