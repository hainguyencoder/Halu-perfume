import { Fragment, useEffect, useRef, useState } from 'react'
import axiosClient from '../../api/axiosClient.js'
import AnhLink from '../../components/AnhLink.jsx'
import ONhap from '../../components/ONhap.jsx'
import PhanTrang from '../../components/PhanTrang.jsx'
import { docLoi } from '../../utils/loi.js'
import { useHopThoai } from '../../store/HopThoaiContext.jsx'

const TRONG = { ten: '', quocGia: '', logo: '' }
const SO_MOI_TRANG = 10
const SO_COT = 5

// Các ô nhập dùng chung cho khung thêm (trên cùng) và khung sửa (mở dưới từng dòng)
function OThuongHieu({ form, setForm, loi, tuDongFocus }) {
  const c = loi?.chiTiet || {}
  return (
    <>
      <ONhap nhan="Tên thương hiệu" value={form.ten} loi={c.ten} autoFocus={tuDongFocus}
        onChange={(e) => setForm({ ...form, ten: e.target.value })} />
      <ONhap nhan="Quốc gia" value={form.quocGia} loi={c.quocGia}
        onChange={(e) => setForm({ ...form, quocGia: e.target.value })} />
      <ONhap nhan="Link logo (ảnh trên web, bỏ trống nếu chưa có)" type="url" inputMode="url"
        placeholder="https://…/logo.png" value={form.logo} loi={c.logo}
        onChange={(e) => setForm({ ...form, logo: e.target.value })} />
      {form.logo.trim() && (
        <div className="o-logo" aria-label="Xem trước logo"><AnhLink src={form.logo.trim()} alt="Xem trước logo" /></div>
      )}
    </>
  )
}

// Chủ cửa hàng thêm / sửa / xóa thương hiệu, logo là link ảnh trên web (UC12). Thương hiệu còn sản phẩm thì không xóa được.
// Danh sách phân trang, lọc theo quốc gia. Bấm "Sửa" mở khung sửa ngay dưới dòng đó (không phải cuộn lên đầu trang).
export default function QuanLyThuongHieu() {
  const { xacNhan } = useHopThoai()
  const [ketQua, setKetQua] = useState(null)
  const [dieuKien, setDieuKien] = useState({ quocGia: '', trang: 0 })
  const [dsQuocGia, setDsQuocGia] = useState([])
  const [loi, setLoi] = useState(null) // lỗi tải danh sách / xóa
  const [thongBao, setThongBao] = useState(null)

  // Khung thêm mới (trên cùng)
  const [formThem, setFormThem] = useState(TRONG)
  const [loiThem, setLoiThem] = useState(null)

  // Khung sửa (mở dưới dòng đang sửa)
  const [dangSua, setDangSua] = useState(null) // id thương hiệu đang mở khung sửa
  const [formSua, setFormSua] = useState(TRONG)
  const [loiSua, setLoiSua] = useState(null)
  const [dangLuuSua, setDangLuuSua] = useState(false)
  const [vuaLuu, setVuaLuu] = useState(null) // id vừa lưu xong, hiện nhãn "Đã lưu" một lúc
  const hetGioVuaLuu = useRef(null)

  const tai = () => {
    const params = { trang: dieuKien.trang, kichThuoc: SO_MOI_TRANG }
    if (dieuKien.quocGia) params.quocGia = dieuKien.quocGia
    axiosClient.get('/quan-tri/thuong-hieu', { params })
      .then(({ data }) => {
        // Xóa hết thương hiệu của trang cuối thì lùi về trang trước
        if (data.noiDung.length === 0 && dieuKien.trang > 0) {
          setDieuKien((d) => ({ ...d, trang: Math.max(0, data.tongTrang - 1) }))
          return
        }
        setKetQua(data)
      })
      .catch((err) => setLoi(docLoi(err)))
    // Thêm / sửa có thể làm xuất hiện hoặc mất một quốc gia trong ô lọc
    axiosClient.get('/quan-tri/thuong-hieu/quoc-gia')
      .then(({ data }) => {
        setDsQuocGia(data)
        // Quốc gia đang lọc không còn thương hiệu nào (vừa sửa / xóa) thì bỏ lọc
        const q = dieuKien.quocGia.toLowerCase()
        if (q && !data.some((x) => x.toLowerCase() === q)) setDieuKien({ quocGia: '', trang: 0 })
      })
      .catch(() => {})
  }

  // eslint-disable-next-line react-hooks/exhaustive-deps
  useEffect(() => { tai() }, [dieuKien])
  useEffect(() => () => clearTimeout(hetGioVuaLuu.current), [])

  const dongSua = () => {
    setDangSua(null)
    setLoiSua(null)
  }

  // Đổi trang / bộ lọc thì đóng khung sửa (dòng đó có thể không còn trên trang)
  const doiDieuKien = (moi) => {
    dongSua()
    setDieuKien(moi)
  }

  const them = async (e) => {
    e.preventDefault()
    setLoiThem(null)
    setThongBao(null)
    try {
      await axiosClient.post('/quan-tri/thuong-hieu', formThem)
      setThongBao(`Đã thêm thương hiệu ${formThem.ten.trim()}`)
      setFormThem(TRONG)
      tai()
    } catch (err) {
      setLoiThem(docLoi(err))
    }
  }

  // Bấm "Sửa" lần nữa (hoặc sửa dòng khác) thì đóng / chuyển khung
  const moSua = (th) => {
    if (dangSua === th.id) {
      dongSua()
      return
    }
    setDangSua(th.id)
    setFormSua({ ten: th.ten, quocGia: th.quocGia || '', logo: th.logo || '' })
    setLoiSua(null)
    setThongBao(null)
  }

  const luuSua = async (e) => {
    e.preventDefault()
    setLoiSua(null)
    setDangLuuSua(true)
    try {
      await axiosClient.put(`/quan-tri/thuong-hieu/${dangSua}`, formSua)
      const id = dangSua
      dongSua()
      setVuaLuu(id)
      clearTimeout(hetGioVuaLuu.current)
      hetGioVuaLuu.current = setTimeout(() => setVuaLuu(null), 3000)
      tai()
    } catch (err) {
      setLoiSua(docLoi(err))
    } finally {
      setDangLuuSua(false)
    }
  }

  const xoa = async (th) => {
    if (!(await xacNhan({ tieuDe: 'Xóa thương hiệu?', noiDung: `Thương hiệu "${th.ten}" sẽ bị xóa.`, nutDongY: 'Xóa', nguyHiem: true }))) return
    setLoi(null)
    setThongBao(null)
    try {
      const { data } = await axiosClient.delete(`/quan-tri/thuong-hieu/${th.id}`)
      setThongBao(data.thongBao)
      if (dangSua === th.id) dongSua()
      tai()
    } catch (err) {
      setLoi(docLoi(err))
    }
  }

  return (
    <div className="trang-quan-tri">
      <h1>Thương hiệu</h1>
      {thongBao && <p className="thong-bao thanh-cong">{thongBao}</p>}
      {loi && <p className="thong-bao loi">{loi.thongBao}</p>}

      <form className="form-ngang" onSubmit={them} noValidate aria-label="Thêm thương hiệu">
        {loiThem && <p className="thong-bao loi form-ngang-loi">{loiThem.thongBao}</p>}
        <OThuongHieu form={formThem} setForm={setFormThem} loi={loiThem} />
        <div className="nhom-nut">
          <button type="submit">Thêm</button>
        </div>
      </form>

      <div className="bo-loc">
        <select value={dieuKien.quocGia} aria-label="Lọc theo quốc gia"
          onChange={(e) => doiDieuKien({ quocGia: e.target.value, trang: 0 })}>
          <option value="">Mọi quốc gia</option>
          {dsQuocGia.map((q) => <option key={q} value={q}>{q}</option>)}
        </select>
        {dieuKien.quocGia && (
          <button type="button" className="nut-phu" onClick={() => doiDieuKien({ quocGia: '', trang: 0 })}>
            Xóa bộ lọc
          </button>
        )}
      </div>

      {!ketQua ? <p>Đang tải…</p> : (
        <>
          <p>{ketQua.tongSo} thương hiệu{dieuKien.quocGia && ` · ${dieuKien.quocGia}`}</p>
          <div className="bang-cuon co-khung-sua">
            <table className="bang">
              <thead>
                <tr><th>Logo</th><th>Tên</th><th>Quốc gia</th><th>Số sản phẩm</th><th></th></tr>
              </thead>
              <tbody>
                {ketQua.noiDung.length === 0 && (
                  <tr><td colSpan={SO_COT} className="trong">
                    {dieuKien.quocGia ? 'Không có thương hiệu nào của quốc gia này' : 'Chưa có thương hiệu'}
                  </td></tr>
                )}
                {ketQua.noiDung.map((th) => {
                  const mo = dangSua === th.id
                  return (
                    <Fragment key={th.id}>
                      <tr className={mo ? 'dang-sua' : ''}>
                        <td><div className="o-logo"><AnhLink src={th.logo} alt={th.ten} /></div></td>
                        <td>
                          {th.ten}
                          {vuaLuu === th.id && <span className="nhan xanh nhan-vua-luu">Đã lưu</span>}
                        </td>
                        <td>{th.quocGia || '—'}</td>
                        <td>{th.soSanPham}</td>
                        <td className="nhom-nut">
                          <button type="button" className={mo ? 'nut-phu dang-mo' : 'nut-phu'} onClick={() => moSua(th)}
                            aria-expanded={mo} aria-controls={`sua-th-${th.id}`}>
                            {mo ? 'Đóng ▴' : 'Sửa ▾'}
                          </button>
                          <button type="button" className="nut-phu nut-nguy-hiem" onClick={() => xoa(th)}
                            disabled={th.soSanPham > 0} title={th.soSanPham > 0 ? 'Thương hiệu còn sản phẩm' : ''}>
                            Xóa
                          </button>
                        </td>
                      </tr>
                      {mo && (
                        <tr className="hang-sua" id={`sua-th-${th.id}`}>
                          <td colSpan={SO_COT}>
                            <form className="form-ngang form-sua-dong" onSubmit={luuSua} noValidate
                              aria-label={`Sửa thương hiệu ${th.ten}`}
                              onKeyDown={(e) => { if (e.key === 'Escape') dongSua() }}>
                              {loiSua && <p className="thong-bao loi form-ngang-loi">{loiSua.thongBao}</p>}
                              <OThuongHieu form={formSua} setForm={setFormSua} loi={loiSua} tuDongFocus />
                              <div className="nhom-nut">
                                <button type="submit" disabled={dangLuuSua}>{dangLuuSua ? 'Đang lưu…' : 'Lưu'}</button>
                                <button type="button" className="nut-phu" onClick={dongSua}>Hủy</button>
                              </div>
                            </form>
                          </td>
                        </tr>
                      )}
                    </Fragment>
                  )
                })}
              </tbody>
            </table>
          </div>
          <PhanTrang trang={ketQua.trang} tongTrang={ketQua.tongTrang}
            doiTrang={(trang) => doiDieuKien({ ...dieuKien, trang })} />
        </>
      )}
    </div>
  )
}
