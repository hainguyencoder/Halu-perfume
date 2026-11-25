import { useState } from 'react'

// (Lát 9 nâng cấp 2026-11-20) Tài khoản khách muốn nhận tiền hoàn: ngân hàng, số tài khoản, chủ tài khoản và / hoặc ảnh mã QR.
// y = YeuCauDoiTraResponse. chepDuoc = hiện nút "Chép" (trang nhân viên, để dán vào app ngân hàng).
// Không có thông tin nào thì không hiện gì.
export default function TaiKhoanNhanHoan({ y, chepDuoc = false }) {
  const [daChep, setDaChep] = useState(null)
  if (!y.soTaiKhoanNhan && !y.anhQrNhan) return null

  const chep = (giaTri, ten) => {
    navigator.clipboard?.writeText(String(giaTri)).then(() => setDaChep(ten)).catch(() => {})
  }
  const nutChep = (giaTri, ten) => chepDuoc && (
    <button type="button" className="nut-phu" onClick={() => chep(giaTri, ten)}>{daChep === ten ? 'Đã chép' : 'Chép'}</button>
  )

  return (
    <div className="tk-nhan-hoan">
      {y.soTaiKhoanNhan && (
        <dl className="thong-tin-ck">
          <dt>Ngân hàng</dt><dd>{y.nganHangNhan}</dd>
          <dt>Số tài khoản</dt><dd><strong>{y.soTaiKhoanNhan}</strong> {nutChep(y.soTaiKhoanNhan, 'stk')}</dd>
          <dt>Chủ tài khoản</dt><dd>{y.chuTaiKhoanNhan} {nutChep(y.chuTaiKhoanNhan, 'chu')}</dd>
        </dl>
      )}
      {y.anhQrNhan && (
        <a href={y.anhQrNhan} target="_blank" rel="noreferrer" title="Mở ảnh mã QR">
          <img src={y.anhQrNhan} alt="Mã QR tài khoản nhận tiền hoàn" className="anh-doi-tra anh-qr-nhan" />
        </a>
      )}
    </div>
  )
}
