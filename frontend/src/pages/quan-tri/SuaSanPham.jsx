import { useEffect, useState } from 'react'
import { Link, useLocation, useNavigate, useParams } from 'react-router-dom'
import axiosClient from '../../api/axiosClient.js'
import AnhLink from '../../components/AnhLink.jsx'
import ONhap from '../../components/ONhap.jsx'
import OTien from '../../components/OTien.jsx'
import { TEN_GIOI_TINH, TEN_NONG_DO } from '../../utils/sanPham.js'
import { docLoi } from '../../utils/loi.js'
import { boDau, mauMuiHuong } from '../../utils/muiHuong.js'

const LUA_CHON_NONG_DO = Object.entries(TEN_NONG_DO).map(([giaTri, nhan]) => ({ giaTri, nhan }))
const LUA_CHON_GIOI_TINH = Object.entries(TEN_GIOI_TINH).map(([giaTri, nhan]) => ({ giaTri, nhan }))

const SO_ANH_TOI_DA = 4
const anhTrong = () => ({ khoa: crypto.randomUUID(), url: '' })

// SKU tự tạo (giống backend QuanLySanPhamService.chotSku): tên sản phẩm không dấu + "-" + dung tích,
// ví dụ "Nước hoa Việt Nam EDP", 50 ml -> nuoc-hoa-viet-nam-edp-50. Trùng biến thể khác thì backend thêm -2, -3 khi lưu.
function skuTuTao(ten, dungTichMl) {
  const goc = boDau(ten).toLowerCase().replace(/[^a-z0-9]+/g, '-').replace(/^-+|-+$/g, '').slice(0, 240).replace(/-+$/, '')
  return goc && dungTichMl ? `${goc}-${dungTichMl}` : ''
}

const bienTheTrong = () => ({
  khoa: crypto.randomUUID(), id: null, sku: '', dungTichMl: '', gia: '', giaKhuyenMai: '',
  dangBan: true, nguon: null,
})

// UI-3 nâng cấp 2026-11-24: hồ sơ mùi hương kiểu Fragrantica (mọi ô có thể trống)
const SO_MUI_TOI_DA = 12
const muiTrong = () => ({ khoa: crypto.randomUUID(), ten: '', doManh: '' })
const HO_SO_TRONG = {
  muaDong: '', muaXuan: '', muaHe: '', muaThu: '', banNgay: '', banDem: '', luuHuongGio: '', toaHuongMet: '',
}
const O_THOI_DIEM = [
  ['muaDong', 'Đông'], ['muaXuan', 'Xuân'], ['muaHe', 'Hè'], ['muaThu', 'Thu'], ['banNgay', 'Ngày'], ['banDem', 'Đêm'],
]
const chuoi = (v) => (v === null || v === undefined ? '' : String(v))

function tuHoSo(h) {
  if (!h) return { hoSo: HO_SO_TRONG, mui: [] }
  const hoSo = Object.fromEntries(Object.keys(HO_SO_TRONG).map((k) => [k, chuoi(h[k])]))
  hoSo.toaHuongMet = hoSo.toaHuongMet.replace('.', ',')
  return { hoSo, mui: (h.muiHuongChinh || []).map((m) => ({ khoa: crypto.randomUUID(), ten: m.ten, doManh: String(m.doManh) })) }
}

const FORM_TRONG = {
  ten: '', slug: '', khauHieu: '', moTa: '', danhMucId: '', thuongHieuId: '', nongDo: 'EDP', gioiTinh: 'UNISEX',
  nhomHuong: '', huongDau: '', huongGiua: '', huongCuoi: '', dangBan: true,
}

// Dữ liệu từ backend -> state của form (số đổi thành chuỗi cho ô nhập)
function tuSanPham(sp) {
  return {
    form: {
      ten: sp.ten, slug: sp.slug, khauHieu: sp.khauHieu || '', moTa: sp.moTa || '', danhMucId: String(sp.danhMuc.id),
      thuongHieuId: String(sp.thuongHieu.id), nongDo: sp.nongDo, gioiTinh: sp.gioiTinh,
      nhomHuong: sp.nhomHuong || '', huongDau: sp.huongDau || '', huongGiua: sp.huongGiua || '',
      huongCuoi: sp.huongCuoi || '', dangBan: sp.dangBan,
    },
    bienThe: sp.bienThe.map((b) => ({
      khoa: `bt-${b.id}`, id: b.id, sku: b.sku, dungTichMl: String(b.dungTichMl), gia: String(b.gia),
      giaKhuyenMai: b.giaKhuyenMai ? String(b.giaKhuyenMai) : '', dangBan: b.dangBan,
      tonThuc: b.tonThuc, dangGiu: b.dangGiu,
      // Lát 13 (R26): chai nguồn của cỡ chiết
      nguon: b.bienTheNguonId ? { id: b.bienTheNguonId, sku: b.nguonSku, ten: b.nguonTen } : null,
    })),
    // Ảnh chính đứng đầu, sau đó theo thứ tự
    anh: [...sp.hinhAnh]
      .sort((a, b) => Number(b.laAnhChinh) - Number(a.laAnhChinh) || a.thuTu - b.thuTu)
      .map((a) => ({ khoa: `anh-${a.id}`, url: a.url })),
    ...tuHoSo(sp.hoSoMuiHuong),
  }
}

const so = (v) => (v === '' || v === null || v === undefined ? null : Number(v))

// Thêm / sửa sản phẩm, biến thể, ảnh (UC12, sơ đồ hoạt động 2.4). Ảnh là 1–4 link trên web, lưu cùng form.
export default function SuaSanPham() {
  const { id } = useParams()
  const laMoi = !id
  const navigate = useNavigate()
  const location = useLocation()

  const [danhMuc, setDanhMuc] = useState([])
  const [thuongHieu, setThuongHieu] = useState([])
  const [form, setForm] = useState(FORM_TRONG)
  const [bienThe, setBienThe] = useState([bienTheTrong()])
  const [anh, setAnh] = useState([anhTrong()])
  const [hoSo, setHoSo] = useState(HO_SO_TRONG)
  const [mui, setMui] = useState([])
  const [danhMucMui, setDanhMucMui] = useState([])
  const [muiMoi, setMuiMoi] = useState(null)
  const [xemHetMui, setXemHetMui] = useState(false)
  const [sanPham, setSanPham] = useState(null)
  const [dangTai, setDangTai] = useState(!laMoi)
  const [dangGui, setDangGui] = useState(false)
  const [loi, setLoi] = useState(null)
  const [thongBao, setThongBao] = useState(location.state?.thongBao || null)

  // Thêm xong chuyển từ /moi sang /:id: React giữ nguyên trang này nên đọc lại thông báo
  useEffect(() => {
    if (location.state?.thongBao) setThongBao(location.state.thongBao)
  }, [location.state])

  useEffect(() => {
    axiosClient.get('/danh-muc').then(({ data }) => setDanhMuc(data)).catch(() => { })
    axiosClient.get('/thuong-hieu').then(({ data }) => setThuongHieu(data)).catch(() => { })
  }, [])

  const napSanPham = (sp) => {
    const { form: f, bienThe: b, anh: a, hoSo: h, mui: m } = tuSanPham(sp)
    setSanPham(sp)
    setForm(f)
    setBienThe(b)
    setHoSo(h)
    setMui(m)
    // Sản phẩm cũ chưa có ảnh: mở sẵn 1 dòng trống để nhập
    setAnh(a.length > 0 ? a : [anhTrong()])
  }

  useEffect(() => {
    if (laMoi) {
      setSanPham(null)
      setForm(FORM_TRONG)
      setBienThe([bienTheTrong()])
      setAnh([anhTrong()])
      setHoSo(HO_SO_TRONG)
      setMui([])
      setDangTai(false)
      return
    }
    setDangTai(true)
    axiosClient.get(`/quan-tri/san-pham/${id}`)
      .then(({ data }) => napSanPham(data))
      .catch((err) => setLoi(docLoi(err)))
      .finally(() => setDangTai(false))
  }, [id, laMoi])

  // UI-3 nâng cấp 2026-11-25 – danh mục mùi hương tự gom từ các sản phẩm đã lưu (tải lại sau mỗi lần lưu)
  const napDanhMucMui = () => {
    axiosClient.get('/quan-tri/san-pham/danh-muc-mui-huong').then(({ data }) => setDanhMucMui(data)).catch(() => { })
  }
  useEffect(napDanhMucMui, [])

  // Bấm một tên trong danh mục: thêm dòng mùi với tên đó, con trỏ nhảy sang ô độ mạnh
  const chonMui = (ten) => {
    const dong = { ...muiTrong(), ten: vietHoaDau(ten) }
    setMuiMoi(dong.khoa)
    setMui([...mui, dong])
  }

  const doiForm = (e) => {
    const { name, value, type, checked } = e.target
    setForm({ ...form, [name]: type === 'checkbox' ? checked : value })
  }

  const doiBienThe = (khoa, truong, giaTri) => {
    setBienThe(bienThe.map((b) => (b.khoa === khoa ? { ...b, [truong]: giaTri } : b)))
  }

  // ----- Ảnh (link) -----
  const doiAnh = (khoa, url) => setAnh(anh.map((a) => (a.khoa === khoa ? { ...a, url } : a)))
  const xoaAnh = (khoa) => setAnh(anh.filter((a) => a.khoa !== khoa))
  // Ảnh chính = ảnh đứng đầu: đưa ảnh được chọn lên đầu danh sách
  const lamAnhChinh = (khoa) => setAnh([...anh.filter((a) => a.khoa === khoa), ...anh.filter((a) => a.khoa !== khoa)])

  const luu = async (e) => {
    e.preventDefault()
    setLoi(null)
    setThongBao(null)
    setDangGui(true)
    const duLieu = {
      ...form,
      danhMucId: so(form.danhMucId),
      thuongHieuId: so(form.thuongHieuId),
      bienThe: bienThe.map((b) => ({
        id: b.id, sku: b.sku, dungTichMl: so(b.dungTichMl), gia: so(b.gia),
        giaKhuyenMai: so(b.giaKhuyenMai), dangBan: b.dangBan, bienTheNguonId: b.nguon?.id ?? null,
      })),
      hinhAnh: anh.map((a) => a.url.trim()),
      hoSoMuiHuong: {
        ...Object.fromEntries(O_THOI_DIEM.map(([k]) => [k, so(hoSo[k])])),
        luuHuongGio: so(hoSo.luuHuongGio),
        toaHuongMet: so(hoSo.toaHuongMet.trim().replace(',', '.')),
        // Gửi đủ mọi dòng (kể cả dòng trống) để lỗi muiHuongChinh[i] khớp đúng dòng trên form
        muiHuongChinh: mui.map((m) => ({ ten: m.ten.trim(), doManh: so(m.doManh) })),
      },
    }
    try {
      if (laMoi) {
        const { data } = await axiosClient.post('/quan-tri/san-pham', duLieu)
        napDanhMucMui()
        navigate(`/quan-tri/san-pham/${data.id}`, {
          replace: true,
          state: { thongBao: 'Đã thêm sản phẩm.' },
        })
      } else {
        const { data } = await axiosClient.put(`/quan-tri/san-pham/${id}`, duLieu)
        napSanPham(data)
        napDanhMucMui()
        setThongBao('Đã lưu sản phẩm')
      }
    } catch (err) {
      setLoi(docLoi(err))
      window.scrollTo({ top: 0, behavior: 'smooth' })
    } finally {
      setDangGui(false)
    }
  }

  if (dangTai) return <p>Đang tải…</p>
  if (!laMoi && !sanPham) return <p className="thong-bao loi">{loi?.thongBao || 'Không tìm thấy sản phẩm'}</p>

  const c = loi?.chiTiet || {}
  const loiBT = (i, truong) => c[`bienThe[${i}].${truong}`]
  // Lát 13: cột "Chiết từ" hiện khi danh mục không cho đổi trả (danh mục Chiết) hoặc đã có biến thể gắn chai nguồn
  const dmChon = danhMuc.find((d) => String(d.id) === form.danhMucId)
  const hienChiet = (dmChon && dmChon.choPhepDoiTra === false) || bienThe.some((b) => b.nguon)

  return (
    <div className="trang-quan-tri">
      <p className="duong-dan"><Link to="/quan-tri/san-pham">← Danh sách sản phẩm</Link></p>
      <div className="tieu-de-trang">
        <h1>{laMoi ? 'Thêm sản phẩm' : sanPham.ten}</h1>
        {!laMoi && sanPham.dangBan && (
          <Link to={`/san-pham/${sanPham.slug}`} target="_blank" rel="noreferrer">Xem trên trang bán ↗</Link>
        )}
      </div>
      {thongBao && <p className="thong-bao thanh-cong">{thongBao}</p>}
      {loi && <p className="thong-bao loi">{loi.thongBao}</p>}

      <form onSubmit={luu} noValidate className="form-san-pham">
        <section className="khung">
          <h2>Thông tin chung</h2>
          <div className="luoi-2">
            <ONhap nhan="Tên sản phẩm *" name="ten" value={form.ten} onChange={doiForm} loi={c.ten} />
            <ONhap nhan="Slug (bỏ trống để tự tạo từ tên)" name="slug" value={form.slug} onChange={doiForm} loi={c.slug} />
            <ONhap nhan="Thương hiệu *" name="thuongHieuId" value={form.thuongHieuId} onChange={doiForm}
              loi={c.thuongHieuId} chonTrong="— Chọn thương hiệu —"
              luaChon={thuongHieu.map((t) => ({ giaTri: String(t.id), nhan: t.ten }))} />
            <ONhap nhan="Danh mục *" name="danhMucId" value={form.danhMucId} onChange={doiForm}
              loi={c.danhMucId} chonTrong="— Chọn danh mục —"
              luaChon={danhMuc.map((d) => ({ giaTri: String(d.id), nhan: d.ten }))} />
            <ONhap nhan="Nồng độ *" name="nongDo" value={form.nongDo} onChange={doiForm} loi={c.nongDo}
              luaChon={LUA_CHON_NONG_DO} />
            <ONhap nhan="Giới tính *" name="gioiTinh" value={form.gioiTinh} onChange={doiForm} loi={c.gioiTinh}
              luaChon={LUA_CHON_GIOI_TINH} />
            <ONhap nhan="Nhóm hương (VD: Hoa cỏ, Gỗ,...)" name="nhomHuong" value={form.nhomHuong}
              onChange={doiForm} loi={c.nhomHuong} />
          </div>
          {(danhMuc.length === 0 || thuongHieu.length === 0) && (
            <p className="goi-y">
              Cần có ít nhất 1 <Link to="/quan-tri/danh-muc">danh mục</Link> và
              1 <Link to="/quan-tri/thuong-hieu">thương hiệu</Link> trước khi thêm sản phẩm.
            </p>
          )}
          <h3>Tháp hương (hiện ở trang chi tiết; bỏ trống cả 3 thì ẩn)</h3>
          <div className="luoi-2">
            <ONhap nhan="Hương đầu (VD: Cam bergamot, Tiêu hồng)" name="huongDau" value={form.huongDau}
              onChange={doiForm} loi={c.huongDau} />
            <ONhap nhan="Hương giữa (VD: Hoa hồng, Hoa nhài)" name="huongGiua" value={form.huongGiua}
              onChange={doiForm} loi={c.huongGiua} />
            <ONhap nhan="Hương cuối (VD: Gỗ đàn hương, Vani)" name="huongCuoi" value={form.huongCuoi}
              onChange={doiForm} loi={c.huongCuoi} />
          </div>
          <ONhap nhan="Slogan (một câu ngắn hiện ngay dưới tên sản phẩm, tối đa 200 ký tự; bỏ trống thì không hiện)" name="khauHieu"
            value={form.khauHieu} onChange={doiForm} loi={c.khauHieu} maxLength={200} />
          <ONhap nhan="Mô tả (mỗi dòng một đoạn; dòng bắt đầu bằng ## là tiêu đề mục, ví dụ: ## Cảm hứng)" name="moTa" nhieuDong value={form.moTa} onChange={doiForm} loi={c.moTa} />
          <label className="o-tick">
            <input type="checkbox" name="dangBan" checked={form.dangBan} onChange={doiForm} />
            Đang bán (hiện trên trang bán)
          </label>
          {c.dangBan && <small className="loi">{c.dangBan}</small>}
        </section>

        <section className="khung">
          <h2>Hồ sơ mùi hương <small className="goi-y">(kiểu Fragrantica – không bắt buộc, bỏ trống hết thì trang bán ẩn khối này)</small></h2>
          <p className="goi-y">
            Hiện thành thẻ cạnh nút "Thêm vào giỏ". Có thể mở trang của chai này trên fragrantica.com để chép các
            "main accords": tên mùi (gõ tiếng Việt, ví dụ cam chanh, hổ phách, thảo mộc) và độ mạnh 1–100 theo độ dài thanh
            (thanh dài nhất = 100). Mùa / ngày / đêm cũng ước theo độ dài thanh, 0–100.
          </p>
          {bienThe.some((b) => b.nguon) && (
            <p className="goi-y">
              Sản phẩm này có cỡ chiết: ô nào ở đây (và tầng nào của tháp hương) để trống thì trang bán tự lấy của sản phẩm chai
              nguồn, không cần nhập lại.
            </p>
          )}
          {(c.hoSoMuiHuong || c['hoSoMuiHuong.muiHuongChinh']) && (
            <p className="thong-bao loi">{c.hoSoMuiHuong || c['hoSoMuiHuong.muiHuongChinh']}</p>
          )}

          <h3>Mùi hương chính ({mui.length}/{SO_MUI_TOI_DA})</h3>
          {mui.length > 0 && (
            <ol className="bang-mui-chinh">
              {mui.map((m, i) => {
                const loiTen = c[`hoSoMuiHuong.muiHuongChinh[${i}].ten`]
                const loiDo = c[`hoSoMuiHuong.muiHuongChinh[${i}].doManh`]
                const doiMui = (truong, v) => setMui(mui.map((x) => (x.khoa === m.khoa ? { ...x, [truong]: v } : x)))
                const mau = mauMuiHuong(m.ten)
                return (
                  <li key={m.khoa}>
                    <span>
                      <input value={m.ten} maxLength={40} placeholder="VD: cam chanh" aria-label={`Tên mùi ${i + 1}`} list="ds-mui-huong"
                        onChange={(e) => doiMui('ten', e.target.value)} aria-invalid={!!loiTen} />
                      {loiTen && <small className="loi">{loiTen}</small>}
                    </span>
                    <span>
                      <input type="number" min="1" max="100" value={m.doManh} placeholder="1–100" aria-label={`Độ mạnh mùi ${i + 1}`}
                        autoFocus={m.khoa === muiMoi}
                        onChange={(e) => doiMui('doManh', e.target.value)} aria-invalid={!!loiDo} />
                      {loiDo && <small className="loi">{loiDo}</small>}
                    </span>
                    <span className="xem-truoc" aria-hidden="true">
                      {m.ten.trim() && (
                        <span className="hsm-thanh-mui" style={{
                          width: `${Math.max(Math.min(Number(m.doManh) || 0, 100), 30)}%`, background: mau.nen, color: mau.chu,
                        }}>{m.ten}</span>
                      )}
                    </span>
                    <button type="button" className="nut-phu nut-nguy-hiem" onClick={() => setMui(mui.filter((x) => x.khoa !== m.khoa))}>
                      Xóa
                    </button>
                  </li>
                )
              })}
            </ol>
          )}
          <ChonMuiTuDanhMuc danhMuc={danhMucMui} daChon={mui} xemHet={xemHetMui} doiXemHet={setXemHetMui}
            het={mui.length >= SO_MUI_TOI_DA} onChon={chonMui} />
          <button type="button" className="nut-phu" onClick={() => setMui([...mui, muiTrong()])} disabled={mui.length >= SO_MUI_TOI_DA}>
            + Mùi mới (gõ tên)
          </button>
          <datalist id="ds-mui-huong">
            {danhMucMui.map((d) => <option key={d.ten} value={vietHoaDau(d.ten)} />)}
          </datalist>

          <h3>Hợp dùng khi (0–100)</h3>
          <div className="luoi-6">
            {O_THOI_DIEM.map(([k, nhan]) => (
              <ONhap key={k} nhan={nhan} type="number" min="0" max="100" name={k} value={hoSo[k]} loi={c[`hoSoMuiHuong.${k}`]}
                onChange={(e) => setHoSo({ ...hoSo, [k]: e.target.value })} />
            ))}
          </div>
          <div className="luoi-2">
            <ONhap nhan="Lưu hương khoảng (giờ, 1–48)" type="number" min="1" max="48" name="luuHuongGio" value={hoSo.luuHuongGio}
              loi={c['hoSoMuiHuong.luuHuongGio']} onChange={(e) => setHoSo({ ...hoSo, luuHuongGio: e.target.value })} />
            <ONhap nhan="Toả hương khoảng (mét, VD: 1,5)" inputMode="decimal" name="toaHuongMet" value={hoSo.toaHuongMet}
              loi={c['hoSoMuiHuong.toaHuongMet']} onChange={(e) => setHoSo({ ...hoSo, toaHuongMet: e.target.value })} />
          </div>
        </section>

        <section className="khung">
          <h2>Ảnh sản phẩm *<small className="goi-y">(1–{SO_ANH_TOI_DA} link ảnh trên web, ảnh đầu tiên là ảnh chính)</small></h2>
          <p className="goi-y">
            Dán link ảnh (bắt đầu bằng https://), ví dụ chuột phải vào ảnh trên web của hãng → "Sao chép địa chỉ hình ảnh".
            Ô xem trước báo "Lỗi ảnh" nghĩa là link sai hoặc web đó chặn, hãy dùng link khác.
          </p>
          {c.hinhAnh && <p className="thong-bao loi">{c.hinhAnh}</p>}
          <ol className="ds-anh-link">
            {anh.map((a, i) => {
              const loiO = c[`hinhAnh[${i}]`]
              return (
                <li key={a.khoa} className={i === 0 ? 'anh-chinh' : ''}>
                  <div className="o-anh-xem"><AnhLink src={a.url.trim()} chuTrong="Chưa có ảnh" /></div>
                  <label className="o-nhap">
                    <span>{i === 0 ? 'Ảnh chính' : `Ảnh ${i + 1}`}</span>
                    <input type="url" inputMode="url" placeholder="https://…/anh.jpg" value={a.url}
                      onChange={(e) => doiAnh(a.khoa, e.target.value)} aria-invalid={!!loiO} />
                    {loiO && <small className="loi">{loiO}</small>}
                  </label>
                  <div className="nhom-nut">
                    {i > 0 && (
                      <button type="button" className="nut-phu" onClick={() => lamAnhChinh(a.khoa)}>Đặt làm ảnh chính</button>
                    )}
                    <button type="button" className="nut-phu nut-nguy-hiem" onClick={() => xoaAnh(a.khoa)}
                      disabled={anh.length <= 1} title={anh.length <= 1 ? 'Sản phẩm cần ít nhất 1 ảnh' : 'Bỏ ảnh này'}>
                      Xóa
                    </button>
                  </div>
                </li>
              )
            })}
          </ol>
          <button type="button" className="nut-phu" onClick={() => setAnh([...anh, anhTrong()])}
            disabled={anh.length >= SO_ANH_TOI_DA}>
            + Thêm ảnh ({anh.length}/{SO_ANH_TOI_DA})
          </button>
        </section>

        <section className="khung">
          <h2>Biến thể (dung tích, giá)</h2>
          <p className="goi-y">
            Tồn kho không nhập ở đây: biến thể mới có tồn = 0, nhập số lượng ở chức năng{' '}
            <Link to="/quan-tri/kho">Tồn kho</Link>. Biến thể đã nhập kho chỉ được bỏ chọn "Đang bán", không xóa được.
          </p>
          <p className="goi-y">
            SKU để trống thì tự tạo khi lưu = tên sản phẩm không dấu + dung tích (chữ mờ trong ô), ví dụ
            nuoc-hoa-viet-nam-edp-50. SKU đã lưu không tự đổi khi sửa tên; muốn tạo lại thì xóa trống ô SKU.
          </p>
          {hienChiet && (
            <p className="goi-y">
              Hàng chiết: ở cột "Chiết từ" chọn chai gốc (cỡ lớn hơn) mà cửa hàng mở ra để chiết; hàng chiết được cộng kho
              bằng phiếu chiết ở trang Tồn kho.
            </p>
          )}
          {(c.bienThe) && <p className="thong-bao loi">{c.bienThe}</p>}
          <div className="bang-cuon">
            <table className="bang bang-bien-the">
              <thead>
                <tr>
                  <th>SKU</th><th>Dung tích (ml) *</th>
                  <th>Giá (₫) *</th><th>Giá khuyến mãi (₫)</th>
                  {hienChiet && <th>Chiết từ</th>}
                  <th>Đang bán</th><th>Tồn / giữ</th><th></th>
                </tr>
              </thead>
              <tbody>
                {bienThe.map((b, i) => {
                  const coTon = (b.tonThuc || 0) > 0 || (b.dangGiu || 0) > 0
                  return (
                    <tr key={b.khoa}>
                      <td>
                        <input value={b.sku} aria-label="SKU"
                          placeholder={skuTuTao(form.ten, b.dungTichMl) || 'Tự tạo khi lưu'}
                          title={b.sku ? undefined : 'Để trống: tự tạo từ tên sản phẩm + dung tích khi lưu'}
                          onChange={(e) => doiBienThe(b.khoa, 'sku', e.target.value)} />
                        {loiBT(i, 'sku') && <small className="loi">{loiBT(i, 'sku')}</small>}
                      </td>
                      <td>
                        <input type="number" min="1" value={b.dungTichMl} aria-label="Dung tích"
                          onChange={(e) => doiBienThe(b.khoa, 'dungTichMl', e.target.value)} />
                        {loiBT(i, 'dungTichMl') && <small className="loi">{loiBT(i, 'dungTichMl')}</small>}
                      </td>
                      <td>
                        {/* Dán "3.200.000", "3,200,000 ₫"… đều được: OTien tự bỏ dấu phân cách */}
                        <OTien giaTri={b.gia} aria-label="Giá" placeholder="VD: 3.200.000"
                          onDoi={(v) => doiBienThe(b.khoa, 'gia', v)} />
                        {loiBT(i, 'gia') && <small className="loi">{loiBT(i, 'gia')}</small>}
                      </td>
                      <td>
                        <OTien giaTri={b.giaKhuyenMai} aria-label="Giá khuyến mãi" placeholder="Không có"
                          onDoi={(v) => doiBienThe(b.khoa, 'giaKhuyenMai', v)} />
                        {loiBT(i, 'giaKhuyenMai') && <small className="loi">{loiBT(i, 'giaKhuyenMai')}</small>}
                      </td>
                      {hienChiet && (
                        <td>
                          <OChietTu nguon={b.nguon} boQuaId={b.id} onDoi={(n) => doiBienThe(b.khoa, 'nguon', n)} />
                          {loiBT(i, 'bienTheNguonId') && <small className="loi">{loiBT(i, 'bienTheNguonId')}</small>}
                        </td>
                      )}
                      <td className="giua">
                        <input type="checkbox" checked={b.dangBan} aria-label="Đang bán"
                          onChange={(e) => doiBienThe(b.khoa, 'dangBan', e.target.checked)} />
                      </td>
                      <td>
                        {b.id ? <Link to={`/quan-tri/kho/lich-su?bienTheId=${b.id}`} title="Xem lịch sử kho">
                          {b.tonThuc} / {b.dangGiu}</Link> : 'mới'}
                      </td>
                      <td>
                        <button type="button" className="nut-phu nut-nguy-hiem"
                          disabled={bienThe.length <= 1 || coTon}
                          title={coTon ? 'Còn hàng trong kho: chỉ được bỏ chọn "Đang bán" để ẩn' : 'Xóa dòng'}
                          onClick={() => setBienThe(bienThe.filter((x) => x.khoa !== b.khoa))}>
                          Xóa
                        </button>
                      </td>
                    </tr>
                  )
                })}
              </tbody>
            </table>
          </div>
          <button type="button" className="nut-phu" onClick={() => setBienThe([...bienThe, bienTheTrong()])}>
            + Thêm dung tích
          </button>
        </section>

        <div className="thanh-luu">
          <button type="submit" disabled={dangGui}>{dangGui ? 'Đang lưu…' : laMoi ? 'Thêm sản phẩm' : 'Lưu thay đổi'}</button>
        </div>
      </form>

    </div>
  )
}

const vietHoaDau = (t) => t.charAt(0).toLocaleUpperCase('vi') + t.slice(1)
const khoaTen = (t) => boDau(t).trim().toLowerCase().replace(/\s+/g, ' ')
const SO_MUI_HIEN_SAN = 24

// UI-3 nâng cấp 2026-11-25 – các nút tên mùi trong danh mục (tên đã dùng ở sản phẩm khác, hay dùng trước), bỏ tên đã có ở dòng trên
function ChonMuiTuDanhMuc({ danhMuc, daChon, xemHet, doiXemHet, het, onChon }) {
  const daCo = new Set(daChon.map((m) => khoaTen(m.ten)))
  const conLai = danhMuc.filter((d) => !daCo.has(khoaTen(d.ten)))
  if (danhMuc.length === 0) {
    return <p className="goi-y">Danh mục mùi hương đang trống: tên mùi bạn gõ sẽ tự vào danh mục sau khi lưu sản phẩm.</p>
  }
  if (conLai.length === 0) return null
  const hien = xemHet ? conLai : conLai.slice(0, SO_MUI_HIEN_SAN)
  return (
    <div className="chon-mui">
      <p className="goi-y">Bấm để thêm từ danh mục mùi hương (tên đã dùng ở các sản phẩm khác), rồi nhập độ mạnh:</p>
      <div className="chon-mui-ds">
        {hien.map((d) => {
          const mau = mauMuiHuong(d.ten)
          return (
            <button key={d.ten} type="button" disabled={het} onClick={() => onChon(d.ten)}
              style={{ background: mau.nen, color: mau.chu }} title={`Đang dùng ở ${d.soSanPham} sản phẩm`}>
              + {vietHoaDau(d.ten)}
            </button>
          )
        })}
        {conLai.length > SO_MUI_HIEN_SAN && (
          <button type="button" className="chon-mui-them" onClick={() => doiXemHet(!xemHet)}>
            {xemHet ? 'Thu gọn' : `Xem tất cả (${conLai.length})`}
          </button>
        )}
      </div>
      {het && <small className="goi-y">Đã đủ {SO_MUI_TOI_DA} mùi.</small>}
    </div>
  )
}

// Lát 13 (R26) – ô "Chiết từ": tìm chai nguồn theo tên / SKU trong danh sách tồn kho, bỏ qua hàng chiết và chính nó.
function OChietTu({ nguon, boQuaId, onDoi }) {
  const [tuKhoa, setTuKhoa] = useState('')
  const [ketQua, setKetQua] = useState(null)
  const [dangTim, setDangTim] = useState(false)

  const tim = async () => {
    if (!tuKhoa.trim()) return
    setDangTim(true)
    try {
      const { data } = await axiosClient.get('/quan-tri/kho', { params: { tuKhoa: tuKhoa.trim(), kichThuoc: 8 } })
      setKetQua(data.noiDung.filter((d) => !d.chietTuSku && d.bienTheId !== boQuaId))
    } catch {
      setKetQua([])
    } finally {
      setDangTim(false)
    }
  }

  if (nguon) {
    return (
      <div className="o-chiet-tu">
        <span><code>{nguon.sku}</code> <small className="goi-y">{nguon.ten}</small></span>
        <button type="button" className="nut-phu" onClick={() => onDoi(null)}>Bỏ</button>
      </div>
    )
  }
  return (
    <div className="o-chiet-tu">
      <div className="nhom-nut">
        <input value={tuKhoa} placeholder="Tên / SKU chai gốc" aria-label="Tìm chai nguồn"
          onChange={(e) => setTuKhoa(e.target.value)}
          onKeyDown={(e) => { if (e.key === 'Enter') { e.preventDefault(); tim() } }} />
        <button type="button" className="nut-phu" onClick={tim} disabled={dangTim}>Tìm</button>
      </div>
      {ketQua && (ketQua.length === 0 ? <small className="goi-y">Không thấy chai phù hợp</small> : (
        <ul className="ds-chon-nguon">
          {ketQua.map((d) => (
            <li key={d.bienTheId}>
              <button type="button" className="nut-phu" onClick={() => {
                onDoi({ id: d.bienTheId, sku: d.sku, ten: `${d.tenSanPham} ${d.dungTichMl}ml` })
                setKetQua(null)
                setTuKhoa('')
              }}>
                {d.tenSanPham} {d.dungTichMl}ml · {d.sku}
              </button>
            </li>
          ))}
        </ul>
      ))}
    </div>
  )
}
