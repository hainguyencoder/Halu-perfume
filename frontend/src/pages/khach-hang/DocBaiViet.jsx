import { useState } from 'react'
import { Link, Navigate, useParams } from 'react-router-dom'
import DuongDan from '../../components/DuongDan.jsx'
import NoiDungBaiViet from '../../components/NoiDungBaiViet.jsx'
import { Facebook, LienKet, MuiTenPhai, MuiTenTrai } from '../../components/BieuTuong.jsx'
import { dinhDangNgay } from '../../utils/donHang.js'
import { LOAI_BAI_VIET } from '../../utils/noiDung.js'
import { useBaiViet, useTieuDeTab } from '../../utils/baiViet.js'
import KhungCho from '../../components/KhungCho.jsx'
import { useHopThoai } from '../../store/HopThoaiContext.jsx'

// Trang Giới thiệu / Dịch vụ có bố cục riêng (UI-4): mở bằng /bai-viet/<slug> thì chuyển sang đó
const TRANG_RIENG = { 'gioi-thieu': '/gioi-thieu', 'dich-vu': '/dich-vu' }

// Đọc một bài viết (UC15) theo frame "Blog page": ngày + loại ở giữa, tiêu đề lớn, ảnh bìa, nội dung,
// cuối trang chia sẻ và chuyển bài trước / sau (chỉ tin tức).
export default function DocBaiViet() {
  const { slug } = useParams()
  const { bai, loi } = useBaiViet(slug)
  useTieuDeTab(bai?.tieuDe)

  if (TRANG_RIENG[slug]) return <Navigate to={TRANG_RIENG[slug]} replace />
  if (loi) {
    return (
      <div className="dsp-trong">
        <p className="thong-bao loi">{loi}</p>
        <Link to="/tin-tuc" className="nut-phu">Xem các bài viết khác</Link>
      </div>
    )
  }
  if (!bai) return <KhungCho kieu="chu" soLuong={8} />

  const laTinTuc = bai.loai === 'TIN_TUC'
  return (
    <article className="trang-doc-bai">
      <DuongDan muc={[
        laTinTuc ? { nhan: 'Tin tức', den: '/tin-tuc' } : { nhan: LOAI_BAI_VIET[bai.loai]?.ten || 'Bài viết' },
        { nhan: bai.tieuDe },
      ]} />
      <header className="db-dau">
        <p>
          {laTinTuc
            ? <time dateTime={bai.ngayDang?.slice(0, 10)}>{dinhDangNgay(bai.ngayDang?.slice(0, 10))}</time>
            : <>Cập nhật <time dateTime={bai.ngayCapNhat?.slice(0, 10)}>{dinhDangNgay(bai.ngayCapNhat?.slice(0, 10))}</time></>}
          <br />{LOAI_BAI_VIET[bai.loai]?.ten}
        </p>
        <h1 className="bv-tieu-de-lon">{bai.tieuDe}</h1>
      </header>
      {bai.anhBia && <img className="db-anh-bia" src={bai.anhBia} alt="" />}
      <NoiDungBaiViet noiDung={bai.noiDung} className="db-noi-dung" />
      <ChanBai bai={bai} />
    </article>
  )
}

// "Previous Post · Share On · Next Post"
function ChanBai({ bai }) {
  const { thongBao } = useHopThoai()
  const [daChep, setDaChep] = useState(false)
  const url = window.location.href.split('#')[0]

  const chepLienKet = async () => {
    try {
      await navigator.clipboard.writeText(url)
      setDaChep(true)
      setTimeout(() => setDaChep(false), 2000)
    } catch {
      thongBao({ tieuDe: 'Sao chép liên kết bài viết', noiDung: 'Trình duyệt chưa cho tự sao chép – bạn hãy sao chép liên kết dưới đây.', lienKet: url, nutDongY: 'Đóng' })
    }
  }

  return (
    <footer className="db-chan">
      <div className="db-chuyen truoc">
        {bai.baiTruoc && (
          <Link to={`/bai-viet/${bai.baiTruoc.slug}`} title={bai.baiTruoc.tieuDe}>
            <MuiTenTrai co={16} /><span><small>Bài trước</small>{bai.baiTruoc.tieuDe}</span>
          </Link>
        )}
      </div>
      <div className="db-chia-se">
        <span>Chia sẻ</span>
        <div>
          <a href={`https://www.facebook.com/sharer/sharer.php?u=${encodeURIComponent(url)}`} target="_blank" rel="noreferrer"
            className="nut-tron" aria-label="Chia sẻ lên Facebook (mở tab mới)"><Facebook co={20} /></a>
          <button type="button" className="nut-tron" onClick={chepLienKet} aria-label="Sao chép liên kết bài viết">
            <LienKet co={20} />
          </button>
        </div>
        <small aria-live="polite">{daChep ? 'Đã sao chép liên kết' : ''}</small>
      </div>
      <div className="db-chuyen sau">
        {bai.baiSau && (
          <Link to={`/bai-viet/${bai.baiSau.slug}`} title={bai.baiSau.tieuDe}>
            <span><small>Bài sau</small>{bai.baiSau.tieuDe}</span><MuiTenPhai co={16} />
          </Link>
        )}
      </div>
    </footer>
  )
}
