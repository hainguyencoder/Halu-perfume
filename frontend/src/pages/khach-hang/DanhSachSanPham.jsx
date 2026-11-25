import { useEffect, useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import axiosClient from '../../api/axiosClient.js'
import TheSanPham from '../../components/TheSanPham.jsx'
import PhanTrang from '../../components/PhanTrang.jsx'
import DuongDan from '../../components/DuongDan.jsx'
import HopLoc from '../../components/HopLoc.jsx'
import { Dong } from '../../components/BieuTuong.jsx'
import { TEN_GIOI_TINH, TEN_NONG_DO, TEN_SAP_XEP } from '../../utils/sanPham.js'
import { laLienKetNgoai } from '../../utils/noiDung.js'
import { docLoi } from '../../utils/loi.js'
import anhUuDai from '../../assets/trang-chu/uu-dai.webp'
import KhungCho from '../../components/KhungCho.jsx'
import useHienKhiCuon from '../../utils/useHienKhiCuon.js'

const MUC_GIA = [
  { nhan: 'Mọi mức giá', giaTu: '', giaDen: '' },
  { nhan: 'Dưới 1 triệu', giaTu: '', giaDen: '999999' },
  { nhan: '1 – 3 triệu', giaTu: '1000000', giaDen: '3000000' },
  { nhan: '3 – 5 triệu', giaTu: '3000000', giaDen: '5000000' },
  { nhan: 'Trên 5 triệu', giaTu: '5000000', giaDen: '' },
]

const tuBang = (bang, tatCa) => [{ giaTri: '', nhan: tatCa }, ...Object.entries(bang).map(([k, v]) => ({ giaTri: k, nhan: v }))]
const LC_GIOI_TINH = tuBang(TEN_GIOI_TINH, 'Nam, nữ, unisex')
const LC_NONG_DO = tuBang(TEN_NONG_DO, 'Mọi nồng độ')
const LC_SAP_XEP = Object.entries(TEN_SAP_XEP).map(([k, v]) => ({ giaTri: k, nhan: v }))
const LC_GIA = MUC_GIA.map((m, i) => ({ giaTri: i ? String(i) : '', nhan: m.nhan }))

// Danh sách sản phẩm theo frame "Products List page" (UI-2): breadcrumb, tiêu đề + đường kẻ nhấn, thanh "Lọc theo"
// dạng chữ thả xuống, "Sắp xếp" bên phải, lưới 4 cột, "Trang x / y", "Ưu đãi đặc biệt" (banner).
// Tìm kiếm, lọc, sắp xếp: UC01, sơ đồ S3. Bộ lọc nằm trên URL để tải lại / chia sẻ link vẫn giữ.
export default function DanhSachSanPham() {
  const [thamSo, setThamSo] = useSearchParams()
  const [ketQua, setKetQua] = useState(null)
  const [loi, setLoi] = useState(null)
  const [boLoc, setBoLoc] = useState({ danhMuc: [], thuongHieu: [], nhomHuong: [] })

  // Danh sách để chọn trong bộ lọc, tải một lần
  useEffect(() => {
    Promise.all([
      axiosClient.get('/danh-muc'),
      axiosClient.get('/thuong-hieu'),
      axiosClient.get('/san-pham/nhom-huong'),
    ]).then(([dm, th, nh]) => setBoLoc({ danhMuc: dm.data, thuongHieu: th.data, nhomHuong: nh.data }))
      .catch(() => {})
  }, [])

  const chuoiThamSo = thamSo.toString()
  useEffect(() => {
    const params = Object.fromEntries(thamSo.entries())
    let huy = false
    setLoi(null)
    axiosClient.get('/san-pham', { params: { kichThuoc: 12, ...params } })
      .then(({ data }) => { if (!huy) setKetQua(data) })
      .catch((err) => { if (!huy) setLoi(docLoi(err).thongBao) })
    return () => { huy = true }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [chuoiThamSo])

  const lay = (ten) => thamSo.get(ten) || ''

  // Đổi một hay nhiều ô lọc thì về trang đầu
  const doiLoc = (thayDoi) => {
    const moi = new URLSearchParams(thamSo)
    Object.entries(thayDoi).forEach(([k, v]) => (v === '' || v === null ? moi.delete(k) : moi.set(k, v)))
    moi.delete('trang')
    setThamSo(moi)
  }

  const doiTrang = (trang) => {
    const moi = new URLSearchParams(thamSo)
    moi.set('trang', trang)
    setThamSo(moi)
    window.scrollTo({ top: 0, behavior: 'smooth' })
  }

  const viTriGia = MUC_GIA.findIndex((m) => m.giaTu === lay('giaTu') && m.giaDen === lay('giaDen'))
  const doiGia = (g) => { const m = MUC_GIA[Number(g) || 0]; doiLoc({ giaTu: m.giaTu, giaDen: m.giaDen }) }

  const danhMuc = boLoc.danhMuc.find((d) => String(d.id) === lay('danhMucId'))
  const thuongHieu = boLoc.thuongHieu.find((t) => String(t.id) === lay('thuongHieuId'))
  const tuKhoa = lay('tuKhoa')

  // Các bộ lọc đang bật, hiện thành thẻ có nút bỏ
  const dangLoc = [
    tuKhoa && { khoa: 'tuKhoa', nhan: `“${tuKhoa}”`, bo: { tuKhoa: '' } },
    lay('danhMucId') && { khoa: 'danhMucId', nhan: danhMuc?.ten || 'Danh mục', bo: { danhMucId: '' } },
    lay('nhomHuong') && { khoa: 'nhomHuong', nhan: lay('nhomHuong'), bo: { nhomHuong: '' } },
    lay('gioiTinh') && { khoa: 'gioiTinh', nhan: TEN_GIOI_TINH[lay('gioiTinh')] || lay('gioiTinh'), bo: { gioiTinh: '' } },
    lay('thuongHieuId') && { khoa: 'thuongHieuId', nhan: thuongHieu?.ten || 'Thương hiệu', bo: { thuongHieuId: '' } },
    lay('nongDo') && { khoa: 'nongDo', nhan: TEN_NONG_DO[lay('nongDo')] || lay('nongDo'), bo: { nongDo: '' } },
    (lay('giaTu') || lay('giaDen')) && {
      khoa: 'gia', nhan: viTriGia > 0 ? MUC_GIA[viTriGia].nhan : 'Khoảng giá', bo: { giaTu: '', giaDen: '' },
    },
    lay('conHang') === 'true' && { khoa: 'conHang', nhan: 'Còn hàng', bo: { conHang: '' } },
  ].filter(Boolean)

  const xoaHet = () => {
    const sapXep = lay('sapXep')
    setThamSo(sapXep ? new URLSearchParams({ sapXep }) : new URLSearchParams())
  }

  const tieuDe = tuKhoa ? `Kết quả cho “${tuKhoa}”` : danhMuc ? danhMuc.ten : 'Tất cả sản phẩm'
  const coLocKhac = dangLoc.length > 0

  return (
    <div className="trang-san-pham">
      <DuongDan muc={tuKhoa || danhMuc ? [{ nhan: 'Sản phẩm', den: '/san-pham' }, { nhan: tieuDe }] : [{ nhan: 'Sản phẩm' }]} />

      <header className="dsp-dau">
        <h1>{tieuDe}</h1>
      </header>

      <div className="thanh-loc" role="group" aria-label="Lọc và sắp xếp sản phẩm">
        <div className="thanh-loc-trai">
          <span className="nhan-loc">Lọc theo</span>
          <HopLoc nhan="Danh mục" giaTri={lay('danhMucId')} doi={(g) => doiLoc({ danhMucId: g })}
            luaChon={[{ giaTri: '', nhan: 'Mọi danh mục' }, ...boLoc.danhMuc.map((d) => ({ giaTri: String(d.id), nhan: d.ten }))]} />
          <HopLoc nhan="Nhóm hương" giaTri={lay('nhomHuong')} doi={(g) => doiLoc({ nhomHuong: g })}
            luaChon={[{ giaTri: '', nhan: 'Mọi nhóm hương' }, ...boLoc.nhomHuong.map((n) => ({ giaTri: n, nhan: n }))]} />
          <HopLoc nhan="Giới tính" giaTri={lay('gioiTinh')} doi={(g) => doiLoc({ gioiTinh: g })} luaChon={LC_GIOI_TINH} />
          <HopLoc nhan="Thương hiệu" giaTri={lay('thuongHieuId')} doi={(g) => doiLoc({ thuongHieuId: g })}
            luaChon={[{ giaTri: '', nhan: 'Mọi thương hiệu' }, ...boLoc.thuongHieu.map((t) => ({ giaTri: String(t.id), nhan: t.ten }))]} />
          <HopLoc nhan="Nồng độ" giaTri={lay('nongDo')} doi={(g) => doiLoc({ nongDo: g })} luaChon={LC_NONG_DO} />
          <HopLoc nhan="Khoảng giá" giaTri={viTriGia > 0 ? String(viTriGia) : ''} doi={doiGia} luaChon={LC_GIA} />
          <button type="button" className={`nut-hop-loc ${lay('conHang') === 'true' ? 'dang-loc' : ''}`}
            aria-pressed={lay('conHang') === 'true'}
            onClick={() => doiLoc({ conHang: lay('conHang') === 'true' ? '' : 'true' })}>
            <span className="o-vuong" aria-hidden="true" />Còn hàng
          </button>
        </div>
        <HopLoc nhan="Sắp xếp" hienNhan canPhai giaTri={lay('sapXep')} macDinh="MOI_NHAT"
          doi={(g) => doiLoc({ sapXep: g === 'MOI_NHAT' ? '' : g })} luaChon={LC_SAP_XEP} />
      </div>

      <div className="thanh-ket-qua" aria-live="polite">
        <span>{ketQua ? `${ketQua.tongSo} sản phẩm` : ''}</span>
        {dangLoc.length > 0 && (
          <ul className="the-dang-loc" aria-label="Bộ lọc đang dùng">
            {dangLoc.map((l) => (
              <li key={l.khoa}>
                <button type="button" onClick={() => doiLoc(l.bo)} aria-label={`Bỏ lọc ${l.nhan}`}>
                  {l.nhan}<Dong co={14} />
                </button>
              </li>
            ))}
            {dangLoc.length > 1 && (
              <li><button type="button" className="xoa-het" onClick={xoaHet}>Xóa tất cả</button></li>
            )}
          </ul>
        )}
      </div>

      {loi && <p className="thong-bao loi">{loi}</p>}
      {!ketQua && !loi && <KhungCho kieu="the" />}
      {ketQua && ketQua.noiDung.length === 0 && (
        <div className="dsp-trong">
          <p>Không tìm thấy sản phẩm phù hợp. Thử bỏ bớt bộ lọc hoặc đổi từ khóa.</p>
          <div className="nhom-nut">
            {coLocKhac && <button type="button" className="nut-phu" onClick={xoaHet}>Xóa bộ lọc</button>}
            <Link to="/goi-y" className="nut">Để HALU gợi ý mùi hương</Link>
          </div>
        </div>
      )}
      {ketQua && ketQua.noiDung.length > 0 && (
        <>
          <div className="luoi-san-pham">
            {ketQua.noiDung.map((sp) => <TheSanPham key={sp.id} sanPham={sp} />)}
          </div>
          <PhanTrang trang={ketQua.trang} tongTrang={ketQua.tongTrang} doiTrang={doiTrang} />
        </>
      )}

      <UuDaiDacBiet />
    </div>
  )
}

// "Special Offers": tối đa 2 banner (lát 10), xen kẽ ảnh trái / phải như Figma. Ảnh banner giữ nguyên tỉ lệ 16:5
// (thường đã có chữ) nên không cắt; chữ bên cạnh là tiêu đề banner. Chưa có banner → một khối mời dùng gợi ý mùi hương.
function UuDaiDacBiet() {
  const [banner, setBanner] = useState(null)
  const ref = useHienKhiCuon()

  useEffect(() => {
    axiosClient.get('/banner').then(({ data }) => setBanner(data.slice(0, 2))).catch(() => setBanner([]))
  }, [])

  if (banner === null) return null
  return (
    <section ref={ref} className="dsp-uu-dai" aria-labelledby="tieu-de-uu-dai">
      <h2 id="tieu-de-uu-dai">Ưu đãi đặc biệt</h2>
      {banner.length > 0 ? banner.map((b, i) => (
        <article key={b.id} className={`khoi-uu-dai tran-vien ${i % 2 ? 'dao' : ''}`}>
          <div className="khoi-uu-dai-khung">
            <LienKetBanner lienKet={b.lienKet} className="khoi-uu-dai-anh" tabIndex={-1}>
              <img src={b.anh} alt="" loading="lazy" />
            </LienKetBanner>
            <div className="khoi-uu-dai-chu">
              <p className="nhan-uu-dai">Ưu đãi có hạn</p>
              <h3>{b.tieuDe}</h3>
              {b.lienKet && <LienKetBanner lienKet={b.lienKet} className="nut-phu">Xem ưu đãi</LienKetBanner>}
            </div>
          </div>
        </article>
      )) : (
        <article className="khoi-uu-dai tran-vien">
          <div className="khoi-uu-dai-khung">
            <Link to="/goi-y" className="khoi-uu-dai-anh anh-cao" tabIndex={-1}>
              <img className="anh-lanh" src={anhUuDai} alt="" loading="lazy" />
            </Link>
            <div className="khoi-uu-dai-chu">
              <p className="nhan-uu-dai">Miễn phí, chỉ 1 phút</p>
              <h3>Chưa biết chọn mùi nào?</h3>
              <p className="phu-de">Để HALU gợi ý mùi hương hợp với bạn</p>
              <p>Trả lời 4 câu hỏi ngắn về người dùng, dịp dùng, mùi bạn thích và ngân sách – HALU chọn ra những chai hợp nhất.</p>
              <Link to="/goi-y" className="nut-phu">Bắt đầu ngay</Link>
            </div>
          </div>
        </article>
      )}
    </section>
  )
}

function LienKetBanner({ lienKet, children, ...props }) {
  if (!lienKet) return <div {...props}>{children}</div>
  if (laLienKetNgoai(lienKet)) return <a href={lienKet} target="_blank" rel="noopener noreferrer" {...props}>{children}</a>
  return <Link to={lienKet} {...props}>{children}</Link>
}
