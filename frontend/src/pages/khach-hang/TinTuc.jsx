import { useEffect, useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import axiosClient from '../../api/axiosClient.js'
import DuongDan from '../../components/DuongDan.jsx'
import HopLoc from '../../components/HopLoc.jsx'
import TheBaiViet from '../../components/TheBaiViet.jsx'
import { TimKiem, Dong } from '../../components/BieuTuong.jsx'
import { docLoi } from '../../utils/loi.js'
import { useTieuDeTab } from '../../utils/baiViet.js'
import anh1 from '../../assets/tin-tuc/ghep-1.webp'
import anh2 from '../../assets/tin-tuc/ghep-2.webp'
import anh3 from '../../assets/tin-tuc/ghep-3.webp'
import anh4 from '../../assets/tin-tuc/ghep-4.webp'
import KhungCho from '../../components/KhungCho.jsx'

const MOI_LAN = 9
const LC_SAP_XEP = [
  { giaTri: 'MOI_NHAT', nhan: 'Mới nhất' },
  { giaTri: 'CU_NHAT', nhan: 'Cũ nhất' },
]

// Tin tức & cẩm nang (UC15) theo frame "Blogs collection": lời mở đầu + ảnh ghép, ô tìm, sắp xếp,
// lưới 3 thẻ bài viết, "Xem thêm" nối thêm bài. Từ khóa / cách sắp xếp nằm trên URL.
export default function TinTuc() {
  const [thamSo, setThamSo] = useSearchParams()
  const tuKhoa = thamSo.get('tuKhoa') || ''
  const sapXep = thamSo.get('sapXep') || ''
  const [oTim, setOTim] = useState(tuKhoa)
  const [ds, setDs] = useState(null)
  const [trangCuoi, setTrangCuoi] = useState(null) // { trang, tongTrang, tongSo } của lần tải gần nhất
  const [dangTai, setDangTai] = useState(false)
  const [loi, setLoi] = useState(null)
  useTieuDeTab('Tin tức')

  useEffect(() => { setOTim(tuKhoa) }, [tuKhoa])

  const tai = (trang, noiThem) => {
    setDangTai(true)
    setLoi(null)
    return axiosClient.get('/bai-viet', {
      params: { loai: 'TIN_TUC', tuKhoa: tuKhoa || undefined, sapXep: sapXep || undefined, trang, kichThuoc: MOI_LAN },
    })
      .then(({ data }) => {
        setDs((cu) => (noiThem && cu ? [...cu, ...data.noiDung.filter((b) => !cu.some((c) => c.id === b.id))] : data.noiDung))
        setTrangCuoi({ trang: data.trang, tongTrang: data.tongTrang, tongSo: data.tongSo })
      })
      .catch((err) => setLoi(docLoi(err).thongBao))
      .finally(() => setDangTai(false))
  }

  useEffect(() => {
    setDs(null)
    tai(0, false)
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [tuKhoa, sapXep])

  const doiThamSo = (moi) => {
    const t = new URLSearchParams(thamSo)
    Object.entries(moi).forEach(([k, v]) => (v ? t.set(k, v) : t.delete(k)))
    setThamSo(t, { replace: true })
  }

  const tim = (e) => {
    e.preventDefault()
    doiThamSo({ tuKhoa: oTim.trim() })
  }

  const conNua = trangCuoi && trangCuoi.trang + 1 < trangCuoi.tongTrang

  return (
    <div className="trang-tin-tuc">
      <DuongDan muc={[{ nhan: 'Tin tức' }]} />
      <h1 className="bv-tieu-de-lon">Tin tức &amp; cẩm nang</h1>

      <section className="tt-mo-dau">
        <div className="tt-mo-dau-chu">
          <h2>Khám phá nghệ thuật nước hoa</h2>
          <p>
            Chào mừng bạn đến với góc chia sẻ của HALU Perfume. Ở đây, mỗi bài viết là một hành trình nhỏ vào thế giới
            mùi hương: cách các tầng hương nối tiếp nhau, cách chọn nồng độ cho từng dịp và cách giữ mùi lâu trên da.
          </p>
          <p>
            Chúng tôi tin nước hoa là sự gặp gỡ của nghệ thuật, khoa học và cảm xúc. Hy vọng những trang viết này giúp bạn
            hiểu hơn và yêu hơn từng chai nước hoa trong bộ sưu tập của mình.
          </p>
        </div>
        <div className="tt-anh-ghep anh-lanh" aria-hidden="true">
          <img src={anh1} alt="" />
          <img src={anh2} alt="" />
          <img src={anh3} alt="" />
          <img src={anh4} alt="" />
        </div>
      </section>

      <div className="tt-thanh-cong-cu">
        <form className="tt-o-tim" role="search" onSubmit={tim}>
          <input type="search" value={oTim} onChange={(e) => setOTim(e.target.value)}
            placeholder="Tìm bài viết" aria-label="Tìm bài viết" maxLength={100} />
          <button type="submit" aria-label="Tìm"><TimKiem co={22} /></button>
        </form>
        <HopLoc nhan="Sắp xếp" hienNhan canPhai giaTri={sapXep} macDinh="MOI_NHAT"
          doi={(g) => doiThamSo({ sapXep: g === 'MOI_NHAT' ? '' : g })} luaChon={LC_SAP_XEP} />
      </div>

      {tuKhoa && (
        <div className="thanh-ket-qua" aria-live="polite">
          <span>{trangCuoi ? `${trangCuoi.tongSo} bài viết cho “${tuKhoa}”` : ''}</span>
          <ul className="the-dang-loc">
            <li>
              <button type="button" onClick={() => doiThamSo({ tuKhoa: '' })} aria-label={`Bỏ tìm “${tuKhoa}”`}>
                “{tuKhoa}” <Dong co={14} />
              </button>
            </li>
          </ul>
        </div>
      )}

      {loi && <p className="thong-bao loi">{loi}</p>}
      {!ds && !loi && <KhungCho kieu="chu" soLuong={6} />}
      {ds?.length === 0 && (
        <div className="dsp-trong">
          <p>{tuKhoa ? `Không tìm thấy bài viết nào cho “${tuKhoa}”.` : 'Chưa có bài viết nào.'}</p>
          {tuKhoa
            ? <button type="button" className="nut-phu" onClick={() => doiThamSo({ tuKhoa: '' })}>Xem mọi bài viết</button>
            : <Link to="/san-pham" className="nut-phu">Xem sản phẩm</Link>}
        </div>
      )}
      {ds?.length > 0 && (
        <ul className="luoi-bai-viet">
          {ds.map((b) => <li key={b.id}><TheBaiViet bai={b} capTieuDe="h2" /></li>)}
        </ul>
      )}
      {conNua && (
        <button type="button" className="nut nut-lon tt-xem-them" disabled={dangTai} onClick={() => tai(trangCuoi.trang + 1, true)}>
          {dangTai ? 'Đang tải…' : 'Xem thêm'}
        </button>
      )}
    </div>
  )
}
