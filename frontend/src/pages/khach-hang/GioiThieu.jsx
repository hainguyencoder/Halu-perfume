import { Link } from 'react-router-dom'
import DuongDan from '../../components/DuongDan.jsx'
import NoiDungBaiViet from '../../components/NoiDungBaiViet.jsx'
import { chiaMuc, useBaiVietCoDinh, useTieuDeTab } from '../../utils/baiViet.js'
import { GIOI_THIEU_MAC_DINH } from '../../utils/noiDungMacDinh.js'
import anhHero from '../../assets/gioi-thieu/hero.webp'
import anhCuaHang from '../../assets/gioi-thieu/cua-hang.webp'
import KhungCho from '../../components/KhungCho.jsx'

// Lỗi tải bài / đang tải: dùng chung cho Giới thiệu và Dịch vụ
export function TrangThaiTai({ loi }) {
  if (!loi) return <KhungCho kieu="chu" soLuong={6} />
  return (
    <div className="dsp-trong">
      <p className="thong-bao loi">{loi}</p>
      <Link to="/" className="nut-phu">Về trang chủ</Link>
    </div>
  )
}

// Đầu trang có ảnh nền phủ navy: tiêu đề + lời mở ("About Us", "Our Services" của Figma)
export function DauTrangAnh({ anh, tieuDe, khoi }) {
  return (
    <section className="nd-hero dai-navy tran-vien" style={{ '--anh-nen': `url(${anh})` }}>
      <div className="nd-hero-khung">
        <h1>{tieuDe}</h1>
        {khoi.length > 0 && <NoiDungBaiViet khoi={khoi} />}
      </div>
    </section>
  )
}

// Giới thiệu (frame "About Us"): ảnh lớn + lời mở; mục đầu tiên ("Our Story") trên nền bạc nhạt, chữ giữa;
// ảnh tràn viền (= ảnh bìa của bài, chưa có thì ảnh cửa hàng mặc định); các mục sau có ý con "### " xếp thành cột ("What Makes Us Unique"); phần sau "---" là lời kết.
export default function GioiThieu() {
  const { bai, loi } = useBaiVietCoDinh('gioi-thieu', GIOI_THIEU_MAC_DINH)
  useTieuDeTab(bai ? 'Giới thiệu' : null)
  if (!bai) return <TrangThaiTai loi={loi} />

  const { mo, muc } = chiaMuc(bai.noiDung)
  // Ảnh tràn viền: ảnh bìa của bài (tải ở quản trị), chưa có thì ảnh cửa hàng mặc định
  const anh = <img className="gt-anh-rong tran-vien anh-lanh" src={bai.anhBia || anhCuaHang} alt="" loading="lazy" />
  return (
    <div className="trang-noi-dung">
      <DuongDan muc={[{ nhan: 'Giới thiệu' }]} />
      <DauTrangAnh anh={anhHero} tieuDe={bai.tieuDe} khoi={mo} />
      {muc.length === 0 && anh}
      {muc.map((m, i) => (
        <div key={i} className="gt-nhom">
          <section className={`gt-muc ${i === 0 ? 'gt-muc-dau tran-vien' : ''}`}>
            <div className="gt-muc-khung">
              {m.tieuDe && <h2 className="nd-tieu-de-muc">{m.tieuDe}</h2>}
              {m.truoc.length > 0 && <NoiDungBaiViet khoi={m.truoc} className="gt-chu-giua" />}
              {m.y.length > 0 && (
                <div className="gt-cot">
                  {m.y.map((y, j) => (
                    <div key={j}>
                      <h3>{y.tieuDe}</h3>
                      <NoiDungBaiViet khoi={y.khoi} />
                    </div>
                  ))}
                </div>
              )}
              {m.sau.length > 0 && <NoiDungBaiViet khoi={m.sau} className="nd-loi-ket" />}
            </div>
          </section>
          {i === 0 && anh}
        </div>
      ))}
    </div>
  )
}
