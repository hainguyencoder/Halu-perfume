import { useCallback, useEffect, useState } from 'react'
import { Link, useLocation, useParams } from 'react-router-dom'
import axiosClient from '../../api/axiosClient.js'
import { DauTich } from '../../components/BieuTuong.jsx'
import BuocMuaHang from '../../components/BuocMuaHang.jsx'
import DuongDan from '../../components/DuongDan.jsx'
import { dinhDangThoiGian } from '../../utils/kho.js'
import ONhap from '../../components/ONhap.jsx'
import {
  BUOC_DON, LY_DO_KHACH_HUY, PHUONG_THUC, TRANG_THAI_DON, TRANG_THAI_TT, TRANG_THAI_VD, dinhDangDemNguoc, giayConLai,
  moTrangThanhToan,
} from '../../utils/donHang.js'
import { BUOC_DOI_TRA, HINH_THUC_DT } from '../../utils/doiTra.js'
import { docLoi } from '../../utils/loi.js'
import { dinhDangTien } from '../../utils/sanPham.js'
import KhungCho from '../../components/KhungCho.jsx'
import { useHopThoai } from '../../store/HopThoaiContext.jsx'

// Chi tiết một đơn của khách; ngay sau khi đặt hàng thì hiện "Đặt hàng thành công" (S7)
// và, với chuyển khoản, mã VietQR + đồng hồ đếm ngược hạn thanh toán.
// Lát 7 (UC05, S9): thanh tiến trình theo dõi đơn, khách tự hủy khi đơn còn chờ xác nhận.
// Đơn đang giao: khách bấm "Đã nhận được hàng" → đơn Đã giao (như kho chọn Đã giao), bắt đầu tính hạn đổi trả.
// Lát 12 (UC11, S8): đơn VNPay chưa trả xong – hạn thanh toán, lý do lần trước không thành công, nút thanh toán lại.
// UI-5: vừa đặt / vừa thanh toán xong thì có thanh bước (Hoàn tất) + khối thành công; sản phẩm có ảnh nhỏ.
export default function ChiTietDonHang() {
  const { xacNhan } = useHopThoai()
  const { maDon } = useParams()
  const { state } = useLocation()
  const [don, setDon] = useState(state?.don?.maDon === maDon ? state.don : null)
  const [loi, setLoi] = useState(null)
  const [dangTai, setDangTai] = useState(false)
  const [moHuy, setMoHuy] = useState(Boolean(state?.moHuy))
  const [dangHuy, setDangHuy] = useState(false)
  const [loiHuy, setLoiHuy] = useState(null)
  const [thongBao, setThongBao] = useState(null)
  const [dangNhan, setDangNhan] = useState(false)
  const tuCong = state?.tuCong

  const tai = useCallback(() => {
    setDangTai(true)
    return axiosClient.get(`/don-hang/${maDon}`)
      .then(({ data }) => { setDon(data); setLoi(null) })
      .catch((err) => setLoi(docLoi(err).thongBao))
      .finally(() => setDangTai(false))
  }, [maDon])

  useEffect(() => { if (!don) tai() }, [don, tai])

  const huy = async (lyDo) => {
    setDangHuy(true)
    setLoiHuy(null)
    try {
      const { data } = await axiosClient.post(`/don-hang/${maDon}/huy`, { lyDo })
      setDon(data)
      setMoHuy(false)
      setThongBao('Đã hủy đơn. Hàng đã được trả lại cửa hàng.')
    } catch (err) {
      const l = docLoi(err)
      setLoiHuy(l)
      // Cửa hàng vừa xác nhận / đơn vừa tự hủy: tải lại để thấy trạng thái mới
      if (err?.response?.status === 409) { setMoHuy(false); setLoi(l.thongBao); tai() }
    } finally {
      setDangHuy(false)
    }
  }

  const daNhanHang = async () => {
    if (!(await xacNhan({ tieuDe: 'Xác nhận đã nhận hàng?', noiDung: 'Bạn đã nhận đủ hàng, đúng sản phẩm? Sau khi xác nhận, đơn chuyển sang "Đã nhận hàng" và bắt đầu tính 7 ngày đổi trả.', nutDongY: 'Đã nhận hàng', nutHuy: 'Chưa' }))) return
    setDangNhan(true)
    try {
      const { data } = await axiosClient.post(`/don-hang/${maDon}/da-nhan-hang`)
      setDon(data)
      setLoi(null)
      setThongBao('Cảm ơn bạn! Đơn đã được ghi nhận đã nhận hàng. Nếu cần đổi hoặc trả, bạn gửi yêu cầu trong vòng 7 ngày.')
    } catch (err) {
      setLoi(docLoi(err).thongBao)
      // Kho vừa ghi kết quả giao: tải lại để thấy trạng thái mới
      if (err?.response?.status === 409) tai()
    } finally {
      setDangNhan(false)
    }
  }

  if (loi && !don) return <p className="thong-bao loi">{loi}</p>
  if (!don) return <KhungCho kieu="dong" />

  const ttDon = TRANG_THAI_DON[don.trangThai]
  const ttTien = TRANG_THAI_TT[don.thanhToan.trangThai]
  const daHuy = don.trangThai === 'DA_HUY'
  const choThanhToanOnline = PHUONG_THUC[don.thanhToan.phuongThuc]?.online && !daHuy
    && don.thanhToan.trangThai === 'CHUA_THANH_TOAN'
  const daTraOnline = PHUONG_THUC[don.thanhToan.phuongThuc]?.online && don.thanhToan.trangThai !== 'CHUA_THANH_TOAN'
  const lyDoHuy = daHuy ? [...don.lichSu].reverse().find((l) => l.denTrangThai === 'DA_HUY')?.ghiChu : null

  const thanhCong = (tuCong && daTraOnline && !daHuy) ? 'thanh-toan' : (state?.moiDat && !daHuy && !daTraOnline) ? 'dat-hang' : null

  return (
    <div className="trang-don-hang">
      <DuongDan muc={[{ nhan: 'Đơn hàng của tôi', den: '/don-hang' }, { nhan: don.maDon }]} />

      {thanhCong && (
        <>
          <BuocMuaHang buoc={2} />
          <div className="dh-thanh-cong" role="status">
            <span className="dh-thanh-cong-icon" aria-hidden="true"><DauTich co={36} /></span>
            {thanhCong === 'thanh-toan' ? (
              <>
                <h1>Thanh toán thành công!</h1>
                <p>Đơn <strong>{don.maDon}</strong> đã được thanh toán {dinhDangTien(don.thanhToan.soTien)} và được xác nhận.
                  Cửa hàng đang chuẩn bị hàng cho bạn.</p>
              </>
            ) : (
              <>
                <h1>Đặt hàng thành công!</h1>
                <p>Mã đơn của bạn: <strong>{don.maDon}</strong>. Cửa hàng sẽ xác nhận đơn sớm nhất.</p>
              </>
            )}
            <div className="nhom-nut">
              <Link to="/san-pham" className="nut-phu">Tiếp tục mua sắm</Link>
              <Link to="/don-hang" className="nut-phu">Đơn hàng của tôi</Link>
            </div>
          </div>
        </>
      )}

      <div className="ctd-dau">
        <div>
          {thanhCong ? <h2 className="ctd-tieu-de">Đơn {don.maDon}</h2> : <h1 className="ctd-tieu-de">Đơn {don.maDon}</h1>}
          <p>Đặt lúc {dinhDangThoiGian(don.ngayDat)}</p>
        </div>
        <span className="don-nhan">
          <span className={`nhan ${ttDon.mau}`}>{ttDon.ten}</span>
          <span className={`nhan ${ttTien.mau}`}>{ttTien.ten}</span>
        </span>
      </div>
      {thongBao && <p className="thong-bao thanh-cong">{thongBao}</p>}
      {loi && <p className="thong-bao loi">{loi}</p>}
      {daHuy && <p className="thong-bao loi">Đơn đã bị hủy{lyDoHuy ? `: ${lyDoHuy}` : ''}.</p>}
      {!daHuy && <TienTrinh trangThai={don.trangThai} lichSu={don.lichSu} />}

      {don.coTheHuy && (
        <section className="khung khung-huy">
          {!moHuy ? (
            <div className="tieu-de-trang">
              <span className="goi-y">Đơn chưa được cửa hàng xác nhận, bạn có thể tự hủy.</span>
              <button type="button" className="nut-phu nut-nguy-hiem" onClick={() => setMoHuy(true)}>Hủy đơn</button>
            </div>
          ) : (
            <FormKhachHuy chuyenKhoan={don.thanhToan.phuongThuc === 'CHUYEN_KHOAN'} dangGui={dangHuy}
              loi={loiHuy} onGui={huy} onDong={() => { setMoHuy(false); setLoiHuy(null) }} />
          )}
        </section>
      )}
      {!don.coTheHuy && ['DA_XAC_NHAN', 'DANG_DONG_GOI'].includes(don.trangThai) && (
        <p className="goi-y ctd-ghi-chu">Đơn đã được cửa hàng xác nhận nên không hủy được nữa. Sau khi nhận hàng, nếu muốn đổi hoặc trả,
          bạn gửi yêu cầu đổi trả ngay tại trang đơn này (trong vòng 7 ngày kể từ khi nhận).</p>
      )}

      {don.coTheXacNhanNhan && (
        <section className="khung">
          <div className="tieu-de-trang">
            <span className="goi-y">Đơn đang được giao. Khi đã nhận được hàng, bạn bấm xác nhận để cửa hàng biết.</span>
            <button type="button" onClick={daNhanHang} disabled={dangNhan}>{dangNhan ? 'Đang gửi…' : 'Đã nhận được hàng'}</button>
          </div>
        </section>
      )}

      {['DA_GIAO', 'HOAN_TAT'].includes(don.trangThai) && <KhungDoiTra maDon={don.maDon} />}

      {choThanhToanOnline && (
        <KhungThanhToanOnline don={don} congBaoThanhCong={tuCong?.congBaoThanhCong}
          loiBanDau={state?.loiThanhToan} onTaiLai={setDon} />
      )}

      {don.chuyenKhoan && <KhungChuyenKhoan ck={don.chuyenKhoan} onHetHan={tai} onTaiLai={tai} dangTai={dangTai} />}

      <div className="gh-luoi">
        <section className="khung">
          <h2>Sản phẩm</h2>
          <ul className="ds-sp-nho ctd-sp">
            {don.muc.map((m) => (
              <li key={m.bienTheId}>
                <span className="sp-nho-anh">{m.anh && <img src={m.anh} alt="" />}</span>
                <span className="sp-nho-ten">
                  {m.slug ? <Link to={`/san-pham/${m.slug}`}>{m.tenSanPham}</Link> : m.tenSanPham}
                  <small>{m.dungTichMl} ml · {dinhDangTien(m.donGia)} × {m.soLuong}</small>
                  {m.doiTraDuoc === false && <small className="nhan-khong-doi-tra">Hàng chiết – không áp dụng đổi trả</small>}
                  {/* Lát 10: đã nhận hàng thì mời đánh giá (S11) */}
                  {m.slug && ['DA_GIAO', 'HOAN_TAT'].includes(don.trangThai) && (
                    <Link to={`/san-pham/${m.slug}#danh-gia`} className="lien-ket-danh-gia">★ Viết đánh giá</Link>
                  )}
                </span>
                <span className="sp-nho-tien">{dinhDangTien(m.thanhTien)}</span>
              </li>
            ))}
          </ul>
          <div className="ctd-tien">
            <p className="dong-tien"><span>Tạm tính</span><span>{dinhDangTien(don.tamTinh)}</span></p>
            <p className="dong-tien"><span>Phí giao hàng</span><span>{don.phiShip === 0 ? 'Miễn phí' : dinhDangTien(don.phiShip)}</span></p>
            {don.giamGia > 0 && (
              <p className="dong-tien"><span>Giảm giá{don.maGiamGia ? ` (${don.maGiamGia})` : ''}</span><span>−{dinhDangTien(don.giamGia)}</span></p>
            )}
            <p className="dong-tien tong"><span>Tổng thanh toán</span><strong>{dinhDangTien(don.tongTien)}</strong></p>
          </div>
        </section>

        <aside className="ctd-ben">
          <section className="khung">
            <h2>Giao tới</h2>
            <p><strong>{don.nguoiNhan}</strong> · {don.sdtNhan}<br />{don.diaChiGiao}</p>
            {don.ghiChu && <p className="goi-y">Ghi chú: {don.ghiChu}</p>}
            {don.vanDon && (
              <p className="goi-y">
                Vận chuyển: {don.vanDon.donVi} · mã vận đơn <strong>{don.vanDon.maVanDon}</strong>
                {' '}<span className={`nhan ${TRANG_THAI_VD[don.vanDon.trangThai].mau}`}>{TRANG_THAI_VD[don.vanDon.trangThai].ten}</span>
              </p>
            )}
          </section>
          <section className="khung">
            <h2>Thanh toán</h2>
            <p>{PHUONG_THUC[don.thanhToan.phuongThuc]?.ten}</p>
            {don.thanhToan.phuongThuc === 'COD' && !daHuy && (
              <p className="goi-y">Chuẩn bị {dinhDangTien(don.tongTien)} để trả cho shipper khi nhận hàng.</p>
            )}
            {don.thanhToan.soTienHoan > 0 && (
              <p className="thong-bao thanh-cong">
                Cửa hàng đã hoàn {dinhDangTien(don.thanhToan.soTienHoan)} cho bạn lúc {dinhDangThoiGian(don.thanhToan.thoiGianHoan)}.
              </p>
            )}
            {daTraOnline && don.thanhToan.thoiGianTT && (
              <p className="goi-y">
                Đã thanh toán lúc {dinhDangThoiGian(don.thanhToan.thoiGianTT)}
                {don.thanhToan.maGiaoDich && <> · mã giao dịch {don.thanhToan.maGiaoDich}</>}
              </p>
            )}
            {daHuy && ['DA_THANH_TOAN', 'DA_DOI_SOAT'].includes(don.thanhToan.trangThai) && (
              <p className="goi-y">
                Bạn đã thanh toán đơn này: cửa hàng sẽ {PHUONG_THUC[don.thanhToan.phuongThuc]?.online
                  ? `hoàn tiền qua ${PHUONG_THUC[don.thanhToan.phuongThuc].ten}` : 'liên hệ để hoàn tiền'}.
              </p>
            )}
          </section>
          <section className="khung">
            <h2>Lịch sử</h2>
            <ol className="lich-su-don">
              {don.lichSu.map((l, i) => (
                <li key={i}>
                  <strong>{TRANG_THAI_DON[l.denTrangThai]?.ten}</strong>
                  <small className="goi-y"> · {dinhDangThoiGian(l.thoiGian)}</small>
                  {l.ghiChu && <><br /><small>{l.ghiChu}</small></>}
                </li>
              ))}
            </ol>
          </section>
        </aside>
      </div>
      <p className="nhom-nut ctd-cuoi"><Link to="/don-hang">← Đơn hàng của tôi</Link> · <Link to="/san-pham">Tiếp tục mua sắm</Link></p>
    </div>
  )
}

// Lát 9: hạn đổi trả, nút gửi yêu cầu (khi còn được) và các yêu cầu đã gửi cho đơn này
function KhungDoiTra({ maDon }) {
  const [dk, setDk] = useState(null)
  useEffect(() => {
    axiosClient.get(`/don-hang/${maDon}/doi-tra`).then(({ data }) => setDk(data)).catch(() => {})
  }, [maDon])
  if (!dk) return null
  return (
    <section className="khung">
      <div className="tieu-de-trang">
        <h2>Đổi trả</h2>
        {dk.coTheYeuCau && <Link to={`/don-hang/${maDon}/doi-tra`} className="nut">Yêu cầu đổi trả</Link>}
      </div>
      {dk.coTheYeuCau ? (
        <p className="goi-y">Sản phẩm có vấn đề? Bạn gửi yêu cầu đổi hàng hoặc trả hàng hoàn tiền trước {dinhDangThoiGian(dk.hanDoiTra)}.</p>
      ) : (
        <p className="goi-y">{dk.lyDoKhongDuoc}.</p>
      )}
      {dk.yeuCau.length > 0 && (
        <ul className="ds-tom-tat">
          {dk.yeuCau.map((y) => (
            <li key={y.id}>
              <span><Link to={`/doi-tra/${y.id}`}>#{y.id} · {HINH_THUC_DT[y.hinhThuc].ten}</Link> · {y.soSanPham} chai</span>
              <span className={`nhan ${BUOC_DOI_TRA[y.buoc].mau}`}>{BUOC_DOI_TRA[y.buoc].ten}</span>
            </li>
          ))}
        </ul>
      )}
    </section>
  )
}

// Lát 12: đơn VNPay chưa thanh toán xong – đếm ngược hạn, lý do lần trước, thanh toán lại, kiểm tra lại
function KhungThanhToanOnline({ don, congBaoThanhCong, loiBanDau, onTaiLai }) {
  const tt = don.thanhToan
  const tenCong = PHUONG_THUC[tt.phuongThuc].ten
  const [conLai, setConLai] = useState(() => giayConLai(tt.hanThanhToan))
  const [dangMo, setDangMo] = useState(false)
  const [dangKiem, setDangKiem] = useState(false)
  const [loi, setLoi] = useState(loiBanDau || null)

  useEffect(() => {
    const dem = setInterval(() => setConLai(giayConLai(tt.hanThanhToan)), 1000)
    return () => clearInterval(dem)
  }, [tt.hanThanhToan])

  const thanhToan = async () => {
    setDangMo(true)
    setLoi(null)
    try {
      await moTrangThanhToan(axiosClient, don.maDon)
    } catch (err) {
      setLoi(docLoi(err).thongBao)
      setDangMo(false)
    }
  }

  const kiemTra = async () => {
    setDangKiem(true)
    setLoi(null)
    try {
      const { data } = await axiosClient.get(`/don-hang/${don.maDon}`)
      onTaiLai(data)
      if (data.thanhToan.trangThai === 'CHUA_THANH_TOAN') {
        setLoi(`Cửa hàng chưa nhận được thanh toán ${tenCong} cho đơn này.`)
      }
    } catch (err) {
      setLoi(docLoi(err).thongBao)
    } finally {
      setDangKiem(false)
    }
  }

  return (
    <section className="khung khung-chuyen-khoan">
      <h2>Thanh toán {tenCong} để hoàn tất đơn</h2>
      {congBaoThanhCong && (
        <p className="thong-bao canh-bao">
          {tenCong} báo bạn đã thanh toán, cửa hàng đang chờ {tenCong} xác nhận. Bấm "Kiểm tra lại" sau ít phút.
        </p>
      )}
      {tt.ketQuaCong && !congBaoThanhCong && <p className="thong-bao loi">Lần thanh toán trước chưa thành công: {tt.ketQuaCong}.</p>}
      {loi && <p className="thong-bao loi">{loi}</p>}
      {conLai > 0 ? (
        <p>Số tiền <strong>{dinhDangTien(tt.soTien)}</strong>. Vui lòng thanh toán trong{' '}
          <strong className="dem-nguoc">{dinhDangDemNguoc(conLai)}</strong> (trước {dinhDangThoiGian(tt.hanThanhToan)}).
          Quá hạn chưa thanh toán thì đơn tự hủy.</p>
      ) : (
        <p className="thong-bao canh-bao">Đã hết hạn thanh toán, đơn sẽ tự hủy trong ít phút.</p>
      )}
      <div className="nhom-nut">
        {conLai > 60 && (
          <button type="button" onClick={thanhToan} disabled={dangMo}>
            {dangMo ? `Đang mở ${tenCong}…` : `Thanh toán bằng ${tenCong}`}
          </button>
        )}
        <button type="button" className="nut-phu" onClick={kiemTra} disabled={dangKiem}>
          {dangKiem ? 'Đang kiểm tra…' : 'Tôi đã thanh toán – kiểm tra lại'}
        </button>
      </div>
    </section>
  )
}

// Mã VietQR, thông tin tài khoản và đếm ngược hạn chuyển khoản
function KhungChuyenKhoan({ ck, onHetHan, onTaiLai, dangTai }) {
  const [conLai, setConLai] = useState(() => giayConLai(ck.hanThanhToan))
  const [daChep, setDaChep] = useState(null)

  useEffect(() => {
    const dem = setInterval(() => setConLai(giayConLai(ck.hanThanhToan)), 1000)
    return () => clearInterval(dem)
  }, [ck.hanThanhToan])

  // Hết hạn: chờ tác vụ tự hủy chạy (tối đa ~1 phút) rồi tải lại trạng thái đơn
  const hetHan = conLai <= 0
  useEffect(() => {
    if (!hetHan) return undefined
    const hen = setTimeout(onHetHan, 65_000)
    return () => clearTimeout(hen)
  }, [hetHan, onHetHan])

  const chep = (giaTri, ten) => {
    navigator.clipboard?.writeText(String(giaTri)).then(() => setDaChep(ten)).catch(() => {})
  }

  return (
    <section className="khung khung-chuyen-khoan">
      <h2>Chuyển khoản để hoàn tất đơn</h2>
      {conLai > 0 ? (
        <p>Vui lòng chuyển khoản trong <strong className="dem-nguoc">{dinhDangDemNguoc(conLai)}</strong> (trước {dinhDangThoiGian(ck.hanThanhToan)}). Quá hạn chưa nhận được tiền thì đơn tự hủy.</p>
      ) : (
        <p className="thong-bao canh-bao">Đã quá hạn chuyển khoản. Nếu bạn đã chuyển, vui lòng liên hệ cửa hàng kèm mã đơn.</p>
      )}
      {ck.daCauHinh ? (
        <div className="luoi-chuyen-khoan">
          <img src={ck.qrUrl} alt="Mã VietQR chuyển khoản" className="anh-qr" width={260} height={260} />
          <dl className="thong-tin-ck">
            <dt>Ngân hàng</dt><dd>{ck.nganHang}</dd>
            <dt>Số tài khoản</dt>
            <dd>{ck.soTaiKhoan} <button type="button" className="nut-phu" onClick={() => chep(ck.soTaiKhoan, 'stk')}>{daChep === 'stk' ? 'Đã chép' : 'Chép'}</button></dd>
            <dt>Chủ tài khoản</dt><dd>{ck.chuTaiKhoan}</dd>
            <dt>Số tiền</dt>
            <dd><strong>{dinhDangTien(ck.soTien)}</strong> <button type="button" className="nut-phu" onClick={() => chep(ck.soTien, 'tien')}>{daChep === 'tien' ? 'Đã chép' : 'Chép'}</button></dd>
            <dt>Nội dung</dt>
            <dd><strong>{ck.noiDung}</strong> <button type="button" className="nut-phu" onClick={() => chep(ck.noiDung, 'nd')}>{daChep === 'nd' ? 'Đã chép' : 'Chép'}</button></dd>
          </dl>
        </div>
      ) : (
        <p className="thong-bao canh-bao">
          Cửa hàng chưa cài đặt tài khoản nhận chuyển khoản. Vui lòng liên hệ cửa hàng để nhận số tài khoản,
          ghi nội dung chuyển khoản là <strong>{ck.noiDung}</strong>, số tiền {dinhDangTien(ck.soTien)}.
        </p>
      )}
      <p className="goi-y">
        Ghi đúng nội dung <strong>{ck.noiDung}</strong> để cửa hàng đối chiếu. Sau khi nhận được tiền, cửa hàng sẽ xác nhận đơn.{' '}
        <button type="button" className="nut-phu" onClick={onTaiLai} disabled={dangTai}>{dangTai ? 'Đang tải…' : 'Cập nhật trạng thái'}</button>
      </p>
    </section>
  )
}

// Thanh tiến trình: Đặt hàng → Đã xác nhận → Đóng gói → Đang giao → Đã nhận hàng (kèm thời điểm từng bước)
function TienTrinh({ trangThai, lichSu }) {
  const hienTai = trangThai === 'HOAN_TAT' ? BUOC_DON.length - 1 : BUOC_DON.findIndex((b) => b.ma === trangThai)
  const luc = (ma) => [...lichSu].reverse().find((l) => l.denTrangThai === ma)?.thoiGian
  return (
    <ol className="tien-trinh" aria-label="Tiến trình đơn hàng">
      {BUOC_DON.map((b, i) => {
        const t = luc(b.ma)
        return (
          <li key={b.ma} className={i <= hienTai ? 'xong' : ''} aria-current={i === hienTai ? 'step' : undefined}>
            <span className="cham" aria-hidden>{i <= hienTai ? '✓' : i + 1}</span>
            <span>{b.ten}</span>
            {t && i <= hienTai && <small className="goi-y">{dinhDangThoiGian(t)}</small>}
          </li>
        )
      })}
    </ol>
  )
}

// Chọn lý do hủy (hoặc tự ghi); chuyển khoản thì nhắc đừng hủy nếu đã chuyển tiền
function FormKhachHuy({ chuyenKhoan, dangGui, loi, onGui, onDong }) {
  const [chon, setChon] = useState('')
  const [khac, setKhac] = useState('')
  const lyDo = chon === 'KHAC' ? khac.trim() : chon
  return (
    <form className="form-thao-tac" onSubmit={(e) => { e.preventDefault(); if (lyDo) onGui(lyDo) }} noValidate>
      <h2>Hủy đơn hàng</h2>
      {loi && <p className="thong-bao loi">{loi.thongBao}</p>}
      {chuyenKhoan && (
        <p className="thong-bao canh-bao">Nếu bạn <strong>đã chuyển khoản</strong>, đừng hủy đơn: cửa hàng sẽ xác nhận khi nhận được tiền.</p>
      )}
      <div className="ds-chon" role="radiogroup" aria-label="Lý do hủy">
        {[...LY_DO_KHACH_HUY, 'KHAC'].map((l) => (
          <label key={l} className={`o-chon ${chon === l ? 'dang-chon' : ''}`}>
            <input type="radio" name="ly-do-huy" value={l} checked={chon === l} onChange={() => setChon(l)} />
            <span>{l === 'KHAC' ? 'Lý do khác' : l}</span>
          </label>
        ))}
      </div>
      {chon === 'KHAC' && (
        <ONhap nhan="Lý do của bạn" value={khac} maxLength={300} loi={loi?.chiTiet?.lyDo}
          onChange={(e) => setKhac(e.target.value)} autoFocus />
      )}
      <div className="nhom-nut">
        <button type="submit" className="nut-nguy-hiem-dac" disabled={dangGui || !lyDo}>{dangGui ? 'Đang hủy…' : 'Xác nhận hủy đơn'}</button>
        <button type="button" className="nut-phu" onClick={onDong}>Không hủy</button>
      </div>
    </form>
  )
}
