import { useEffect, useState } from 'react'
import axiosClient from '../api/axiosClient.js'
import { dinhDangTien } from '../utils/sanPham.js'

// Lát 5 nâng cấp (2026-11-20): gợi ý mã giảm giá công khai cho tạm tính đang mua.
// Dùng ở giỏ hàng (motDong), trang đặt hàng và form đơn tại quầy (danh sách có nút "Dùng").
// Không tự áp mã: bấm "Dùng" thì gọi onDung(ma), trang gọi tự kiểm tra / áp mã như khi gõ tay.
export default function GoiYMaGiamGia({ tamTinh, maDangDung, onDung, motDong = false, dangBan = false }) {
  const [ds, setDs] = useState([])

  useEffect(() => {
    if (!tamTinh || tamTinh <= 0) { setDs([]); return undefined }
    let huy = false
    const hen = setTimeout(() => {
      axiosClient.get('/ma-giam-gia/goi-y', { params: { tamTinh } })
        .then(({ data }) => { if (!huy) setDs(data) })
        .catch(() => { if (!huy) setDs([]) })
    }, 300)
    return () => { huy = true; clearTimeout(hen) }
  }, [tamTinh])

  if (ds.length === 0) return null

  // Giỏ hàng: một dòng – mã tốt nhất dùng được, hoặc mã gần đạt nhất
  if (motDong) {
    const tot = ds.find((g) => g.duDieuKien)
    const gan = ds.find((g) => !g.duDieuKien)
    return (
      <p className="goi-y-ma-dong">
        {tot ? (
          <>Có mã <strong className="the-ma-nho">{tot.ma}</strong> giảm {dinhDangTien(tot.giamDuKien)} cho đơn này – nhập ở bước đặt hàng.</>
        ) : (
          <>Mua thêm <strong>{dinhDangTien(gan.conThieu)}</strong> để dùng mã <strong className="the-ma-nho">{gan.ma}</strong> ({gan.moTa.toLowerCase()}).</>
        )}
      </p>
    )
  }

  return (
    <div className="goi-y-ma">
      <p className="goi-y-ma-tieu-de">Mã giảm giá có thể dùng</p>
      <ul>
        {ds.map((g) => {
          const dangDung = maDangDung === g.ma
          return (
            <li key={g.ma} className={`${g.duDieuKien ? '' : 'chua-du'} ${dangDung ? 'dang-dung' : ''}`}>
              <div className="goi-y-ma-noi-dung">
                <span>
                  <strong className="the-ma-nho">{g.ma}</strong>
                  {g.totNhat && <span className="nhan xanh">Tiết kiệm nhất</span>}
                </span>
                <small>{g.moTa}</small>
                {g.duDieuKien
                  ? <small className="con-hang">Giảm {dinhDangTien(g.giamDuKien)} cho đơn này</small>
                  : <small className="goi-y">Mua thêm {dinhDangTien(g.conThieu)} để dùng</small>}
              </div>
              {g.duDieuKien && (dangDung
                ? <span className="goi-y-ma-dang-dung">Đang dùng</span>
                : <button type="button" className="nut-phu" disabled={dangBan} onClick={() => onDung(g.ma)}>Dùng</button>)}
            </li>
          )
        })}
      </ul>
    </div>
  )
}
