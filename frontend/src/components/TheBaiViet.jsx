import { Link } from 'react-router-dom'
import { dinhDangNgay } from '../utils/donHang.js'

// Thẻ bài viết theo frame "Blogs collection" (UI-4): ảnh vuông, tiêu đề, tóm tắt, nút "Đọc tiếp".
// Bài chưa có ảnh bìa: ô navy có chữ HALU ánh bạc.
export default function TheBaiViet({ bai, capTieuDe: TieuDe = 'h3' }) {
  const den = `/bai-viet/${bai.slug}`
  return (
    <article className="the-bv">
      <Link to={den} className="the-bv-anh" tabIndex={-1} aria-hidden="true">
        {bai.anhBia
          ? <img src={bai.anhBia} alt="" loading="lazy" />
          : <span className="the-bv-anh-trong"><span className="logo">HALU</span></span>}
      </Link>
      <small>{dinhDangNgay(bai.ngayDang?.slice(0, 10))}</small>
      <TieuDe className="the-bv-tieu-de"><Link to={den}>{bai.tieuDe}</Link></TieuDe>
      <p>{bai.tomTat}</p>
      <Link to={den} className="nut-phu" aria-hidden="true" tabIndex={-1}>Đọc tiếp</Link>
    </article>
  )
}
