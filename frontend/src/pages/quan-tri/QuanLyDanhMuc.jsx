import { useEffect, useState } from 'react'
import axiosClient from '../../api/axiosClient.js'
import ONhap from '../../components/ONhap.jsx'
import { docLoi } from '../../utils/loi.js'
import { useHopThoai } from '../../store/HopThoaiContext.jsx'

const TRONG = { ten: '', slug: '', thuTu: 0, choPhepDoiTra: true }

// Chủ cửa hàng thêm / sửa / xóa danh mục (UC12). Danh mục còn sản phẩm thì không xóa được.
// Lát 13: bỏ tick "Cho phép đổi trả" ở danh mục Chiết – hàng thuộc danh mục đó không đổi trả được.
export default function QuanLyDanhMuc() {
  const { xacNhan } = useHopThoai()
  const [danhSach, setDanhSach] = useState(null)
  const [form, setForm] = useState(TRONG)
  const [dangSua, setDangSua] = useState(null) // id danh mục đang sửa, null = thêm mới
  const [loi, setLoi] = useState(null)
  const [thongBao, setThongBao] = useState(null)

  const tai = () => axiosClient.get('/quan-tri/danh-muc')
    .then(({ data }) => setDanhSach(data))
    .catch((err) => setLoi(docLoi(err)))

  useEffect(() => { tai() }, [])

  const batDauSua = (dm) => {
    setDangSua(dm.id)
    setForm({ ten: dm.ten, slug: dm.slug, thuTu: dm.thuTu, choPhepDoiTra: dm.choPhepDoiTra })
    setLoi(null)
    setThongBao(null)
  }

  const huySua = () => {
    setDangSua(null)
    setForm(TRONG)
    setLoi(null)
  }

  const luu = async (e) => {
    e.preventDefault()
    setLoi(null)
    setThongBao(null)
    const duLieu = { ...form, thuTu: form.thuTu === '' ? 0 : Number(form.thuTu) }
    try {
      if (dangSua) {
        await axiosClient.put(`/quan-tri/danh-muc/${dangSua}`, duLieu)
        setThongBao('Đã lưu danh mục')
      } else {
        await axiosClient.post('/quan-tri/danh-muc', duLieu)
        setThongBao('Đã thêm danh mục')
      }
      huySua()
      tai()
    } catch (err) {
      setLoi(docLoi(err))
    }
  }

  const xoa = async (dm) => {
    if (!(await xacNhan({ tieuDe: 'Xóa danh mục?', noiDung: `Danh mục "${dm.ten}" sẽ bị xóa.`, nutDongY: 'Xóa', nguyHiem: true }))) return
    setLoi(null)
    setThongBao(null)
    try {
      const { data } = await axiosClient.delete(`/quan-tri/danh-muc/${dm.id}`)
      setThongBao(data.thongBao)
      if (dangSua === dm.id) huySua()
      tai()
    } catch (err) {
      setLoi(docLoi(err))
    }
  }

  const c = loi?.chiTiet || {}
  return (
    <div className="trang-quan-tri">
      <h1>Danh mục</h1>
      {thongBao && <p className="thong-bao thanh-cong">{thongBao}</p>}
      {loi && <p className="thong-bao loi">{loi.thongBao}</p>}

      <form className="form-ngang" onSubmit={luu} noValidate>
        <ONhap nhan="Tên danh mục" value={form.ten} loi={c.ten}
          onChange={(e) => setForm({ ...form, ten: e.target.value })} />
        <ONhap nhan="Slug (bỏ trống để tự tạo)" value={form.slug} loi={c.slug}
          onChange={(e) => setForm({ ...form, slug: e.target.value })} />
        <ONhap nhan="Thứ tự" type="number" min="0" value={form.thuTu} loi={c.thuTu}
          onChange={(e) => setForm({ ...form, thuTu: e.target.value })} />
        <label className="o-tick" title="Bỏ tick với danh mục hàng chiết: khách không gửi đổi trả được">
          <input type="checkbox" checked={form.choPhepDoiTra}
            onChange={(e) => setForm({ ...form, choPhepDoiTra: e.target.checked })} />
          Cho phép đổi trả
        </label>
        <div className="nhom-nut">
          <button type="submit">{dangSua ? 'Lưu' : 'Thêm'}</button>
          {dangSua && <button type="button" className="nut-phu" onClick={huySua}>Hủy</button>}
        </div>
      </form>

      {!danhSach ? <p>Đang tải…</p> : (
        <div className="bang-cuon">
          <table className="bang">
            <thead>
              <tr><th>Thứ tự</th><th>Tên</th><th>Slug</th><th>Đổi trả</th><th>Số sản phẩm</th><th></th></tr>
            </thead>
            <tbody>
              {danhSach.length === 0 && <tr><td colSpan={6} className="trong">Chưa có danh mục</td></tr>}
              {danhSach.map((dm) => (
                <tr key={dm.id} className={dangSua === dm.id ? 'dang-sua' : ''}>
                  <td>{dm.thuTu}</td>
                  <td>{dm.ten}</td>
                  <td><code>{dm.slug}</code></td>
                  <td>{dm.choPhepDoiTra ? 'Có' : <span className="nhan cam">Không</span>}</td>
                  <td>{dm.soSanPham}</td>
                  <td className="nhom-nut">
                    <button type="button" className="nut-phu" onClick={() => batDauSua(dm)}>Sửa</button>
                    <button type="button" className="nut-phu nut-nguy-hiem" onClick={() => xoa(dm)}
                      disabled={dm.soSanPham > 0} title={dm.soSanPham > 0 ? 'Chuyển hết sản phẩm sang danh mục khác trước' : ''}>
                      Xóa
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  )
}
