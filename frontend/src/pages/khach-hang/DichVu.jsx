import DuongDan from '../../components/DuongDan.jsx'
import NoiDungBaiViet from '../../components/NoiDungBaiViet.jsx'
import { chiaMuc, useBaiVietCoDinh, useTieuDeTab } from '../../utils/baiViet.js'
import { DICH_VU_MAC_DINH } from '../../utils/noiDungMacDinh.js'
import { DauTrangAnh, TrangThaiTai } from './GioiThieu.jsx'
import anhHero from '../../assets/dich-vu/hero.webp'
import dv1 from '../../assets/dich-vu/dv-1.webp'
import dv2 from '../../assets/dich-vu/dv-2.webp'
import dv3 from '../../assets/dich-vu/dv-3.webp'
import dv4 from '../../assets/dich-vu/dv-4.webp'
import dv5 from '../../assets/dich-vu/dv-5.webp'
import dv6 from '../../assets/dich-vu/dv-6.webp'

const ANH = [dv1, dv2, dv3, dv4, dv5, dv6]
const so = (n) => `${String(n).padStart(2, '0')}.`

// Dịch vụ (frame "Our Services"): ảnh lớn + lời mở; mỗi ý con "### " là một khối đánh số 01, 02… ảnh xen kẽ trái / phải
// (ảnh minh họa Figma dùng lần lượt, quá 6 khối thì lặp lại); phần sau "---" là lời kết.
export default function DichVu() {
  const { bai, loi } = useBaiVietCoDinh('dich-vu', DICH_VU_MAC_DINH)
  useTieuDeTab(bai ? 'Dịch vụ' : null)
  if (!bai) return <TrangThaiTai loi={loi} />

  const { mo, muc } = chiaMuc(bai.noiDung)
  let dem = 0
  return (
    <div className="trang-noi-dung">
      <DuongDan muc={[{ nhan: 'Dịch vụ' }]} />
      {/* Ảnh đầu trang = ảnh bìa của bài (tải ở quản trị), chưa có thì ảnh mặc định */}
      <DauTrangAnh anh={bai.anhBia || anhHero} tieuDe={bai.tieuDe} khoi={mo} />
      {muc.map((m, i) => (
        <section key={i} className="dv-muc">
          {m.tieuDe && <h2 className="nd-tieu-de-muc">{m.tieuDe}</h2>}
          {m.truoc.length > 0 && <NoiDungBaiViet khoi={m.truoc} className="gt-chu-giua" />}
          {m.y.length > 0 && (
            <ol className="dv-ds">
              {m.y.map((y, j) => {
                const thuTu = dem++
                return (
                  <li key={j} className={`dv-khoi ${thuTu % 2 ? 'anh-trai' : ''}`}>
                    <div className="dv-chu">
                      <span className="dv-so" aria-hidden="true">{so(thuTu + 1)}</span>
                      <h3>{y.tieuDe}</h3>
                      <NoiDungBaiViet khoi={y.khoi} />
                    </div>
                    <img className="anh-lanh" src={ANH[thuTu % ANH.length]} alt="" loading="lazy" />
                  </li>
                )
              })}
            </ol>
          )}
          {m.sau.length > 0 && <NoiDungBaiViet khoi={m.sau} className="nd-loi-ket" />}
        </section>
      ))}
    </div>
  )
}
