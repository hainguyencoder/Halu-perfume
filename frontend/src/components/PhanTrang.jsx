import { MuiTenPhai, MuiTenTrai } from './BieuTuong.jsx'

// Nút chuyển trang; trang đếm từ 0 giống backend. Kiểu Figma: mũi tên hai đầu, "Trang x / y" ở giữa.
export default function PhanTrang({ trang, tongTrang, doiTrang }) {
  if (!tongTrang || tongTrang <= 1) return null
  return (
    <nav className="phan-trang" aria-label="Phân trang">
      <button type="button" className="nut-mui-ten" disabled={trang <= 0} onClick={() => doiTrang(trang - 1)}
        aria-label="Trang trước">
        <MuiTenTrai co={28} />
      </button>
      <span>Trang {trang + 1} / {tongTrang}</span>
      <button type="button" className="nut-mui-ten" disabled={trang >= tongTrang - 1} onClick={() => doiTrang(trang + 1)}
        aria-label="Trang sau">
        <MuiTenPhai co={28} />
      </button>
    </nav>
  )
}
