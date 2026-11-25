// Khung xám nhấp nháy thay chữ "Đang tải…" ở các trang khách (UI-M nâng cấp 2026-11-24).
// kieu: 'the' (lưới thẻ sản phẩm) · 'dai' (dải thẻ trượt ngang trang chủ) · 'dong' (dòng bảng / danh sách)
//       · 'chu' (khối chữ) · 'chi-tiet' (ảnh + khối chữ của trang chi tiết sản phẩm)
// Trang quản trị vẫn dùng chữ "Đang tải…".
function TheCho() {
  return (
    <div className="kc-the" aria-hidden="true">
      <span className="kc kc-anh" />
      <span className="kc kc-dong ngan" />
      <span className="kc kc-dong" />
      <span className="kc kc-dong vua" />
    </div>
  )
}

function KhoiChu({ soDong = 4 }) {
  return (
    <div className="kc-khoi-chu" aria-hidden="true">
      <span className="kc kc-dong tieu-de" />
      {Array.from({ length: soDong }, (_, i) => (
        <span key={i} className={`kc kc-dong ${i === soDong - 1 ? 'vua' : ''}`} />
      ))}
    </div>
  )
}

export default function KhungCho({ kieu = 'chu', soLuong }) {
  let noiDung
  if (kieu === 'the' || kieu === 'dai') {
    const so = soLuong ?? (kieu === 'dai' ? 4 : 8)
    noiDung = (
      <div className={kieu === 'the' ? 'luoi-san-pham' : 'kc-dai'}>
        {Array.from({ length: so }, (_, i) => <TheCho key={i} />)}
      </div>
    )
  } else if (kieu === 'dong') {
    noiDung = (
      <div className="kc-ds-dong" aria-hidden="true">
        {Array.from({ length: soLuong ?? 3 }, (_, i) => (
          <div key={i} className="kc-dong-bang">
            <span className="kc kc-vuong" />
            <span className="kc-cot">
              <span className="kc kc-dong vua" />
              <span className="kc kc-dong ngan" />
            </span>
            <span className="kc kc-dong kc-gia" />
          </div>
        ))}
      </div>
    )
  } else if (kieu === 'chi-tiet') {
    noiDung = (
      <div className="kc-chi-tiet" aria-hidden="true">
        <span className="kc kc-anh" />
        <KhoiChu soDong={6} />
      </div>
    )
  } else {
    noiDung = <KhoiChu soDong={soLuong ?? 4} />
  }
  return (
    <div className="khung-cho" role="status">
      <span className="an-chu">Đang tải…</span>
      {noiDung}
    </div>
  )
}
