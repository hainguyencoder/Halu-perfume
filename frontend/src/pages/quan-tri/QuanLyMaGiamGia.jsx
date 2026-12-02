import { useCallback, useEffect, useState } from 'react'
import axiosClient from '../../api/axiosClient.js'
import ONhap from '../../components/ONhap.jsx'
import PhanTrang from '../../components/PhanTrang.jsx'
import { LOAI_GIAM, TINH_TRANG_MA, dinhDangNgay } from '../../utils/donHang.js'
import { docLoi } from '../../utils/loi.js'
import { useHopThoai } from '../../store/HopThoaiContext.jsx'

const homNay = () => new Date().toLocaleDateString('sv-SE') // yyyy-MM-dd theo giờ máy
const TRONG = () => ({
  ma: '', loai: 'PHAN_TRAM', giaTri: '', giamToiDa: '', donToiThieu: '',
  ngayBatDau: homNay(), ngayHetHan: '', soLuot: 100, congKhai: false,
})

const so = (v) => (v === '' || v === null || v === undefined ? null : Number(v))

// Chủ cửa hàng thêm / sửa / xóa mã giảm giá (UC13, sơ đồ S12).
// Mã đã dùng cho đơn thì không xóa được; muốn ngừng thì sửa ngày hết hạn.
// Lát 5 nâng cấp: mã "công khai" được gắn lên banner và gợi ý lúc mua; mã riêng chỉ người được báo mới dùng.
export default function QuanLyMaGiamGia() {
  const { xacNhan } = useHopThoai()
  const [ketQua, setKetQua] = useState(null)
  const [trang, setTrang] = useState(0)
  const [tuKhoa, setTuKhoa] = useState('')
  const [form, setForm] = useState(TRONG)
  const [dangSua, setDangSua] = useState(null)
  const [loi, setLoi] = useState(null)
  const [thongBao, setThongBao] = useState(null)

  const tai = useCallback(() => axiosClient.get('/quan-tri/ma-giam-gia', { params: { tuKhoa: tuKhoa || undefined, trang } })
    .then(({ data }) => setKetQua(data))
    .catch((err) => setLoi(docLoi(err))), [tuKhoa, trang])

  useEffect(() => { tai() }, [tai])

  const doi = (truong) => (e) => setForm({ ...form, [truong]: e.target.value })

  const batDauSua = (m) => {
    setDangSua(m.id)
    setForm({
      ma: m.ma, loai: m.loai, giaTri: m.giaTri, giamToiDa: m.giamToiDa || '', donToiThieu: m.donToiThieu || '',
      ngayBatDau: m.ngayBatDau, ngayHetHan: m.ngayHetHan, soLuot: m.soLuot, congKhai: m.congKhai,
    })
    setLoi(null)
    setThongBao(null)
    window.scrollTo({ top: 0, behavior: 'smooth' })
  }

  const huySua = () => {
    setDangSua(null)
    setForm(TRONG())
    setLoi(null)
  }

  const luu = async (e) => {
    e.preventDefault()
    setLoi(null)
    setThongBao(null)
    const duLieu = {
      ...form,
      giaTri: so(form.giaTri),
      giamToiDa: form.loai === 'PHAN_TRAM' ? so(form.giamToiDa) : null,
      donToiThieu: so(form.donToiThieu),
      soLuot: so(form.soLuot),
      ngayHetHan: form.ngayHetHan || null,
      ngayBatDau: form.ngayBatDau || null,
    }
    try {
      if (dangSua) {
        await axiosClient.put(`/quan-tri/ma-giam-gia/${dangSua}`, duLieu)
        setThongBao(`Đã lưu mã ${duLieu.ma.trim().toUpperCase()}`)
      } else {
        await axiosClient.post('/quan-tri/ma-giam-gia', duLieu)
        setThongBao(`Đã thêm mã ${duLieu.ma.trim().toUpperCase()}`)
      }
      huySua()
      tai()
    } catch (err) {
      setLoi(docLoi(err))
    }
  }

  const xoa = async (m) => {
    if (!(await xacNhan({ tieuDe: 'Xóa mã giảm giá?', noiDung: `Mã "${m.ma}" sẽ bị xóa.`, nutDongY: 'Xóa', nguyHiem: true }))) return
    setLoi(null)
    setThongBao(null)
    try {
      const { data } = await axiosClient.delete(`/quan-tri/ma-giam-gia/${m.id}`)
      setThongBao(data.thongBao)
      if (dangSua === m.id) huySua()
      tai()
    } catch (err) {
      setLoi(docLoi(err))
    }
  }

  const c = loi?.chiTiet || {}
  const phanTram = form.loai === 'PHAN_TRAM'
  return (
    <div className="trang-quan-tri">
      <h1>Mã giảm giá</h1>
      {thongBao && <p className="thong-bao thanh-cong">{thongBao}</p>}
      {loi && <p className="thong-bao loi">{loi.thongBao}</p>}

      <form className="form-ngang" onSubmit={luu} noValidate>
        <ONhap nhan="Mã" value={form.ma} loi={c.ma} placeholder="HALU10" maxLength={30}
          onChange={(e) => setForm({ ...form, ma: e.target.value.toUpperCase() })} />
        <ONhap nhan="Loại" value={form.loai} loi={c.loai} onChange={doi('loai')}
          luaChon={Object.entries(LOAI_GIAM).map(([giaTri, nhan]) => ({ giaTri, nhan }))} />
        <ONhap nhan={phanTram ? 'Giảm (%)' : 'Giảm (₫)'} type="number" min="1" max={phanTram ? 100 : undefined}
          value={form.giaTri} loi={c.giaTri} onChange={doi('giaTri')} />
        {phanTram && (
          <ONhap nhan="Giảm tối đa (₫, trống = không giới hạn)" type="number" min="0" value={form.giamToiDa}
            loi={c.giamToiDa} onChange={doi('giamToiDa')} />
        )}
        <ONhap nhan="Đơn tối thiểu (₫)" type="number" min="0" value={form.donToiThieu} loi={c.donToiThieu}
          onChange={doi('donToiThieu')} />
        <ONhap nhan="Từ ngày" type="date" value={form.ngayBatDau} loi={c.ngayBatDau} onChange={doi('ngayBatDau')} />
        <ONhap nhan="Đến hết ngày" type="date" value={form.ngayHetHan} loi={c.ngayHetHan} onChange={doi('ngayHetHan')} />
        <ONhap nhan="Số lượt dùng" type="number" min="1" value={form.soLuot} loi={c.soLuot} onChange={doi('soLuot')} />
        <label className="o-tick" title="Mã công khai được gắn lên banner và gợi ý ở giỏ hàng, trang đặt hàng, đơn tại quầy">
          <input type="checkbox" checked={!!form.congKhai} onChange={(e) => setForm({ ...form, congKhai: e.target.checked })} />
          Gợi ý cho khách (mã công khai)
        </label>
        <div className="nhom-nut">
          <button type="submit">{dangSua ? 'Lưu' : 'Thêm mã'}</button>
          {dangSua && <button type="button" className="nut-phu" onClick={huySua}>Hủy</button>}
        </div>
      </form>

      <form className="thanh-tim" onSubmit={(e) => { e.preventDefault(); setTrang(0); tai() }}>
        <input type="search" placeholder="Tìm theo mã" value={tuKhoa}
          onChange={(e) => { setTuKhoa(e.target.value); setTrang(0) }} />
      </form>

      {!ketQua ? <p>Đang tải…</p> : (
        <>
          <div className="bang-cuon">
            <table className="bang">
              <thead>
                <tr><th>Mã</th><th>Ưu đãi</th><th>Thời gian</th><th className="so">Đã dùng</th><th>Tình trạng</th><th></th></tr>
              </thead>
              <tbody>
                {ketQua.noiDung.length === 0 && <tr><td colSpan={6} className="trong">Chưa có mã giảm giá</td></tr>}
                {ketQua.noiDung.map((m) => {
                  const tt = TINH_TRANG_MA[m.tinhTrang]
                  return (
                    <tr key={m.id} className={dangSua === m.id ? 'dang-sua' : ''}>
                      <td><code>{m.ma}</code></td>
                      <td>{m.moTa}</td>
                      <td className="khong-xuong-dong">{dinhDangNgay(m.ngayBatDau)} – {dinhDangNgay(m.ngayHetHan)}</td>
                      <td className="so">{m.daDung} / {m.soLuot}</td>
                      <td>
                        <span className={`nhan ${tt.mau}`}>{tt.ten}</span>
                        {m.congKhai ? <span className="nhan xanh">Công khai</span> : <span className="nhan xam">Mã riêng</span>}
                      </td>
                      <td className="nhom-nut">
                        <button type="button" className="nut-phu" onClick={() => batDauSua(m)}>Sửa</button>
                        <button type="button" className="nut-phu nut-nguy-hiem" onClick={() => xoa(m)}>Xóa</button>
                      </td>
                    </tr>
                  )
                })}
              </tbody>
            </table>
          </div>
          <PhanTrang trang={ketQua.trang} tongTrang={ketQua.tongTrang} doiTrang={setTrang} />
        </>
      )}
    </div>
  )
}
