import { Sao } from './BieuTuong.jsx'

// Hiện số sao (chỉ xem). diem có thể lẻ (4.5): lớp sao đặc được cắt theo phần trăm, đè lên lớp sao viền.
export function SoSao({ diem, nho }) {
  const phanTram = Math.max(0, Math.min(5, diem || 0)) * 20
  const nam = [0, 1, 2, 3, 4]
  return (
    <span className={`so-sao ${nho ? 'nho' : ''}`} role="img" aria-label={`${diem ?? 0} trên 5 sao`}>
      <span className="sao-nen">{nam.map((i) => <Sao key={i} co="1em" />)}</span>
      <span className="sao-to" style={{ width: `${phanTram}%` }}>{nam.map((i) => <Sao key={i} co="1em" />)}</span>
    </span>
  )
}

// Chọn số sao khi viết đánh giá: 5 nút, dùng được bằng bàn phím.
const NHAN_SAO = ['', 'Rất tệ', 'Chưa hài lòng', 'Bình thường', 'Hài lòng', 'Rất hài lòng']

export function ChonSao({ giaTri, onDoi, disabled }) {
  return (
    <div className="chon-sao" role="radiogroup" aria-label="Số sao">
      {[1, 2, 3, 4, 5].map((s) => (
        <button key={s} type="button" role="radio" aria-checked={giaTri === s} disabled={disabled}
          className={s <= giaTri ? 'sang' : ''} onClick={() => onDoi(s)} title={NHAN_SAO[s]} aria-label={`${s} sao`}>
          <Sao co="1em" />
        </button>
      ))}
      <span className="goi-y">{NHAN_SAO[giaTri] || 'Chọn số sao'}</span>
    </div>
  )
}
