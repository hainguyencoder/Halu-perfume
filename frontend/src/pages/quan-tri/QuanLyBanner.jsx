import { useEffect, useState } from 'react'
import axiosClient from '../../api/axiosClient.js'
import ONhap from '../../components/ONhap.jsx'
import { docLoi } from '../../utils/loi.js'
import { useHopThoai } from '../../store/HopThoaiContext.jsx'

const TRONG = { tieuDe: '', lienKet: '', thuTu: '0', hienThi: true, maGiamGiaId: '' }

// Chủ cửa hàng thêm / sửa / ẩn / xóa banner trang chủ (UC15, S14). Banner là khối đầu trang chủ (UI-1 nâng cấp):
// ảnh làm nền (nên khoảng 1920 × 800, không chèn chữ, để trống nửa trái), tiêu đề là chữ lớn hiện trên ảnh.
// Lát 10 nâng cấp: banner gắn được 1 mã giảm giá công khai (trang chủ hiện thẻ mã + nút sao chép);
// mã hết hạn / hết lượt / chưa tới ngày / thôi công khai thì banner tự ẩn ở trang chủ.
export default function QuanLyBanner() {
  const { xacNhan } = useHopThoai()
  const [ds, setDs] = useState(null)
  const [form, setForm] = useState(TRONG)
  const [anh, setAnh] = useState(null)
  const [xemTruoc, setXemTruoc] = useState(null)
  const [dangSua, setDangSua] = useState(null)
  const [loi, setLoi] = useState(null)
  const [thongBao, setThongBao] = useState(null)
  const [dangLuu, setDangLuu] = useState(false)
  const [dsMa, setDsMa] = useState([]) // mã công khai còn dùng được, để chọn gắn banner

  const tai = () => axiosClient.get('/quan-tri/banner')
    .then(({ data }) => setDs(data))
    .catch((err) => setLoi(docLoi(err)))

  useEffect(() => {
    tai()
    axiosClient.get('/quan-tri/ma-giam-gia/cho-banner').then(({ data }) => setDsMa(data)).catch(() => {})
  }, [])

  useEffect(() => {
    if (!anh) { setXemTruoc(null); return undefined }
    const url = URL.createObjectURL(anh)
    setXemTruoc(url)
    return () => URL.revokeObjectURL(url)
  }, [anh])

  const batDauSua = (b) => {
    setDangSua(b)
    setForm({ tieuDe: b.tieuDe, lienKet: b.lienKet || '', thuTu: String(b.thuTu), hienThi: b.hienThi, maGiamGiaId: b.maGiamGiaId ? String(b.maGiamGiaId) : '' })
    setAnh(null)
    setLoi(null)
    setThongBao(null)
    window.scrollTo({ top: 0, behavior: 'smooth' })
  }

  const huySua = () => {
    setDangSua(null)
    setForm(TRONG)
    setAnh(null)
    setLoi(null)
  }

  const duLieu = (f) => ({
    tieuDe: f.tieuDe, lienKet: f.lienKet, thuTu: f.thuTu === '' ? 0 : Number(f.thuTu), hienThi: f.hienThi,
    maGiamGiaId: f.maGiamGiaId ? Number(f.maGiamGiaId) : null,
  })

  const luu = async (e) => {
    e.preventDefault()
    setLoi(null)
    setThongBao(null)
    if (!dangSua && !anh) { setLoi({ thongBao: 'Vui lòng chọn ảnh banner', chiTiet: { anh: 'Chưa chọn ảnh' } }); return }
    setDangLuu(true)
    const fd = new FormData()
    fd.append('banner', new Blob([JSON.stringify(duLieu(form))], { type: 'application/json' }))
    if (anh) fd.append('anh', anh)
    try {
      if (dangSua) {
        await axiosClient.put(`/quan-tri/banner/${dangSua.id}`, fd)
        setThongBao('Đã lưu banner')
      } else {
        await axiosClient.post('/quan-tri/banner', fd)
        setThongBao('Đã thêm banner')
      }
      huySua()
      tai()
    } catch (err) {
      setLoi(docLoi(err))
    } finally {
      setDangLuu(false)
    }
  }

  const doiHienThi = async (b) => {
    setLoi(null)
    setThongBao(null)
    try {
      await axiosClient.put(`/quan-tri/banner/${b.id}`, { ...duLieu({ ...b, lienKet: b.lienKet || '', thuTu: String(b.thuTu), maGiamGiaId: b.maGiamGiaId || '' }), hienThi: !b.hienThi })
      tai()
    } catch (err) {
      setLoi(docLoi(err))
    }
  }

  const xoa = async (b) => {
    if (!(await xacNhan({ tieuDe: 'Xóa banner?', noiDung: `Banner "${b.tieuDe}" sẽ bị xóa.`, nutDongY: 'Xóa', nguyHiem: true }))) return
    setLoi(null)
    setThongBao(null)
    try {
      const { data } = await axiosClient.delete(`/quan-tri/banner/${b.id}`)
      setThongBao(data.thongBao)
      if (dangSua?.id === b.id) huySua()
      tai()
    } catch (err) {
      setLoi(docLoi(err))
    }
  }

  const c = loi?.chiTiet || {}
  // Mã đang gắn có thể đã hết hạn (không còn trong danh sách) – vẫn giữ làm một lựa chọn để không bị mất khi lưu
  const luaChonMa = dsMa.map((m) => ({ giaTri: String(m.id), nhan: m.ma + ' · ' + m.moTa }))
  if (dangSua?.maGiamGiaId && !dsMa.some((m) => m.id === dangSua.maGiamGiaId)) {
    luaChonMa.unshift({ giaTri: String(dangSua.maGiamGiaId), nhan: dangSua.maGiamGia + ' (đang gắn – ' + (dangSua.lyDoAn || 'không còn trong danh sách') + ')' })
  }
  return (
    <div className="trang-quan-tri">
      <h1>Banner trang chủ</h1>
      {thongBao && <p className="thong-bao thanh-cong">{thongBao}</p>}
      {loi && <p className="thong-bao loi">{loi.thongBao}</p>}

      <form className="khung" onSubmit={luu} noValidate>
        <h2>{dangSua ? `Sửa banner "${dangSua.tieuDe}"` : 'Thêm banner'}</h2>
        <div className="luoi-2">
          <ONhap nhan="Tiêu đề (chữ lớn hiện trên banner ở trang chủ)" value={form.tieuDe} loi={c.tieuDe}
            onChange={(e) => setForm({ ...form, tieuDe: e.target.value })} />
          <ONhap nhan="Liên kết khi bấm (tùy chọn)" placeholder="/san-pham?danhMucId=1 hoặc https://…" value={form.lienKet} loi={c.lienKet}
            onChange={(e) => setForm({ ...form, lienKet: e.target.value })} />
          <ONhap nhan="Thứ tự (nhỏ hiện trước)" type="number" min="0" value={form.thuTu} loi={c.thuTu}
            onChange={(e) => setForm({ ...form, thuTu: e.target.value })} />
          <ONhap nhan="Quảng cáo mã giảm giá (tùy chọn)" value={form.maGiamGiaId} loi={c.maGiamGiaId}
            onChange={(e) => setForm({ ...form, maGiamGiaId: e.target.value })} chonTrong="Không gắn mã"
            luaChon={luaChonMa} />
          <label className="o-tick o-tick-giua">
            <input type="checkbox" checked={form.hienThi} onChange={(e) => setForm({ ...form, hienThi: e.target.checked })} />
            Hiện trên trang chủ
          </label>
        </div>
        <label className="o-nhap">
          <span>{dangSua ? 'Đổi ảnh (bỏ trống = giữ ảnh cũ)' : 'Ảnh nền banner (JPG, PNG, WEBP, tối đa 5MB; nên 1920 × 800, không chèn chữ, để trống nửa trái cho tiêu đề)'}</span>
          <input type="file" accept="image/jpeg,image/png,image/webp" onChange={(e) => setAnh(e.target.files[0] || null)} />
          {(c.anh || c.tep) && <small className="loi">{c.anh || c.tep}</small>}
        </label>
        {(xemTruoc || dangSua?.anh) && <img src={xemTruoc || dangSua.anh} alt="Xem trước" className="anh-banner-quan-tri" />}
        <div className="nhom-nut">
          <button type="submit" disabled={dangLuu}>{dangLuu ? 'Đang lưu…' : dangSua ? 'Lưu' : 'Thêm banner'}</button>
          {dangSua && <button type="button" className="nut-phu" onClick={huySua}>Hủy</button>}
        </div>
      </form>

      {!ds ? <p>Đang tải…</p> : (
        <div className="bang-cuon">
          <table className="bang">
            <thead>
              <tr><th>Ảnh</th><th>Tiêu đề / liên kết</th><th className="giua">Thứ tự</th><th>Trạng thái</th><th></th></tr>
            </thead>
            <tbody>
              {ds.length === 0 && <tr><td colSpan={5} className="trong">Chưa có banner – trang chủ đang hiện khung giới thiệu mặc định.</td></tr>}
              {ds.map((b) => (
                <tr key={b.id} className={`${dangSua?.id === b.id ? 'dang-sua' : ''} ${b.hienThi ? '' : 'mo'}`}>
                  <td><img src={b.anh} alt={b.tieuDe} className="anh-banner-nho" /></td>
                  <td>
                    {b.tieuDe}<small>{b.lienKet || 'Không có liên kết'}</small>
                    {b.maGiamGia && <small>Mã: <code>{b.maGiamGia}</code> · {b.moTaMa}</small>}
                  </td>
                  <td className="giua">{b.thuTu}</td>
                  <td>
                    <span className={`nhan ${b.hienThi && !b.lyDoAn ? 'xanh' : 'xam'}`}>{b.hienThi && !b.lyDoAn ? 'Đang hiện' : 'Đang ẩn'}</span>
                    {b.lyDoAn && <small className="loi">Tự ẩn: {b.lyDoAn}</small>}
                  </td>
                  <td className="nhom-nut">
                    <button type="button" className="nut-phu" onClick={() => batDauSua(b)}>Sửa</button>
                    <button type="button" className="nut-phu" onClick={() => doiHienThi(b)}>{b.hienThi ? 'Ẩn' : 'Hiện'}</button>
                    <button type="button" className="nut-phu nut-nguy-hiem" onClick={() => xoa(b)}>Xóa</button>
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
