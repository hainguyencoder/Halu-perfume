import { useCallback, useEffect, useState } from 'react'
import { Link, useLocation, useParams } from 'react-router-dom'
import axiosClient from '../../api/axiosClient.js'
import ONhap from '../../components/ONhap.jsx'
import { dinhDangThoiGian } from '../../utils/kho.js'
import {
  KENH_BAN, NHAN_TAI_QUAY, PHUONG_THUC, TRANG_THAI_DON, TRANG_THAI_TT, TRANG_THAI_VD,
} from '../../utils/donHang.js'
import { BUOC_DOI_TRA, HINH_THUC_DT } from '../../utils/doiTra.js'
import { docLoi } from '../../utils/loi.js'
import { dinhDangTien } from '../../utils/sanPham.js'
import { useHopThoai } from '../../store/HopThoaiContext.jsx'

const DON_VI_GOI_Y = ['GHN', 'GHTK', 'Viettel Post', 'J&T Express', 'Ahamove', 'Shipper cửa hàng']

// Chi tiết đơn cho nhân viên: xác nhận / hủy (UC17, S16), đóng gói → vận đơn → bàn giao → kết quả giao,
// nhận lại hàng hoàn (UC22, S20). Nút nào hiện do backend trả về trong `thaoTac` (theo trạng thái và vai trò).
// Vận đơn nhập tay (lát 6). Lát 7: đối soát tiền một đơn (UC19) – nút DOI_SOAT.
// Lát 9: đơn hủy đã nhận tiền – nút HOAN_TIEN; danh sách yêu cầu đổi trả của đơn.
export default function ChiTietDonQuanTri() {
  const { xacNhan } = useHopThoai()
  const { id } = useParams()
  const { state } = useLocation()
  const [dl, setDl] = useState(null) // { don, taiKhoan, thaoTac, luuY }
  const [loi, setLoi] = useState(null)
  const [thongBao, setThongBao] = useState(state?.thongBao || null)
  const [dangGui, setDangGui] = useState(false)
  const [moForm, setMoForm] = useState(null) // 'HUY' | 'VAN_DON' | 'HOAN_VE' | 'DOI_SOAT'
  const [phieuIn, setPhieuIn] = useState(null) // 'DONG_GOI' | 'GIAO' | 'HOA_DON'

  const tai = useCallback(() => axiosClient.get(`/quan-tri/don-hang/${id}`)
    .then(({ data }) => { setDl(data); setLoi(null) })
    .catch((err) => setLoi(docLoi(err))), [id])

  useEffect(() => { tai() }, [tai])

  // In: hiện phiếu, gọi hộp thoại in của trình duyệt, xong thì ẩn
  useEffect(() => {
    if (!phieuIn) return undefined
    const xong = () => setPhieuIn(null)
    window.addEventListener('afterprint', xong)
    const hen = setTimeout(() => window.print(), 50)
    return () => { clearTimeout(hen); window.removeEventListener('afterprint', xong) }
  }, [phieuIn])

  // Gửi một thao tác; thành công thì cập nhật đơn và báo
  const gui = async (duongDan, duLieu, cauBao, phuongThuc = 'post') => {
    setDangGui(true)
    setLoi(null)
    setThongBao(null)
    try {
      const { data } = await axiosClient[phuongThuc](`/quan-tri/don-hang/${id}/${duongDan}`, duLieu)
      setDl(data)
      setMoForm(null)
      setThongBao(cauBao)
      return true
    } catch (err) {
      setLoi(docLoi(err))
      // Có thể người khác vừa xử lý: tải lại để thấy trạng thái mới
      if (err?.response?.status === 409) tai()
      return false
    } finally {
      setDangGui(false)
    }
  }

  if (!dl && loi) return <p className="thong-bao loi">{loi.thongBao}</p>
  if (!dl) return <p>Đang tải đơn…</p>

  const { don, thaoTac, luuY, taiKhoan, doiTra = [] } = dl
  const co = (t) => thaoTac.includes(t)
  const ttDon = TRANG_THAI_DON[don.trangThai]
  const ttTien = TRANG_THAI_TT[don.thanhToan.trangThai]
  const vd = don.vanDon
  const nhanTaiQuay = don.diaChiGiao === NHAN_TAI_QUAY && !vd
  const c = loi?.chiTiet || {}
  // Sửa lỗi L-06: bán tại quầy thì in được hóa đơn đưa khách (khách lẻ không có email nhận hóa đơn)
  const inHoaDon = don.kenh === 'CUA_HANG' && don.trangThai !== 'DA_HUY'

  return (
    <div className="trang-quan-tri">
      <p className="duong-dan"><Link to="/quan-tri/don-hang">Đơn hàng</Link> / {don.maDon}</p>
      <div className="tieu-de-trang">
        <h1>Đơn {don.maDon}</h1>
        <span>
          <span className={`nhan ${ttDon.mau}`}>{ttDon.ten}</span>
          <span className={`nhan ${ttTien.mau}`}>{ttTien.ten}</span>
          {vd && <span className={`nhan ${TRANG_THAI_VD[vd.trangThai].mau}`}>Vận đơn: {TRANG_THAI_VD[vd.trangThai].ten}</span>}
        </span>
      </div>
      <p className="goi-y">{KENH_BAN[don.kenh]} · đặt lúc {dinhDangThoiGian(don.ngayDat)}{taiKhoan ? ` · tài khoản ${taiKhoan}` : ' · khách lẻ'}</p>

      {thongBao && <p className="thong-bao thanh-cong">{thongBao}</p>}
      {loi && <p className="thong-bao loi">{loi.thongBao}</p>}
      {luuY.map((l) => <p key={l} className="thong-bao canh-bao">{l}</p>)}
      {(() => {
        // Đơn giao qua vận chuyển đã sang Đã giao: ai / căn cứ nào xác nhận (khách bấm, NV ghi thay khách lẻ, đối soát COD, hệ thống)
        const daNhan = vd && don.lichSu.find((l) => l.denTrangThai === 'DA_GIAO')
        return daNhan && (
          <p className="thong-bao thanh-cong">
            Đã nhận hàng: {daNhan.ghiChu || 'khách đã nhận hàng'} – lúc {dinhDangThoiGian(daNhan.thoiGian)}.
          </p>
        )
      })()}

      {/* ----- Thao tác ----- */}
      {(thaoTac.length > 0 || inHoaDon || ['DA_XAC_NHAN', 'DANG_DONG_GOI'].includes(don.trangThai)) && (
        <section className="khung thanh-thao-tac">
          <h2>Xử lý đơn</h2>
          <div className="nhom-nut">
            {inHoaDon && <button type="button" className="nut-phu" onClick={() => setPhieuIn('HOA_DON')}>In hóa đơn</button>}
            {co('XAC_NHAN') && (
              <button type="button" disabled={dangGui}
                onClick={() => gui('xac-nhan', null, 'Đã xác nhận đơn. Đơn chuyển sang kho đóng gói.')}>Xác nhận đơn</button>
            )}
            {co('DOI_SOAT') && (
              <button type="button" onClick={() => setMoForm(moForm === 'DOI_SOAT' ? null : 'DOI_SOAT')}>
                {don.thanhToan.phuongThuc === 'COD' ? 'Đối soát tiền COD' : 'Đã nhận chuyển khoản'}
              </button>
            )}
            {co('DONG_GOI') && (
              <button type="button" disabled={dangGui}
                onClick={() => gui('dong-goi', null, 'Đã chuyển sang Đang đóng gói. In phiếu đóng gói để soạn hàng.')}>Bắt đầu đóng gói</button>
            )}
            {['DA_XAC_NHAN', 'DANG_DONG_GOI'].includes(don.trangThai) && (
              <button type="button" className="nut-phu" onClick={() => setPhieuIn('DONG_GOI')}>In phiếu đóng gói</button>
            )}
            {co('LUU_VAN_DON') && (
              <button type="button" className={vd ? 'nut-phu' : ''} onClick={() => setMoForm(moForm === 'VAN_DON' ? null : 'VAN_DON')}>
                {vd ? 'Sửa vận đơn' : 'Nhập vận đơn'}
              </button>
            )}
            {vd && <button type="button" className="nut-phu" onClick={() => setPhieuIn('GIAO')}>In phiếu giao</button>}
            {co('BAN_GIAO') && (
              <button type="button" disabled={dangGui}
                onClick={async () => (await xacNhan({ tieuDe: 'Bàn giao cho shipper?', noiDung: `Xác nhận đã bàn giao kiện cho ${vd.donVi}? Hàng sẽ được trừ khỏi kho.`, nutDongY: 'Đã bàn giao' }))
                  && gui('ban-giao', null, `Đã bàn giao cho ${vd.donVi}, đã trừ kho.`)}>Đã bàn giao shipper</button>
            )}
            {co('KHACH_DA_NHAN') && (
              <button type="button" onClick={() => setMoForm(moForm === 'KHACH_DA_NHAN' ? null : 'KHACH_DA_NHAN')}>Khách báo đã nhận</button>
            )}
            {co('HOAN_VE') && (
              <button type="button" className="nut-phu nut-nguy-hiem" onClick={() => setMoForm(moForm === 'HOAN_VE' ? null : 'HOAN_VE')}>Giao thất bại / hoàn về</button>
            )}
            {co('NHAN_HANG_HOAN') && (
              <button type="button" disabled={dangGui}
                onClick={async () => (await xacNhan({ tieuDe: 'Nhận lại hàng hoàn về?', noiDung: 'Kho đã nhận lại đủ hàng? Hàng được nhập lại kho và đơn chuyển sang Đã hủy.', nutDongY: 'Đã nhận lại hàng' }))
                  && gui('nhan-hang-hoan', {}, 'Đã nhập lại kho, đơn đã hủy. Chai hỏng (nếu có) hãy lập phiếu hàng hỏng ở trang Tồn kho.')}>Đã nhận lại hàng</button>
            )}
            {co('HOAN_TIEN') && (
              <button type="button" onClick={() => setMoForm(moForm === 'HOAN_TIEN' ? null : 'HOAN_TIEN')}>Đã hoàn tiền cho khách</button>
            )}
            {co('HUY') && (
              <button type="button" className="nut-phu nut-nguy-hiem" onClick={() => setMoForm(moForm === 'HUY' ? null : 'HUY')}>Hủy đơn</button>
            )}
          </div>

          {moForm === 'DOI_SOAT' && <FormDoiSoat tt={don.thanhToan} coVanDon={Boolean(vd)} dangGui={dangGui} loi={c}
            onGui={(duLieu) => gui('doi-soat', duLieu, don.thanhToan.phuongThuc === 'COD'
              ? 'Đã đối soát tiền COD.' : 'Đã ghi nhận tiền chuyển khoản, đơn đã được xác nhận.')} onDong={() => setMoForm(null)} />}
          {moForm === 'HOAN_TIEN' && <FormHoanTienDon soTien={don.thanhToan.soTien - don.thanhToan.soTienHoan} dangGui={dangGui} loi={c.ghiChu}
            onGui={(ghiChu) => gui('hoan-tien', { ghiChu }, 'Đã ghi nhận hoàn tiền, khách đã được báo qua email.')} onDong={() => setMoForm(null)} />}
          {moForm === 'HUY' && <FormHuy dangGui={dangGui} loi={c.lyDo} onGui={(lyDo) => gui('huy', { lyDo }, 'Đã hủy đơn, hàng đang giữ đã được nhả.')} onDong={() => setMoForm(null)} />}
          {moForm === 'VAN_DON' && <FormVanDon vd={vd} dangGui={dangGui} loi={c} onGui={(duLieu) => gui('van-don', duLieu, vd ? 'Đã sửa vận đơn.' : 'Đã lưu vận đơn. In phiếu giao, dán lên kiện rồi bàn giao shipper.', 'put')} onDong={() => setMoForm(null)} />}
          {moForm === 'KHACH_DA_NHAN' && <FormKhachDaNhan maVanDon={vd?.maVanDon} dangGui={dangGui} loi={c}
            onGui={(duLieu) => gui('khach-da-nhan', duLieu, don.thanhToan.phuongThuc === 'COD'
              ? 'Đã ghi khách đã nhận hàng. Tiền COD chuyển sang chờ đối soát.' : 'Đã ghi khách đã nhận hàng.')} onDong={() => setMoForm(null)} />}
          {moForm === 'HOAN_VE' && <FormHoanVe dangGui={dangGui} loi={c.ghiChu} onGui={(ghiChu) => gui('ket-qua-giao', { ketQua: 'HOAN_VE', ghiChu }, 'Đã ghi hoàn về. Khi hàng về tới kho, bấm "Đã nhận lại hàng".')} onDong={() => setMoForm(null)} />}
        </section>
      )}

      <div className="gio-luoi">
        <section className="khung">
          <h2>Sản phẩm</h2>
          <div className="bang-cuon">
            <table className="bang">
              <thead><tr><th>Sản phẩm</th><th>SKU</th><th className="so">Đơn giá</th><th className="so">SL</th><th className="so">Thành tiền</th></tr></thead>
              <tbody>
                {don.muc.map((m) => (
                  <tr key={m.bienTheId}>
                    <td>
                      {m.tenSanPham} {m.dungTichMl}ml
                      {m.doiTraDuoc === false && <><br /><small className="nhan-khong-doi-tra">Hàng chiết – không đổi trả</small></>}
                    </td>
                    <td><code>{m.sku}</code></td>
                    <td className="so">{dinhDangTien(m.donGia)}</td>
                    <td className="so">{m.soLuong}</td>
                    <td className="so">{dinhDangTien(m.thanhTien)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <p className="dong-tien"><span>Tạm tính</span><span>{dinhDangTien(don.tamTinh)}</span></p>
          <p className="dong-tien"><span>Phí giao hàng (khách trả)</span><span>{don.phiShip === 0 ? 'Miễn phí' : dinhDangTien(don.phiShip)}</span></p>
          {don.giamGia > 0 && <p className="dong-tien"><span>Giảm giá{don.maGiamGia ? ` (${don.maGiamGia})` : ''}</span><span>−{dinhDangTien(don.giamGia)}</span></p>}
          <p className="dong-tien tong"><span>Tổng tiền</span><strong>{dinhDangTien(don.tongTien)}</strong></p>
        </section>

        <aside className="cot-ben">
          <section className="khung">
            <h2>Người nhận</h2>
            <p><strong>{don.nguoiNhan}</strong> · <a href={`tel:${don.sdtNhan}`}>{don.sdtNhan}</a><br />{don.diaChiGiao}</p>
            {don.ghiChu && <p className="goi-y">Ghi chú: {don.ghiChu}</p>}
          </section>
          <section className="khung">
            <h2>Thanh toán</h2>
            <p>{PHUONG_THUC[don.thanhToan.phuongThuc]?.ten}</p>
            {don.thanhToan.thoiGianTT && <p className="goi-y">Ghi nhận tiền lúc {dinhDangThoiGian(don.thanhToan.thoiGianTT)}</p>}
            {don.thanhToan.soTienHoan > 0 && (
              <p className="goi-y">Đã hoàn {dinhDangTien(don.thanhToan.soTienHoan)} lúc {dinhDangThoiGian(don.thanhToan.thoiGianHoan)}
                {don.thanhToan.ghiChuHoan ? ` · ${don.thanhToan.ghiChuHoan}` : ''}</p>
            )}
            {don.chuyenKhoan && (
              <p className="goi-y">Nội dung CK: <strong>{don.chuyenKhoan.noiDung}</strong>, hạn {dinhDangThoiGian(don.chuyenKhoan.hanThanhToan)}.
                {don.chuyenKhoan.daCauHinh && <> <a href={don.chuyenKhoan.qrUrl} target="_blank" rel="noreferrer">Mở mã QR</a> để gửi cho khách.</>}</p>
            )}
          </section>
          {(vd || nhanTaiQuay) && (
            <section className="khung">
              <h2>Giao vận</h2>
              {nhanTaiQuay ? <p>Khách nhận tại cửa hàng (không có vận đơn).</p> : (
                <dl className="thong-tin-ck">
                  <dt>Đơn vị</dt><dd>{vd.donVi}</dd>
                  <dt>Mã vận đơn</dt><dd><code>{vd.maVanDon}</code></dd>
                  <dt>Phí ship thật</dt><dd>{dinhDangTien(vd.phiShip)}</dd>
                  <dt>Thu hộ</dt><dd>{vd.tienThuHo > 0 ? dinhDangTien(vd.tienThuHo) : 'Không'}</dd>
                  {vd.ngayGiao && <><dt>Giao lúc</dt><dd>{dinhDangThoiGian(vd.ngayGiao)}</dd></>}
                  {vd.ghiChu && <><dt>Ghi chú</dt><dd>{vd.ghiChu}</dd></>}
                </dl>
              )}
            </section>
          )}
          {doiTra.length > 0 && (
            <section className="khung">
              <h2>Đổi trả</h2>
              <ul className="ds-tom-tat">
                {doiTra.map((y) => (
                  <li key={y.id}>
                    <span><Link to={`/quan-tri/doi-tra/${y.id}`}>#{y.id} · {HINH_THUC_DT[y.hinhThuc].ten}</Link> · {y.soSanPham} chai</span>
                    <span className={`nhan ${BUOC_DOI_TRA[y.buoc].mau}`}>{BUOC_DOI_TRA[y.buoc].ten}</span>
                  </li>
                ))}
              </ul>
            </section>
          )}
          <section className="khung">
            <h2>Lịch sử</h2>
            <ol className="lich-su-don">
              {don.lichSu.map((l, i) => (
                <li key={i}>
                  <strong>{TRANG_THAI_DON[l.denTrangThai]?.ten}</strong>
                  <small className="goi-y"> · {dinhDangThoiGian(l.thoiGian)}</small>
                  <br /><small className="goi-y">{l.nguoiDoi}</small>
                  {l.ghiChu && <><br /><small>{l.ghiChu}</small></>}
                </li>
              ))}
            </ol>
          </section>
        </aside>
      </div>

      {phieuIn === 'HOA_DON' && <HoaDonIn don={don} nhanTaiQuay={don.diaChiGiao === NHAN_TAI_QUAY} />}
      {phieuIn && phieuIn !== 'HOA_DON' && <PhieuIn loai={phieuIn} don={don} />}
    </div>
  )
}

// Lát 9: đơn đã hủy mà cửa hàng đã nhận tiền – nhân viên chuyển khoản trả lại rồi ghi nhận
// Đơn VNPay cũng hoàn tay như vậy (bỏ tra cứu / hoàn tiền qua API VNPay 2026-12-02: API đó của môi trường sandbox luôn lỗi)
function FormHoanTienDon({ soTien, dangGui, loi, onGui, onDong }) {
  const [ghiChu, setGhiChu] = useState('')
  return (
    <form className="form-thao-tac form-ngang" onSubmit={(e) => { e.preventDefault(); onGui(ghiChu) }} noValidate>
      <p className="goi-y ca-dong">Chuyển khoản trả khách <strong>{dinhDangTien(soTien)}</strong> trước, rồi ghi nhận ở đây (khách nhận email báo đã hoàn tiền).</p>
      <ONhap nhan="Mã giao dịch / ghi chú (khách xem được)" value={ghiChu} maxLength={300} loi={loi} onChange={(e) => setGhiChu(e.target.value)} />
      <div className="nhom-nut">
        <button type="submit" disabled={dangGui}>
          {`Xác nhận đã hoàn ${dinhDangTien(soTien)}`}
        </button>
        <button type="button" className="nut-phu" onClick={onDong}>Đóng</button>
      </div>
    </form>
  )
}

function FormHuy({ dangGui, loi, onGui, onDong }) {
  const [lyDo, setLyDo] = useState('')
  // Lý do phía cửa hàng: đơn đã xác nhận không hủy theo ý khách (khách nhận hàng rồi đổi trả)
  const GOI_Y = ['Không liên lạc được khách', 'Hết hàng', 'Chai bị hỏng khi đóng gói', 'Đơn trùng', 'Nghi ngờ đơn ảo / địa chỉ sai']
  return (
    <form className="form-thao-tac" onSubmit={(e) => { e.preventDefault(); onGui(lyDo) }} noValidate>
      <ONhap nhan="Lý do hủy (ghi vào lịch sử đơn và gửi email cho khách)" value={lyDo} loi={loi} maxLength={300}
        onChange={(e) => setLyDo(e.target.value)} list="goi-y-ly-do" />
      <datalist id="goi-y-ly-do">{GOI_Y.map((g) => <option key={g} value={g} />)}</datalist>
      <p className="goi-y">Hàng đang giữ cho đơn được nhả về kho, mã giảm giá (nếu có) được trả lượt.</p>
      <div className="nhom-nut">
        <button type="submit" className="nut-nguy-hiem-dac" disabled={dangGui}>Xác nhận hủy</button>
        <button type="button" className="nut-phu" onClick={onDong}>Đóng</button>
      </div>
    </form>
  )
}

// Nhập số tiền thực nhận (sao kê ngân hàng / bảng kê COD); phải khớp đúng số cần nhận
function FormDoiSoat({ tt, coVanDon, dangGui, loi, onGui, onDong }) {
  const [soTien, setSoTien] = useState('')
  const [maGD, setMaGD] = useState('')
  const cod = tt.phuongThuc === 'COD'
  return (
    <form className="form-thao-tac form-ngang" noValidate
      onSubmit={(e) => { e.preventDefault(); onGui({ soTienNhan: soTien === '' ? null : Number(soTien), maGiaoDich: maGD.trim() || null }) }}>
      <p className="goi-y ca-dong">
        Cần nhận <strong>{dinhDangTien(tt.soTien)}</strong>
        {cod ? (coVanDon ? ' (tiền shipper thu hộ)' : ' (tiền mặt thu tại quầy)') : <> – tìm giao dịch có nội dung <strong>{tt.noiDungCK}</strong> trên sao kê</>}.
      </p>
      <ONhap nhan="Số tiền thực nhận (₫)" type="number" min="0" value={soTien} loi={loi.soTienNhan} onChange={(e) => setSoTien(e.target.value)} />
      <ONhap nhan={cod ? 'Mã bảng kê / phiếu thu (tùy chọn)' : 'Mã giao dịch ngân hàng (tùy chọn)'} value={maGD} loi={loi.maGiaoDich}
        maxLength={100} onChange={(e) => setMaGD(e.target.value)} />
      <div className="nhom-nut">
        <button type="submit" disabled={dangGui}>Ghi nhận</button>
        <button type="button" className="nut-phu" onClick={onDong}>Đóng</button>
      </div>
    </form>
  )
}

function FormVanDon({ vd, dangGui, loi, onGui, onDong }) {
  const [form, setForm] = useState({ donVi: vd?.donVi || 'GHN', maVanDon: vd?.maVanDon || '', phiShip: vd?.phiShip ?? '' })
  const doi = (k) => (e) => setForm({ ...form, [k]: e.target.value })
  const gui = (e) => {
    e.preventDefault()
    onGui({ donVi: form.donVi, maVanDon: form.maVanDon, phiShip: form.phiShip === '' ? null : Number(form.phiShip) })
  }
  return (
    <form className="form-thao-tac form-ngang" onSubmit={gui} noValidate>
      <ONhap nhan="Đơn vị vận chuyển" value={form.donVi} loi={loi.donVi} maxLength={50} list="goi-y-don-vi" onChange={doi('donVi')} />
      <datalist id="goi-y-don-vi">{DON_VI_GOI_Y.map((g) => <option key={g} value={g} />)}</datalist>
      <ONhap nhan="Mã vận đơn" value={form.maVanDon} loi={loi.maVanDon} maxLength={50}
        onChange={(e) => setForm({ ...form, maVanDon: e.target.value.toUpperCase() })} />
      <ONhap nhan="Phí ship trả đơn vị (₫)" type="number" min="0" value={form.phiShip} loi={loi.phiShip} onChange={doi('phiShip')} />
      <div className="nhom-nut">
        <button type="submit" disabled={dangGui}>Lưu vận đơn</button>
        <button type="button" className="nut-phu" onClick={onDong}>Đóng</button>
      </div>
    </form>
  )
}

function FormHoanVe({ dangGui, loi, onGui, onDong }) {
  const [ghiChu, setGhiChu] = useState('')
  const GOI_Y = ['Khách không nghe máy', 'Khách từ chối nhận', 'Sai địa chỉ', 'Khách hẹn lại quá số lần']
  return (
    <form className="form-thao-tac" onSubmit={(e) => { e.preventDefault(); onGui(ghiChu) }} noValidate>
      <ONhap nhan="Lý do giao thất bại" value={ghiChu} loi={loi} maxLength={300} list="goi-y-hoan"
        onChange={(e) => setGhiChu(e.target.value)} />
      <datalist id="goi-y-hoan">{GOI_Y.map((g) => <option key={g} value={g} />)}</datalist>
      <div className="nhom-nut">
        <button type="submit" disabled={dangGui}>Ghi hoàn về</button>
        <button type="button" className="nut-phu" onClick={onDong}>Đóng</button>
      </div>
    </form>
  )
}

// Phiếu in: phiếu đóng gói (danh sách soạn hàng) hoặc phiếu giao dán lên kiện. Chỉ hiện khi in.
function PhieuIn({ loai, don }) {
  const vd = don.vanDon
  const thuHo = vd ? vd.tienThuHo : (don.thanhToan.phuongThuc === 'COD' ? don.tongTien : 0)
  return (
    <div className="phieu-in">
      <h2>HALU Perfume – {loai === 'GIAO' ? 'Phiếu giao hàng' : 'Phiếu đóng gói'}</h2>
      <p>Mã đơn: <strong>{don.maDon}</strong> · Đặt lúc {dinhDangThoiGian(don.ngayDat)}</p>
      {loai === 'GIAO' && vd && <p>Đơn vị: <strong>{vd.donVi}</strong> · Mã vận đơn: <strong>{vd.maVanDon}</strong></p>}
      <p>Người nhận: <strong>{don.nguoiNhan}</strong> · {don.sdtNhan}<br />{don.diaChiGiao}</p>
      {don.ghiChu && <p>Ghi chú: {don.ghiChu}</p>}
      <table>
        <thead><tr><th>{loai === 'GIAO' ? '' : '☐'}</th><th>Sản phẩm</th><th>SKU</th><th>SL</th></tr></thead>
        <tbody>
          {don.muc.map((m) => (
            <tr key={m.bienTheId}><td>{loai === 'GIAO' ? '' : '☐'}</td><td>{m.tenSanPham} {m.dungTichMl}ml</td><td>{m.sku}</td><td>{m.soLuong}</td></tr>
          ))}
        </tbody>
      </table>
      <p className="thu-ho">Thu hộ: <strong>{thuHo > 0 ? dinhDangTien(thuHo) : '0 ₫ (đã thanh toán)'}</strong></p>
    </div>
  )
}

// Sửa lỗi L-06: hóa đơn bán hàng in đưa khách mua tại quầy (cùng khung in với phiếu đóng gói / phiếu giao).
const TEN_THANH_TOAN_HOA_DON = { COD: 'Tiền mặt', CHUYEN_KHOAN: 'Chuyển khoản', VNPAY: 'VNPay' }
// Với khách chỉ cần biết đã trả hay chưa ("Shipper đã thu tiền", "Đã đối soát" là việc nội bộ của cửa hàng)
const TIEN_HOA_DON = { CHUA_THANH_TOAN: 'Chưa thanh toán', HOAN_TIEN: 'Đã hoàn tiền' }
function HoaDonIn({ don, nhanTaiQuay }) {
  const tt = don.thanhToan
  const tenThanhToan = tt.phuongThuc === 'COD' && !nhanTaiQuay ? 'Tiền mặt khi nhận hàng (COD)' : TEN_THANH_TOAN_HOA_DON[tt.phuongThuc]
  return (
    <div className="phieu-in hoa-don-in">
      <h2>HALU Perfume – Hóa đơn bán hàng</h2>
      <p>Mã đơn: <strong>{don.maDon}</strong> · {dinhDangThoiGian(don.ngayDat)}</p>
      <p>Khách hàng: <strong>{don.nguoiNhan}</strong>{don.sdtNhan ? ` · ${don.sdtNhan}` : ''}</p>
      {!nhanTaiQuay && <p>Giao tới: {don.diaChiGiao}</p>}
      <table>
        <thead><tr><th>Sản phẩm</th><th className="so">SL</th><th className="so">Đơn giá</th><th className="so">Thành tiền</th></tr></thead>
        <tbody>
          {don.muc.map((m) => (
            <tr key={m.bienTheId}>
              <td>{m.tenSanPham} {m.dungTichMl}ml</td><td className="so">{m.soLuong}</td>
              <td className="so">{dinhDangTien(m.donGia)}</td><td className="so">{dinhDangTien(m.thanhTien)}</td>
            </tr>
          ))}
        </tbody>
      </table>
      <p className="dong-tien"><span>Tạm tính</span><span>{dinhDangTien(don.tamTinh)}</span></p>
      {don.giamGia > 0 && (
        <p className="dong-tien"><span>Giảm giá{don.maGiamGia ? ` (mã ${don.maGiamGia})` : ''}</span><span>−{dinhDangTien(don.giamGia)}</span></p>
      )}
      {don.phiShip > 0 && <p className="dong-tien"><span>Phí giao hàng</span><span>{dinhDangTien(don.phiShip)}</span></p>}
      <p className="dong-tien thu-ho"><span>Tổng cộng</span><strong>{dinhDangTien(don.tongTien)}</strong></p>
      <p>Thanh toán: <strong>{tenThanhToan}</strong> – {TIEN_HOA_DON[tt.trangThai] || 'Đã thanh toán'}</p>
      <p className="cam-on">Cảm ơn quý khách đã mua hàng tại HALU Perfume!</p>
    </div>
  )
}

// (2026-11-20) Đơn khách lẻ (không tài khoản): NV bán hàng ghi thay khách rằng khách đã nhận hàng, chọn nguồn tin
const NGUON_DA_NHAN = [
  ['ZALO', 'Khách nhắn Zalo'],
  ['FACEBOOK', 'Khách nhắn Facebook'],
  ['DIEN_THOAI', 'Khách gọi điện'],
  ['TRA_VAN_DON', 'Tra mã vận đơn: đơn vị vận chuyển báo đã giao'],
]
function FormKhachDaNhan({ maVanDon, dangGui, loi, onGui, onDong }) {
  const [nguon, setNguon] = useState('')
  const [ghiChu, setGhiChu] = useState('')
  return (
    <form className="form-thao-tac" onSubmit={(e) => { e.preventDefault(); onGui({ nguon, ghiChu }) }} noValidate>
      <p className="goi-y">Khách lẻ không có tài khoản nên không tự bấm được. Chỉ ghi khi có căn cứ khách đã nhận hàng{maVanDon ? ` (mã vận đơn ${maVanDon})` : ''}.</p>
      <div className="ds-chon" role="radiogroup" aria-label="Căn cứ khách đã nhận">
        {NGUON_DA_NHAN.map(([ma, ten]) => (
          <label key={ma} className={`o-chon ${nguon === ma ? 'dang-chon' : ''}`}>
            <input type="radio" name="nguon-da-nhan" value={ma} checked={nguon === ma} onChange={() => setNguon(ma)} />
            <span>{ten}</span>
          </label>
        ))}
      </div>
      {loi.nguon && <small className="loi">{loi.nguon}</small>}
      <ONhap nhan="Ghi chú (tùy chọn)" value={ghiChu} maxLength={200} loi={loi.ghiChu} onChange={(e) => setGhiChu(e.target.value)}
        placeholder="Ví dụ: khách nhắn lúc 9h, đủ 2 chai" />
      <div className="nhom-nut">
        <button type="submit" disabled={dangGui || !nguon}>Ghi khách đã nhận</button>
        <button type="button" className="nut-phu" onClick={onDong}>Đóng</button>
      </div>
    </form>
  )
}
