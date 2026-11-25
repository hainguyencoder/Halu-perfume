import { Fragment } from 'react'
import { Link } from 'react-router-dom'

// Breadcrumb trang khách: "Trang chủ / … / trang hiện tại". muc = [{ nhan, den? }], mục cuối (không có `den`) là trang đang xem.
export default function DuongDan({ muc }) {
  const ds = [{ nhan: 'Trang chủ', den: '/' }, ...muc]
  return (
    <nav className="duong-dan" aria-label="Vị trí trang">
      {ds.map((m, i) => (
        <Fragment key={i}>
          {i > 0 && <span aria-hidden="true">/</span>}
          {m.den && i < ds.length - 1
            ? <Link to={m.den}>{m.nhan}</Link>
            : <span aria-current={i === ds.length - 1 ? 'page' : undefined}>{m.nhan}</span>}
        </Fragment>
      ))}
    </nav>
  )
}
