import { useEffect, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import axiosClient from '../../api/axiosClient.js'
import ONhap from '../../components/ONhap.jsx'
import NoiDungBaiViet from '../../components/NoiDungBaiViet.jsx'
import { LOAI_BAI_VIET } from '../../utils/noiDung.js'
import { docLoi } from '../../utils/loi.js'
import { useHopThoai } from '../../store/HopThoaiContext.jsx'

const TRONG = { tieuDe: '', slug: '', loai: 'TIN_TUC', noiDung: '', hienThi: false }

// Viết / sửa bài viết (UC15, S14). Nội dung chữ thường: dòng trống tách đoạn, "## " tiêu đề mục, "### " ý con,
// "---" đường kẻ, "- " gạch đầu dòng. Ảnh bìa (UI-4) tải lên sau khi bài đã được tạo.
export default function SuaBaiViet() {
  const { xacNhan } = useHopThoai()
  const { id } = useParams()
  const navigate = useNavigate()
  const [form, setForm] = useState(id ? null : TRONG)
  const [goc, setGoc] = useState(null)
  const [loi, setLoi] = useState(null)
  const [thongBao, setThongBao] = useState(null)
  const [dangLuu, setDangLuu] = useState(false)
  const [xemTruoc, setXemTruoc] = useState(false)

  useEffect(() => {
    if (!id) { setForm(TRONG); setGoc(null); return }
    axiosClient.get(`/quan-tri/bai-viet/${id}`)
      .then(({ data }) => {
        setGoc(data)
        setForm({ tieuDe: data.tieuDe, slug: data.slug, loai: data.loai, noiDung: data.noiDung, hienThi: data.hienThi })
      })
      .catch((err) => setLoi(docLoi(err)))
  }, [id])

  const luu = async (e) => {
    e.preventDefault()
    setDangLuu(true)
    setLoi(null)
    setThongBao(null)
    try {
      if (id) {
        const { data } = await axiosClient.put(`/quan-tri/bai-viet/${id}`, form)
        setGoc(data)
        setForm((f) => ({ ...f, slug: data.slug }))
        setThongBao('Đã lưu bài viết')
      } else {
        const { data } = await axiosClient.post('/quan-tri/bai-viet', form)
        navigate(`/quan-tri/bai-viet/${data.id}`, { replace: true })
      }
    } catch (err) {
      setLoi(docLoi(err))
    } finally {
      setDangLuu(false)
    }
  }

  const xoa = async () => {
    if (!(await xacNhan({ tieuDe: 'Xóa bài viết?', noiDung: `Bài "${goc.tieuDe}" sẽ bị xóa và không khôi phục được.`, nutDongY: 'Xóa', nguyHiem: true }))) return
    try {
      await axiosClient.delete(`/quan-tri/bai-viet/${id}`)
      navigate('/quan-tri/bai-viet', { replace: true })
    } catch (err) {
      setLoi(docLoi(err))
    }
  }

  if (!form) return loi ? <p className="thong-bao loi">{loi.thongBao}</p> : <p>Đang tải…</p>

  const c = loi?.chiTiet || {}
  const duongDan = goc && (goc.loai === 'FAQ' ? '/hoi-dap' : `/bai-viet/${goc.slug}`)
  return (
    <div className="trang-quan-tri">
      <p className="duong-dan"><Link to="/quan-tri/bai-viet">Bài viết</Link> › {id ? 'Sửa' : 'Viết bài mới'}</p>
      <div className="tieu-de-trang">
        <h1>{id ? goc?.tieuDe : 'Viết bài mới'}</h1>
        {goc?.hienThi && <a href={duongDan} target="_blank" rel="noreferrer">Xem trên web ↗</a>}
      </div>
      {thongBao && <p className="thong-bao thanh-cong">{thongBao}</p>}
      {loi && <p className="thong-bao loi">{loi.thongBao}</p>}

      <form className="khung" onSubmit={luu} noValidate>
        <div className="luoi-2">
          <ONhap nhan={form.loai === 'FAQ' ? 'Câu hỏi' : 'Tiêu đề'} value={form.tieuDe} loi={c.tieuDe}
            onChange={(e) => setForm({ ...form, tieuDe: e.target.value })} />
          <ONhap nhan="Loại" value={form.loai} loi={c.loai}
            luaChon={Object.entries(LOAI_BAI_VIET).map(([k, v]) => ({ giaTri: k, nhan: v.ten }))}
            onChange={(e) => setForm({ ...form, loai: e.target.value })} />
          <ONhap nhan="Slug (đường dẫn, bỏ trống = tự tạo từ tiêu đề)" value={form.slug} loi={c.slug} placeholder="chinh-sach-doi-tra"
            onChange={(e) => setForm({ ...form, slug: e.target.value })} />
          <label className="o-tick o-tick-giua">
            <input type="checkbox" checked={form.hienThi} onChange={(e) => setForm({ ...form, hienThi: e.target.checked })} />
            Hiện trên web (bỏ tick = bản nháp)
          </label>
        </div>

        <div className="tieu-de-trang">
          <strong>{form.loai === 'FAQ' ? 'Câu trả lời' : 'Nội dung'}</strong>
          <div className="nhom-nut">
            <button type="button" className={xemTruoc ? 'nut-phu' : ''} onClick={() => setXemTruoc(false)}>Soạn</button>
            <button type="button" className={xemTruoc ? '' : 'nut-phu'} onClick={() => setXemTruoc(true)}>Xem trước</button>
          </div>
        </div>
        {xemTruoc ? (
          <div className="xem-truoc-bai"><NoiDungBaiViet noiDung={form.noiDung} /></div>
        ) : (
          <label className="o-nhap">
            <textarea rows={18} value={form.noiDung} onChange={(e) => setForm({ ...form, noiDung: e.target.value })}
              placeholder={'Đoạn đầu tiên…\n\n## Tiêu đề mục\nĐoạn tiếp theo…\n- Ý thứ nhất\n- Ý thứ hai'} />
            <small className="goi-y">
              Cách viết: để một dòng trống giữa hai đoạn · "## " đầu dòng là tiêu đề mục · "### " là tiêu đề nhỏ (ý con) ·
              "- " là gạch đầu dòng · dòng chỉ có "---" là đường kẻ ngăn.
              {['gioi-thieu', 'dich-vu'].includes(form.slug) && (
                <> Trang {form.slug === 'dich-vu' ? 'Dịch vụ' : 'Giới thiệu'}: đoạn đầu (trước "##" / "###" đầu tiên) hiện trên ảnh lớn;
                  mỗi "### " là {form.slug === 'dich-vu' ? 'một khối đánh số 01, 02…' : 'một cột'}; phần sau "---" là lời kết.</>
              )}
            </small>
            {c.noiDung && <small className="loi">{c.noiDung}</small>}
          </label>
        )}

        {id && goc && form.loai !== 'FAQ' && <AnhBia goc={goc} doi={setGoc} />}

        <div className="nhom-nut">
          <button type="submit" disabled={dangLuu}>{dangLuu ? 'Đang lưu…' : id ? 'Lưu' : 'Tạo bài viết'}</button>
          {id && <button type="button" className="nut-phu nut-nguy-hiem" onClick={xoa}>Xóa bài</button>}
        </div>
      </form>
    </div>
  )
}

// Ảnh bìa: hiện ở thẻ bài viết (trang Tin tức, trang chủ) và đầu trang đọc bài; bài slug "gioi-thieu" = ảnh tràn viền
// của trang Giới thiệu, bài slug "dich-vu" = ảnh đầu trang Dịch vụ. Lưu ngay khi chọn ảnh.
function AnhBia({ goc, doi }) {
  const { xacNhan } = useHopThoai()
  const choTrang = { 'gioi-thieu': 'Ảnh này là ảnh lớn tràn viền ở trang Giới thiệu.', 'dich-vu': 'Ảnh này là ảnh đầu trang Dịch vụ.' }[goc.slug]
  const [dangTai, setDangTai] = useState(false)
  const [loi, setLoi] = useState(null)

  const chon = async (e) => {
    const tep = e.target.files?.[0]
    e.target.value = ''
    if (!tep) return
    setDangTai(true)
    setLoi(null)
    try {
      const fd = new FormData()
      fd.append('anh', tep)
      const { data } = await axiosClient.post(`/quan-tri/bai-viet/${goc.id}/anh-bia`, fd)
      doi(data)
    } catch (err) {
      const l = docLoi(err)
      setLoi(l.chiTiet?.anh || l.thongBao)
    } finally {
      setDangTai(false)
    }
  }

  const xoa = async () => {
    if (!(await xacNhan({ tieuDe: 'Xóa ảnh bìa?', noiDung: 'Ảnh bìa của bài này sẽ bị xóa.', nutDongY: 'Xóa', nguyHiem: true }))) return
    setDangTai(true)
    setLoi(null)
    try {
      const { data } = await axiosClient.delete(`/quan-tri/bai-viet/${goc.id}/anh-bia`)
      doi(data)
    } catch (err) {
      setLoi(docLoi(err).thongBao)
    } finally {
      setDangTai(false)
    }
  }

  return (
    <div className="anh-bia-quan-tri">
      <strong>Ảnh bìa</strong>
      {goc.anhBia
        ? <img src={goc.anhBia} alt="Ảnh bìa hiện tại" />
        : <span className="goi-y">Chưa có ảnh bìa (thẻ bài viết hiện ô navy chữ HALU).</span>}
      <div className="nhom-nut">
        <label className={`nut nut-phu ${dangTai ? 'dang-tai' : ''}`}>
          {dangTai ? 'Đang lưu…' : goc.anhBia ? 'Đổi ảnh' : 'Chọn ảnh'}
          <input type="file" accept="image/jpeg,image/png,image/webp" hidden disabled={dangTai} onChange={chon} />
        </label>
        {goc.anhBia && <button type="button" className="nut-phu nut-nguy-hiem" disabled={dangTai} onClick={xoa}>Xóa ảnh</button>}
      </div>
      <small className="goi-y">JPG, PNG hoặc WEBP; nên dùng ảnh ngang, rộng ≥ 1200px. Ảnh được lưu ngay, không cần bấm Lưu.</small>
      {choTrang && <small className="goi-y">{choTrang}</small>}
      {loi && <small className="loi">{loi}</small>}
    </div>
  )
}
