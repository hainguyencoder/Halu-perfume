import { DauTich } from './BieuTuong.jsx'

// UI-5: thanh bước mua hàng ở giỏ hàng, đặt hàng, đặt thành công: Giỏ hàng → Đặt hàng → Hoàn tất
const BUOC = ['Giỏ hàng', 'Đặt hàng', 'Hoàn tất']

export default function BuocMuaHang({ buoc }) {
  return (
    <ol className="buoc-mua" aria-label="Các bước mua hàng">
      {BUOC.map((ten, i) => (
        <li key={ten} className={i < buoc ? 'xong' : i === buoc ? 'hien-tai' : ''} aria-current={i === buoc ? 'step' : undefined}>
          <span className="buoc-so" aria-hidden="true">{i < buoc ? <DauTich co={16} /> : i + 1}</span>
          {ten}
        </li>
      ))}
    </ol>
  )
}
