import { Fragment, useEffect, useState } from 'react'
import { Link, useLocation, useParams } from 'react-router-dom'
import axiosClient from '../../api/axiosClient.js'
import ChonSoLuong from '../../components/ChonSoLuong.jsx'
import DaiTruot from '../../components/DaiTruot.jsx'
import DuongDan from '../../components/DuongDan.jsx'
import HoSoMuiHuong, { coTheHoSo } from '../../components/HoSoMuiHuong.jsx'
import KhungDanhGia from '../../components/KhungDanhGia.jsx'
import { SoSao } from '../../components/SoSao.jsx'
import NutYeuThich from '../../components/NutYeuThich.jsx'
import TheSanPham from '../../components/TheSanPham.jsx'
import { MuiTenPhai, MuiTenTrai } from '../../components/BieuTuong.jsx'
import KhungCho from '../../components/KhungCho.jsx'
import { useGioHang } from '../../store/GioHangContext.jsx'
import { useThongBaoNhanh } from '../../store/ThongBaoNhanhContext.jsx'
import { TEN_GIOI_TINH, TEN_NONG_DO, dinhDangTien } from '../../utils/sanPham.js'
import { docLoi } from '../../utils/loi.js'
// Tháp hương (UI-3 nâng cấp 2026-11-24: hình tháp chữ, bỏ ảnh minh họa): chữ lấy từ SanPham.huongDau / huongGiua / huongCuoi,
// thời gian là mốc chung của nước hoa (không đo riêng từng chai). Đỉnh tháp = hương đầu (hẹp nhất), đáy = hương cuối.
const THAP_HUONG = [
  { khoa: 'huongDau', ten: 'Hương đầu', thoiGian: '5–15 phút' },
  { khoa: 'huongGiua', ten: 'Hương giữa', thoiGian: '20–60 phút' },
  { khoa: 'huongCuoi', ten: 'Hương cuối', thoiGian: 'hơn 6 giờ' },
]

// "Cam bergamot tươi mát, đan xen tiêu Sichuan và hạt (A, B)" → các nốt: tách theo dấu phẩy, chấm phẩy, "và", "&"
// nằm ngoài ngoặc đơn; viết hoa chữ đầu mỗi nốt
function tachNot(chu) {
  const not = []
  let hienTai = ''
  let sau = 0 // đang ở trong bao nhiêu lớp ngoặc
  // Mỗi chữ "và" / "&" đứng riêng thành một mảnh để biết nó nằm trong hay ngoài ngoặc
  for (const manh of (chu || '').split(/(\s+(?:và|&)\s+)/i)) {
    if (/^\s+(và|&)\s+$/i.test(manh)) {
      if (sau === 0) { not.push(hienTai); hienTai = '' } else hienTai += manh
      continue
    }
    for (const kt of manh) {
      if (kt === '(') sau++
      if (kt === ')') sau = Math.max(0, sau - 1)
      if ((kt === ',' || kt === ';') && sau === 0) { not.push(hienTai); hienTai = '' } else hienTai += kt
    }
  }
  not.push(hienTai)
  return not.map((n) => n.trim().replace(/\.$/, '')).filter(Boolean).map((n) => n.charAt(0).toUpperCase() + n.slice(1))
}
const SO_KHAM_PHA = 8

// Dòng tiêu đề trong mô tả: bắt đầu bằng "## ", hoặc dòng ngắn (≤ 120 ký tự, ≤ 20 chữ) không kết thúc bằng dấu câu
// và có đoạn văn theo sau – kiểu mô tả dán từ web khác ("Cảm xúc thăng hoa cùng hương thơm Sauvage EDP")
const laTieuDe = (dong, coDongSau) => dong.startsWith('## ')
  || (coDongSau && dong.length <= 120 && dong.split(/\s+/).length <= 20 && !/[.!?…,;:"”')\]]$/.test(dong))

// Mô tả: mỗi dòng một đoạn; dòng tiêu đề mở một mục mới (như "The Golden Overture" của Figma)
function chiaMoTa(moTa) {
  const dong = (moTa || '').split('\n').map((d) => d.trim()).filter(Boolean)
  const muc = []
  dong.forEach((d, i) => {
    if (laTieuDe(d, i < dong.length - 1)) muc.push({ tieuDe: d.replace(/^##\s+/, ''), doan: [] })
    else if (muc.length === 0) muc.push({ tieuDe: null, doan: [d] })
    else muc[muc.length - 1].doan.push(d)
  })
  return muc
}

const phanTramGiam = (b) => (b.giaKhuyenMai && b.gia > b.giaHienTai ? Math.round((1 - b.giaHienTai / b.gia) * 100) : 0)

// Chi tiết sản phẩm (frame "Product Detail page"): ảnh, chọn dung tích, giá, còn hàng (sơ đồ S3); thêm vào giỏ (S6),
// yêu thích (S5); mô tả, tháp hương, khung đánh giá (S11), khám phá thêm sản phẩm cùng danh mục
export default function ChiTietSanPham() {
  const { slug } = useParams()
  const location = useLocation()
  const { gio, them } = useGioHang()
  const { bao } = useThongBaoNhanh()
  const [sp, setSp] = useState(null)
  const [loi, setLoi] = useState(null)
  const [anhDangXem, setAnhDangXem] = useState(0)
  const [bienTheId, setBienTheId] = useState(null)
  const [soLuong, setSoLuong] = useState(1)
  const [dangThem, setDangThem] = useState(false)
  const [ketQuaThem, setKetQuaThem] = useState(null) // { thanhCong, thongBao }

  const themVaoGio = async () => {
    setDangThem(true)
    setKetQuaThem(null)
    try {
      await them(bienTheId, soLuong)
      // Thành công: thông báo nhỏ góc màn hình (UI-M nâng cấp); lỗi vẫn hiện ngay dưới nút
      bao('Đã thêm vào giỏ hàng.', { lienKet: { den: '/gio-hang', nhan: 'Xem giỏ →' } })
      setSoLuong(1)
    } catch (err) {
      setKetQuaThem({ thanhCong: false, thongBao: err.message })
    } finally {
      setDangThem(false)
    }
  }

  const chonBienThe = (id) => {
    setBienTheId(id)
    setKetQuaThem(null)
  }

  useEffect(() => {
    let huy = false
    setSp(null)
    setLoi(null)
    setSoLuong(1)
    setKetQuaThem(null)
    axiosClient.get(`/san-pham/${encodeURIComponent(slug)}`)
      .then(({ data }) => {
        if (huy) return
        setSp(data)
        // Ảnh chính xem trước
        setAnhDangXem(Math.max(0, data.hinhAnh.findIndex((a) => a.laAnhChinh)))
        // Mặc định chọn dung tích đầu tiên còn hàng, không có thì dung tích đầu tiên
        setBienTheId((data.bienThe.find((b) => b.conHang) || data.bienThe[0])?.id ?? null)
      })
      .catch((err) => { if (!huy) setLoi(docLoi(err).thongBao) })
    return () => { huy = true }
  }, [slug])

  // Mở từ link "Đánh giá" (trang đơn hàng, sau khi đăng nhập): cuộn tới khung đánh giá khi trang đã tải
  const daTai = Boolean(sp)
  useEffect(() => {
    if (daTai && location.hash === '#danh-gia') {
      document.getElementById('danh-gia')?.scrollIntoView({ behavior: 'smooth' })
    }
  }, [daTai, location.hash])

  // Điểm trung bình có thể đổi khi khách xóa đánh giá đang hiện
  const taiDiem = () => {
    axiosClient.get(`/san-pham/${encodeURIComponent(slug)}`)
      .then(({ data }) => setSp((cu) => (cu ? { ...cu, diemTrungBinh: data.diemTrungBinh, soDanhGia: data.soDanhGia } : cu)))
      .catch(() => {})
  }

  if (loi) {
    return (
      <div className="trong">
        <p className="thong-bao loi">{loi}</p>
        <Link to="/san-pham">← Xem sản phẩm khác</Link>
      </div>
    )
  }
  if (!sp) return <KhungCho kieu="chi-tiet" />

  const bt = sp.bienThe.find((b) => b.id === bienTheId)
  const anhChinh = (sp.hinhAnh.find((a) => a.laAnhChinh) || sp.hinhAnh[0])?.url
  const moTa = chiaMoTa(sp.moTa)
  const thapHuong = THAP_HUONG.filter((t) => sp[t.khoa])
  const th = sp.thuongHieu
  const giam = bt ? phanTramGiam(bt) : 0
  const coHoSo = coTheHoSo(sp.hoSoMuiHuong)

  return (
    <div className="ct">
      <DuongDan muc={[
        { nhan: 'Sản phẩm', den: '/san-pham' },
        { nhan: sp.danhMuc.ten, den: `/san-pham?danhMucId=${sp.danhMuc.id}` },
        { nhan: sp.ten },
      ]} />

      <div className={`ct-tren ${coHoSo ? 'co-ho-so' : ''}`}>
        <BoAnh hinhAnh={sp.hinhAnh} ten={sp.ten} dangXem={anhDangXem} doi={setAnhDangXem} />

        <div className="ct-thong-tin">
          <Link to={`/san-pham?thuongHieuId=${th.id}`} className="ct-thuong-hieu" title={`Xem sản phẩm ${th.ten}`}>
            {/* Có thẻ hồ sơ mùi hương thì logo nằm ở thẻ đó, ở đây chỉ ghi tên */}
            {th.logo && !coHoSo ? <LogoThuongHieu th={th} /> : <span className="thuong-hieu">{th.ten}</span>}
            {th.quocGia && <span className="ct-xuat-xu">{th.quocGia}</span>}
          </Link>
          <h1>{sp.ten}</h1>
          {sp.khauHieu && <p className="ct-khau-hieu">{sp.khauHieu}</p>}
          <a href="#danh-gia" className="dong-sao ct-sao">
            {sp.soDanhGia > 0
              ? <><SoSao diem={sp.diemTrungBinh} /> <span>{sp.diemTrungBinh} ({sp.soDanhGia})</span> <u>Xem đánh giá</u></>
              : <u>Chưa có đánh giá</u>}
          </a>
          <p className="the-nho">
            <span>{TEN_NONG_DO[sp.nongDo]}</span>
            <span>{TEN_GIOI_TINH[sp.gioiTinh]}</span>
            {sp.nhomHuong && <Link to={`/san-pham?nhomHuong=${encodeURIComponent(sp.nhomHuong)}`}>{sp.nhomHuong}</Link>}
          </p>

          <p className="ct-nhan-chon">Dung tích: <strong>{bt ? `${bt.dungTichMl} ml` : '—'}</strong></p>
          <div className="ct-dung-tich" role="radiogroup" aria-label="Dung tích">
            {sp.bienThe.map((b) => (
              <button type="button" key={b.id} role="radio" aria-checked={b.id === bienTheId}
                className={`${b.id === bienTheId ? 'dang-chon' : ''} ${b.conHang ? '' : 'het'}`}
                onClick={() => chonBienThe(b.id)} title={b.conHang ? undefined : 'Tạm hết hàng'}>
                <span className="ct-dung-tich-anh">
                  {anhChinh ? <img src={anhChinh} alt="" /> : null}
                  {phanTramGiam(b) > 0 && <em>-{phanTramGiam(b)}%</em>}
                </span>
                <strong>{b.dungTichMl} ml</strong>
                <small>{b.conHang ? dinhDangTien(b.giaHienTai) : 'Hết hàng'}</small>
              </button>
            ))}
          </div>

          {bt && (
            <p className="gia ct-gia">
              <span>{dinhDangTien(bt.giaHienTai)}</span>
              {bt.giaKhuyenMai && <s>{dinhDangTien(bt.gia)}</s>}
              {giam > 0 && <em className="ct-giam">-{giam}%</em>}
            </p>
          )}
          {giam > 0 && <p className="ct-tiet-kiem">Tiết kiệm {dinhDangTien(bt.gia - bt.giaHienTai)}</p>}
          {bt && (
            <p className={`ct-ton ${bt.conHang ? 'con-hang' : 'het-hang'}`}>
              {bt.conHang ? '● Còn hàng' : '● Tạm hết hàng'}
              <small> · SKU {bt.sku}</small>
            </p>
          )}

          <div className="ct-so-luong">
            {bt?.conHang && (
              <label>
                <span>Số lượng</span>
                <ChonSoLuong giaTri={soLuong} toiDa={gio.soLuongToiDa} disabled={dangThem}
                  onDoi={(sl) => { setSoLuong(sl); setKetQuaThem(null) }} />
              </label>
            )}
            <NutYeuThich sanPhamId={sp.id} coChu />
          </div>
          <button type="button" className="ct-them" onClick={themVaoGio} disabled={!bt?.conHang || dangThem}>
            {!bt?.conHang ? 'Tạm hết hàng' : dangThem ? 'Đang thêm…' : 'Thêm vào giỏ'}
          </button>
          {/* Lát 13: báo trước khi mua – hàng chiết không đổi trả */}
          {sp.danhMuc.choPhepDoiTra === false && (
            <p className="nhan-khong-doi-tra">Hàng chiết – không áp dụng đổi trả</p>
          )}
          {ketQuaThem && (
            <p className={`thong-bao ${ketQuaThem.thanhCong ? 'thanh-cong' : 'loi'}`} role="status">
              {ketQuaThem.thongBao}
              {ketQuaThem.thanhCong && <> <Link to="/gio-hang">Xem giỏ hàng →</Link></>}
            </p>
          )}
        </div>

        <HoSoMuiHuong hoSo={sp.hoSoMuiHuong} thuongHieu={th} />
      </div>

      <div className={`ct-muc ct-mo-ta-va-thong-so ${moTa.length ? '' : 'mot-cot'}`}>
        {moTa.length > 0 && (
          <section className="ct-mo-ta" aria-label="Mô tả sản phẩm">
            {moTa.map((m, i) => (
              <div key={i} className="ct-doan">
                {(m.tieuDe || i === 0) && <h2>{m.tieuDe || 'Thông tin sản phẩm'}</h2>}
                {m.doan.map((d, j) => <p key={j}>{d}</p>)}
              </div>
            ))}
          </section>
        )}
        <ThongSo sp={sp} bt={bt} />
      </div>

      {thapHuong.length > 0 && (
        <section className="ct-muc" aria-labelledby="ct-thap-huong">
          <h2 id="ct-thap-huong">Tháp hương</h2>
          <ol className="ct-thap-huong">
            {thapHuong.map((t) => (
              <li key={t.khoa} className={`tang-${t.khoa}`}>
                <p className="tang-ten"><strong>{t.ten}</strong> <span>· {t.thoiGian}</span></p>
                <p className="tang-not">
                  {tachNot(sp[t.khoa]).map((n, i) => <Fragment key={i}>{i > 0 && ' '}<span>{n}</span></Fragment>)}
                </p>
              </li>
            ))}
          </ol>
          <p className="ct-thap-chu-thich">
            Hương đầu là mùi bạn ngửi thấy ngay khi xịt, hương giữa là "trái tim" của mùi hương, hương cuối lưu lại lâu nhất trên da.
          </p>
        </section>
      )}

      <KhungDanhGia sanPham={sp} onDoiDiem={taiDiem} />

      <KhamPhaThem sanPham={sp} />
    </div>
  )
}

// Logo thương hiệu (ảnh quản trị nhập); ảnh lỗi thì hiện tên chữ
function LogoThuongHieu({ th }) {
  const [loi, setLoi] = useState(false)
  if (loi) return <span className="thuong-hieu">{th.ten}</span>
  return <img className="ct-logo" src={th.logo} alt={th.ten} onError={() => setLoi(true)} />
}

// Bảng "Thông tin chi tiết": mọi thuộc tính quản trị đã nhập cho sản phẩm, thương hiệu, danh mục, dung tích đang chọn
function ThongSo({ sp, bt }) {
  const th = sp.thuongHieu
  const dong = [
    ['Thương hiệu', <Link key="th" to={`/san-pham?thuongHieuId=${th.id}`}>{th.ten}</Link>],
    th.quocGia && ['Xuất xứ thương hiệu', th.quocGia],
    ['Danh mục', <Link key="dm" to={`/san-pham?danhMucId=${sp.danhMuc.id}`}>{sp.danhMuc.ten}</Link>],
    ['Nồng độ', TEN_NONG_DO[sp.nongDo]],
    ['Giới tính', TEN_GIOI_TINH[sp.gioiTinh]],
    sp.nhomHuong && ['Nhóm hương', <Link key="nh" to={`/san-pham?nhomHuong=${encodeURIComponent(sp.nhomHuong)}`}>{sp.nhomHuong}</Link>],
    sp.bienThe.length > 0 && ['Dung tích', sp.bienThe.map((b) => `${b.dungTichMl} ml`).join(' · ')],
    bt && ['Mã sản phẩm', bt.sku],
    ['Đổi trả', sp.danhMuc.choPhepDoiTra === false
      ? 'Không áp dụng (hàng chiết)'
      : 'Được đổi trả theo chính sách của HALU'],
  ].filter(Boolean)
  return (
    <aside className="ct-thong-so" aria-labelledby="ct-thong-so">
      <h2 id="ct-thong-so">Thông tin chi tiết</h2>
      <dl>
        {dong.map(([nhan, giaTri]) => (
          <div key={nhan}>
            <dt>{nhan}</dt>
            <dd>{giaTri}</dd>
          </div>
        ))}
      </dl>
    </aside>
  )
}

// Ảnh lớn (vuông, như ảnh sản phẩm quản trị tải lên) + hàng ảnh nhỏ để chọn, mũi tên hai bên khi có nhiều ảnh
function BoAnh({ hinhAnh, ten, dangXem, doi }) {
  const so = hinhAnh.length
  const anh = hinhAnh[dangXem]
  const sang = (buoc) => doi((dangXem + buoc + so) % so)
  return (
    <div className="ct-bo-anh">
      <div className="ct-anh-lon">
        {anh ? <img src={anh.url} alt={ten} /> : <span>Chưa có ảnh</span>}
        {so > 1 && (
          <>
            <button type="button" className="ct-anh-nut truoc" aria-label="Ảnh trước" onClick={() => sang(-1)}><MuiTenTrai co={24} /></button>
            <button type="button" className="ct-anh-nut sau" aria-label="Ảnh sau" onClick={() => sang(1)}><MuiTenPhai co={24} /></button>
          </>
        )}
      </div>
      {so > 1 && (
        <div className="ct-anh-nho">
          {hinhAnh.map((a, i) => (
            <button type="button" key={a.id} className={i === dangXem ? 'dang-chon' : ''} aria-current={i === dangXem}
              aria-label={`Xem ảnh ${i + 1} / ${so}`} onClick={() => doi(i)}>
              <img src={a.url} alt="" loading="lazy" />
            </button>
          ))}
        </div>
      )}
    </div>
  )
}

// "Discover More": sản phẩm cùng danh mục (bán chạy trước); ít hơn 4 thì thêm sản phẩm bán chạy của cửa hàng
function KhamPhaThem({ sanPham }) {
  const [ds, setDs] = useState(null)

  useEffect(() => {
    let huy = false
    const lay = (params) => axiosClient.get('/san-pham', { params: { sapXep: 'BAN_CHAY', kichThuoc: SO_KHAM_PHA + 1, ...params } })
      .then(({ data }) => data.noiDung).catch(() => [])
    Promise.all([lay({ danhMucId: sanPham.danhMuc.id }), lay({})]).then(([cungDanhMuc, banChay]) => {
      if (huy) return
      const daCo = new Set([sanPham.id])
      const ketQua = []
      for (const s of [...cungDanhMuc, ...(cungDanhMuc.length > 4 ? [] : banChay)]) {
        if (daCo.has(s.id) || ketQua.length >= SO_KHAM_PHA) continue
        daCo.add(s.id)
        ketQua.push(s)
      }
      setDs(ketQua)
    })
    return () => { huy = true }
  }, [sanPham.id, sanPham.danhMuc.id])

  if (!ds?.length) return null
  return (
    <section className="tc-muc" aria-labelledby="ct-kham-pha">
      <h2 id="ct-kham-pha" className="tc-tieu-de">Khám phá thêm</h2>
      <DaiTruot key={sanPham.id}>{ds.map((s) => <TheSanPham key={s.id} sanPham={s} />)}</DaiTruot>
    </section>
  )
}
