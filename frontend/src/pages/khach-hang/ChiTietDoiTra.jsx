import { useEffect, useState } from 'react'
import { Link, useLocation, useParams } from 'react-router-dom'
import axiosClient from '../../api/axiosClient.js'
import DuongDan from '../../components/DuongDan.jsx'
import TaiKhoanNhanHoan from '../../components/TaiKhoanNhanHoan.jsx'
import { dinhDangThoiGian } from '../../utils/kho.js'
import { BUOC_DOI_TRA, HINH_THUC_DT, KET_QUA_KT, TIEN_TRINH_DOI_TRA } from '../../utils/doiTra.js'
import { docLoi } from '../../utils/loi.js'
import { dinhDangTien } from '../../utils/sanPham.js'
import KhungCho from '../../components/KhungCho.jsx'

// Lát 9: khách theo dõi một yêu cầu đổi trả – tiến trình, phản hồi của cửa hàng, kết quả kiểm tra, tiền hoàn / đơn đổi.
export default function ChiTietDoiTra() {
  const { id } = useParams()
  const { state } = useLocation()
  const [y, setY] = useState(null)
  const [loi, setLoi] = useState(null)

  const [noiGui, setNoiGui] = useState(null) // nơi gửi hàng trả về (nâng cấp 2026-11-20)

  useEffect(() => {
    axiosClient.get(`/doi-tra/${id}`).then(({ data }) => setY(data)).catch((err) => setLoi(docLoi(err).thongBao))
  }, [id])

  const choGuiHang = y?.buoc === 'CHO_KIEM_TRA'
  useEffect(() => {
    if (!choGuiHang) return
    axiosClient.get('/doi-tra/noi-gui-ve').then(({ data }) => setNoiGui(data))
      .catch(() => setNoiGui({ daCauHinh: false }))
  }, [choGuiHang])

  if (loi) return <p className="thong-bao loi">{loi}</p>
  if (!y) return <KhungCho kieu="dong" />

  const buoc = BUOC_DOI_TRA[y.buoc]
  const tuChoi = y.buoc === 'TU_CHOI'
  // Mỗi bước là một việc đã xảy ra (gửi, được duyệt, cửa hàng nhận hàng, hoàn tất): có thời điểm = đã xong (✓);
  // bước đầu tiên chưa có thời điểm là bước đang chờ (sửa 2026-11-26: trước đây bước vừa xong bị hiện là "đang chờ").
  const lucBuoc = [y.ngayTao, y.ngayDuyet, y.ngayKiemTra, y.ngayHoanTat]
  const hienTai = lucBuoc.findIndex((t) => !t) // -1 = mọi bước đã xong

  return (
    <div className="trang-don-hang">
      {state?.moiGui && (
        <p className="thong-bao thanh-cong">Đã gửi yêu cầu. Theo dõi kết quả ở trang này; khi được duyệt bạn sẽ nhận email hướng dẫn đóng gói, gửi hàng về. Bạn chưa cần gửi hàng.</p>
      )}
      <DuongDan muc={[{ nhan: 'Đổi trả của tôi', den: '/doi-tra' }, { nhan: `#${y.id}` }]} />
      <div className="ctd-dau">
        <div>
          <h1 className="ctd-tieu-de">Yêu cầu đổi trả #{y.id}</h1>
          <p>{HINH_THUC_DT[y.hinhThuc].ten} · đơn <Link to={`/don-hang/${y.maDon}`}>{y.maDon}</Link> · gửi lúc {dinhDangThoiGian(y.ngayTao)}</p>
        </div>
        <span className={`nhan ${buoc.mau}`}>{buoc.ten}</span>
      </div>

      {tuChoi ? (
        <p className="thong-bao loi">Yêu cầu không được chấp nhận{y.phanHoi ? `: ${y.phanHoi}` : ''}.</p>
      ) : (
        <ol className="tien-trinh" aria-label="Tiến trình đổi trả">
          {TIEN_TRINH_DOI_TRA.map((b, i) => (
            <li key={b.ma} className={lucBuoc[i] ? 'xong' : i === hienTai ? 'hien-tai' : ''}
              aria-current={i === hienTai ? 'step' : undefined}>
              <span className="cham" aria-hidden>{lucBuoc[i] ? '✓' : i + 1}</span>
              <span>{b.ten}</span>
              {lucBuoc[i] && <small className="goi-y">{dinhDangThoiGian(lucBuoc[i])}</small>}
            </li>
          ))}
        </ol>
      )}

      {y.buoc === 'CHO_KIEM_TRA' && (
        <section className="khung">
          <h2>Gửi hàng về cửa hàng</h2>
          <p>Yêu cầu đã được duyệt. Vui lòng đóng gói cẩn thận các sản phẩm bên dưới (giữ hộp, tem, seal; quấn chống sốc),
            ghi mã yêu cầu <strong>#{y.id}</strong> và mã đơn <strong>{y.maDon}</strong> lên kiện.</p>
          {noiGui?.daCauHinh ? (
            <dl className="thong-tin-ck">
              <dt>Người nhận</dt><dd><strong>{noiGui.nguoiNhan}</strong></dd>
              <dt>Số điện thoại</dt><dd><a href={`tel:${noiGui.soDienThoai}`}>{noiGui.soDienThoai}</a></dd>
              <dt>Địa chỉ</dt><dd>{noiGui.diaChi}</dd>
            </dl>
          ) : noiGui && <p className="thong-bao canh-bao">Vui lòng liên hệ cửa hàng để nhận địa chỉ gửi hàng về.</p>}
          <p className="goi-y">Gửi qua bưu cục / đơn vị vận chuyển bất kỳ, chọn <strong>người nhận trả cước</strong> – cửa hàng trả phí gửi hàng khi nhận kiện. Giữ lại biên nhận gửi hàng.</p>
          {y.phanHoi && <p className="thong-bao canh-bao" style={{ whiteSpace: 'pre-line' }}>{y.phanHoi}</p>}
        </section>
      )}

      {y.buoc === 'HOAN_TAT' && (
        <section className="khung">
          <h2>Kết quả</h2>
          {y.hinhThuc === 'HOAN_TIEN' ? (
            <p>Cửa hàng đã hoàn <strong>{dinhDangTien(y.soTienHoan)}</strong> cho bạn lúc {dinhDangThoiGian(y.ngayHoanTat)}
              {y.ghiChuHoanTat ? ` (${y.ghiChuHoanTat})` : ''}{y.soTaiKhoanNhan ? ` vào tài khoản ${y.nganHangNhan} ${y.soTaiKhoanNhan}` : ''}.
              {' '}Tiền thường về tài khoản trong 1–3 ngày làm việc.</p>
          ) : (
            <p>Cửa hàng đã tạo đơn đổi hàng <Link to={`/don-hang/${y.maDonDoi}`}><strong>{y.maDonDoi}</strong></Link>. Theo dõi giao hàng ở trang đơn đó.</p>
          )}
        </section>
      )}

      <div className="gh-luoi">
        <section className="khung">
          <h2>Sản phẩm trả</h2>
          <ul className="ds-tom-tat">
            {y.muc.map((m) => (
              <li key={m.id}>
                <span>
                  {m.tenSanPham} {m.dungTichMl}ml × {m.soLuong}
                  {m.soHong !== null && <><br /><small className="goi-y">Kiểm tra: {m.soHong > 0 ? `${m.soHong} chai hỏng` : 'nguyên vẹn'}</small></>}
                </span>
                <span>{dinhDangTien(m.donGia * m.soLuong)}</span>
              </li>
            ))}
          </ul>
          <p className="dong-tien tong"><span>Giá trị hàng trả</span><strong>{dinhDangTien(y.giaTriHangTra)}</strong></p>
          <p className="goi-y">Theo giá bạn đã mua, đã trừ phần mã giảm giá (nếu có); không gồm phí giao hàng.</p>
        </section>
        <aside className="ctd-ben">
          <section className="khung">
            <h2>Lý do</h2>
            <p style={{ whiteSpace: 'pre-line' }}>{y.lyDo}</p>
            {y.anh && <a href={y.anh} target="_blank" rel="noreferrer"><img src={y.anh} alt="Ảnh bạn gửi" className="anh-doi-tra" /></a>}
          </section>
          {(y.soTaiKhoanNhan || y.anhQrNhan) && (
            <section className="khung">
              <h2>Tài khoản nhận tiền hoàn</h2>
              <TaiKhoanNhanHoan y={y} />
            </section>
          )}
          {y.ketQuaKiemTra && (
            <section className="khung">
              <h2>Kho kiểm tra</h2>
              <p><span className={`nhan ${KET_QUA_KT[y.ketQuaKiemTra].mau}`}>{KET_QUA_KT[y.ketQuaKiemTra].ten}</span> · {dinhDangThoiGian(y.ngayKiemTra)}</p>
            </section>
          )}
        </aside>
      </div>
      <p className="nhom-nut ctd-cuoi"><Link to="/doi-tra">← Đổi trả của tôi</Link> · <Link to={`/don-hang/${y.maDon}`}>Đơn {y.maDon}</Link></p>
    </div>
  )
}
