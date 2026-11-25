import { useEffect, useState } from 'react'

// Ảnh lấy từ link trên web (logo thương hiệu, ảnh sản phẩm ở trang quản trị).
// Link hỏng / web nguồn chặn thì hiện chữ thay vì ảnh vỡ, để người nhập biết mà thay link.
// no-referrer: nhiều web chặn ảnh khi thấy trang khác nhúng (kiểm tra Referer).
export default function AnhLink({ src, alt = '', chuTrong = 'Chưa có' }) {
  const [hong, setHong] = useState(false)
  useEffect(() => { setHong(false) }, [src])
  if (!src) return <span>{chuTrong}</span>
  if (hong) return <span className="loi" title={src}>Lỗi ảnh</span>
  return <img src={src} alt={alt} referrerPolicy="no-referrer" onError={() => setHong(true)} />
}
