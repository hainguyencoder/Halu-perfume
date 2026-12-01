import { useCallback, useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import axiosClient from '../../api/axiosClient.js'
import ONhap from '../../components/ONhap.jsx'
import TaiKhoanNhanHoan from '../../components/TaiKhoanNhanHoan.jsx'
import { dinhDangThoiGian } from '../../utils/kho.js'
import { BUOC_DOI_TRA, HINH_THUC_DT, KET_QUA_KT } from '../../utils/doiTra.js'
import { NHAN_TAI_QUAY, PHUONG_THUC, TRANG_THAI_DON, TRANG_THAI_TT } from '../../utils/donHang.js'
import { docLoi } from '../../utils/loi.js'
import { dinhDangTien } from '../../utils/sanPham.js'

// Email duyệt đã có sẵn hướng dẫn đóng gói, địa chỉ gửi về và "người nhận trả cước" (nâng cấp 2026-11-20);
// ô này chỉ là lời nhắn thêm của nhân viên, để trống cũng được
const HUONG_DAN_MAC_DINH = ''

// Lát 9 (UC20, sơ đồ S18, hoạt động 2.3): nhân viên xử lý một yêu cầu đổi trả.
// Duyệt / từ chối (NV bán hàng) → kho kiểm tra từng chai (NV kho) → hoàn tiền hoặc tạo đơn đổi (NV bán hàng).
// Nút nào hiện do backend trả về trong `thaoTac`.
export default function ChiTietDoiTraQuanTri() {
  const { id } = useParams()
  const [dl, setDl] = useState(null) // { yeuCau, don, taiKhoan, conHoanDuoc, thaoTac, luuY }
  const [loi, setLoi] = useState(null)
  const [thongBao, setThongBao] = useState(null)
  const [dangGui, setDangGui] = useState(false)
  const [moForm, setMoForm] = useState(null) // 'DUYET' | 'TU_CHOI' | 'KIEM_TRA' | 'HOAN_TAT'

  const tai = useCallback(() => axiosClient.get(`/quan-tri/doi-tra/${id}`)
    .then(({ data }) => { setDl(data); setLoi(null) })
    .catch((err) => setLoi(docLoi(err))), [id])

  useEffect(() => { tai() }, [tai])

  const gui = async (duongDan, duLieu, cauBao) => {
    setDangGui(true)
    setLoi(null)
    setThongBao(null)
    try {
      const { data } = await axiosClient.post(`/quan-tri/doi-tra/${id}/${duongDan}`, duLieu)
      setDl(data)
      setMoForm(null)
      setThongBao(cauBao)
    } catch (err) {
      setLoi(docLoi(err))
      if (err?.response?.status === 409) tai()
    } finally {
      setDangGui(false)
    }
  }

  if (!dl && loi) return <p className="thong-bao loi">{loi.thongBao}</p>
  if (!dl) return <p>Đang tải…</p>

  const { yeuCau: y, don, taiKhoan, thaoTac, luuY } = dl
  const co = (t) => thaoTac.includes(t)
  const b = BUOC_DOI_TRA[y.buoc]
  const c = loi?.chiTiet || {}
  const bat = (f) => setMoForm(moForm === f ? null : f)

  return (
    <div className="trang-quan-tri">
      <p className="duong-dan"><Link to="/quan-tri/doi-tra">Đổi trả</Link> / #{y.id}</p>
      <div className="tieu-de-trang">
        <h1>Yêu cầu đổi trả #{y.id}</h1>
        <span>
          <span className="nhan xam">{HINH_THUC_DT[y.hinhThuc].ten}</span>
          <span className={`nhan ${b.mau}`}>{b.ten}</span>
        </span>
      </div>
      <p className="goi-y">
        Đơn <Link to={`/quan-tri/don-hang/${don.id}`}><code>{don.maDon}</code></Link> · gửi lúc {dinhDangThoiGian(y.ngayTao)}
        {taiKhoan ? ` · ${taiKhoan}` : ''}
      </p>

      {thongBao && <p className="thong-bao thanh-cong">{thongBao}</p>}
      {loi && <p className="thong-bao loi">{loi.thongBao}</p>}
      {luuY.map((l) => <p key={l} className="thong-bao canh-bao">{l}</p>)}

      {thaoTac.length > 0 && (
        <section className="khung thanh-thao-tac">
          <h2>Xử lý</h2>
          <div className="nhom-nut">
            {co('DUYET') && <button type="button" onClick={() => bat('DUYET')}>Duyệt</button>}
            {co('KIEM_TRA') && <button type="button" onClick={() => bat('KIEM_TRA')}>Đã nhận hàng – ghi kết quả kiểm tra</button>}
            {co('HOAN_TAT') && <button type="button" onClick={() => bat('HOAN_TAT')}>{y.hinhThuc === 'HOAN_TIEN' ? 'Hoàn tiền & hoàn tất' : 'Tạo đơn đổi & hoàn tất'}</button>}
            {co('SUA_KIEM_TRA') && <button type="button" className="nut-phu" onClick={() => bat('SUA_KIEM_TRA')}>Sửa kết quả kiểm tra</button>}
            {co('TU_CHOI') && <button type="button" className="nut-phu nut-nguy-hiem" onClick={() => bat('TU_CHOI')}>Từ chối</button>}
          </div>
          {moForm === 'DUYET' && <FormPhanHoi nhan="Lời nhắn thêm cho khách (gửi kèm email hướng dẫn đóng gói, gửi hàng về)" macDinh={HUONG_DAN_MAC_DINH}
            nutGui="Duyệt yêu cầu" dangGui={dangGui} loi={c.phanHoi} onDong={() => setMoForm(null)}
            onGui={(phanHoi) => gui('duyet', { phanHoi }, 'Đã duyệt. Khách nhận email hướng dẫn gửi hàng về; kho kiểm tra khi hàng tới.')} />}
          {moForm === 'TU_CHOI' && <FormPhanHoi nhan="Lý do từ chối (khách xem trên trang đổi trả, không gửi email)" macDinh="" nguyHiem
            nutGui="Xác nhận từ chối" dangGui={dangGui} loi={c.phanHoi} onDong={() => setMoForm(null)}
            onGui={(phanHoi) => gui('tu-choi', { phanHoi }, 'Đã từ chối yêu cầu. Khách xem lý do trên trang đổi trả của mình.')} />}
          {moForm === 'KIEM_TRA' && <FormKiemTra muc={y.muc} phiShipCu={y.phiShipHoanVe} dangGui={dangGui} loi={c} onDong={() => setMoForm(null)}
            onGui={(duLieu) => gui('kiem-tra', duLieu, 'Đã ghi kết quả kiểm tra: chai nguyên vẹn đã nhập lại kho, chai hỏng đã ghi hàng hỏng.')} />}
          {moForm === 'SUA_KIEM_TRA' && <FormKiemTra sua muc={y.muc} phiShipCu={y.phiShipHoanVe} dangGui={dangGui} loi={c} onDong={() => setMoForm(null)}
            onGui={(duLieu) => gui('sua-kiem-tra', duLieu, 'Đã sửa kết quả kiểm tra: chai báo hỏng nhầm đã nhập lại kho để bán, chai hỏng thêm đã trừ khỏi tồn.')} />}
          {moForm === 'HOAN_TAT' && (y.hinhThuc === 'HOAN_TIEN'
            ? <FormHoanTien y={y} conHoanDuoc={dl.conHoanDuoc} dangGui={dangGui} loi={c} onDong={() => setMoForm(null)}
              onGui={(duLieu) => gui('hoan-tat', duLieu, 'Đã ghi nhận hoàn tiền, yêu cầu hoàn tất. Khách đã được báo qua email.')} />
            : <FormDoiHang y={y} don={don} dangGui={dangGui} loi={c} onDong={() => setMoForm(null)}
              onGui={(duLieu) => gui('hoan-tat', duLieu, 'Đã tạo đơn đổi hàng (đã xác nhận, chờ kho đóng gói), yêu cầu hoàn tất.')} />)}
        </section>
      )}

      <div className="gio-luoi">
        <section className="khung">
          <h2>Sản phẩm khách trả</h2>
          <div className="bang-cuon">
            <table className="bang">
              <thead><tr><th>Sản phẩm</th><th>SKU</th><th className="so">Giá đã mua</th><th className="so">SL trả</th><th>Kiểm tra</th></tr></thead>
              <tbody>
                {y.muc.map((m) => (
                  <tr key={m.id}>
                    <td>{m.tenSanPham} {m.dungTichMl}ml</td>
                    <td><code>{m.sku}</code></td>
                    <td className="so">{dinhDangTien(m.donGia)}</td>
                    <td className="so">{m.soLuong}</td>
                    <td>{m.soHong === null ? '—' : m.soHong > 0 ? <span className="nhan do">{m.soHong} hỏng</span> : <span className="nhan xanh">Nguyên vẹn</span>}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <p className="dong-tien tong"><span>Giá trị hàng trả (đã trừ phần giảm giá)</span><strong>{dinhDangTien(y.giaTriHangTra)}</strong></p>
          <h2>Lý do của khách</h2>
          <p style={{ whiteSpace: 'pre-line' }}>{y.lyDo}</p>
          {y.anh ? <a href={y.anh} target="_blank" rel="noreferrer"><img src={y.anh} alt="Ảnh khách gửi" className="anh-doi-tra" /></a>
            : <p className="goi-y">Khách không gửi ảnh.</p>}
        </section>

        <aside className="cot-ben">
          {(y.soTaiKhoanNhan || y.anhQrNhan) && (
            <section className="khung">
              <h2>Tài khoản nhận tiền hoàn</h2>
              <TaiKhoanNhanHoan y={y} chepDuoc />
            </section>
          )}
          <section className="khung">
            <h2>Đơn gốc</h2>
            <p><strong>{don.nguoiNhan}</strong> · <a href={`tel:${don.sdtNhan}`}>{don.sdtNhan}</a><br />{don.diaChiGiao}</p>
            <p className="goi-y">
              <span className={`nhan ${TRANG_THAI_DON[don.trangThai].mau}`}>{TRANG_THAI_DON[don.trangThai].ten}</span>
              {' '}Tổng {dinhDangTien(don.tongTien)}{don.giamGia > 0 ? ` (giảm ${dinhDangTien(don.giamGia)})` : ''}
            </p>
            <p className="goi-y">
              {PHUONG_THUC[don.thanhToan.phuongThuc]?.ten} · <span className={`nhan ${TRANG_THAI_TT[don.thanhToan.trangThai].mau}`}>{TRANG_THAI_TT[don.thanhToan.trangThai].ten}</span>
              {don.thanhToan.soTienHoan > 0 && <><br />Đã hoàn {dinhDangTien(don.thanhToan.soTienHoan)}</>}
            </p>
          </section>
          <section className="khung">
            <h2>Quá trình</h2>
            <ol className="lich-su-don">
              <li><strong>Khách gửi yêu cầu</strong><small className="goi-y"> · {dinhDangThoiGian(y.ngayTao)}</small></li>
              {y.ngayDuyet && (
                <li>
                  <strong>{y.trangThai === 'TU_CHOI' && !y.ngayKiemTra && !y.nguoiHoanTat ? 'Từ chối' : 'Duyệt'}</strong>
                  <small className="goi-y"> · {dinhDangThoiGian(y.ngayDuyet)}</small><br /><small className="goi-y">{y.nguoiDuyet}</small>
                  {y.phanHoi && <><br /><small style={{ whiteSpace: 'pre-line' }}>{y.phanHoi}</small></>}
                </li>
              )}
              {y.ngayKiemTra && (
                <li>
                  <strong>Kho kiểm tra: {KET_QUA_KT[y.ketQuaKiemTra].ten}</strong>
                  <small className="goi-y"> · {dinhDangThoiGian(y.ngayKiemTra)}</small><br /><small className="goi-y">{y.nguoiKiemTra}</small>
                  <br /><small>Phí ship hoàn về (cửa hàng trả): {y.phiShipHoanVe == null ? 'chưa nhập' : dinhDangTien(y.phiShipHoanVe)}</small>
                  {y.ghiChuKiemTra && <><br /><small style={{ whiteSpace: 'pre-line' }}>{y.ghiChuKiemTra}</small></>}
                </li>
              )}
              {y.ngayHoanTat && (
                <li>
                  <strong>{y.trangThai === 'TU_CHOI' ? 'Từ chối (sau khi duyệt)' : y.hinhThuc === 'HOAN_TIEN' ? `Hoàn ${dinhDangTien(y.soTienHoan)}` : 'Tạo đơn đổi'}</strong>
                  <small className="goi-y"> · {dinhDangThoiGian(y.ngayHoanTat)}</small><br /><small className="goi-y">{y.nguoiHoanTat}</small>
                  {y.donDoiId && <><br /><Link to={`/quan-tri/don-hang/${y.donDoiId}`}>Đơn đổi {y.maDonDoi}</Link></>}
                  {y.ghiChuHoanTat && <><br /><small>{y.ghiChuHoanTat}</small></>}
                  {y.trangThai === 'TU_CHOI' && y.phanHoi && <><br /><small>{y.phanHoi}</small></>}
                </li>
              )}
            </ol>
          </section>
        </aside>
      </div>
    </div>
  )
}

function FormPhanHoi({ nhan, macDinh, nutGui, nguyHiem, dangGui, loi, onGui, onDong }) {
  const [phanHoi, setPhanHoi] = useState(macDinh)
  return (
    <form className="form-thao-tac" onSubmit={(e) => { e.preventDefault(); onGui(phanHoi) }} noValidate>
      <ONhap nhan={nhan} nhieuDong value={phanHoi} maxLength={1000} loi={loi} onChange={(e) => setPhanHoi(e.target.value)} />
      <div className="nhom-nut">
        <button type="submit" className={nguyHiem ? 'nut-nguy-hiem-dac' : ''} disabled={dangGui}>{nutGui}</button>
        <button type="button" className="nut-phu" onClick={onDong}>Đóng</button>
      </div>
    </form>
  )
}

// NV kho: mỗi dòng nhập số chai hỏng (0 = nguyên vẹn hết).
// sua = sửa kết quả đã ghi nhầm (nâng cấp 2026-11-24): điền sẵn số cũ, bắt buộc lý do; kho tự cộng / trừ phần chênh lệch.
// (Nâng cấp 2026-11-26) phí ship cửa hàng trả cho kiện hàng về: bắt buộc khi kiểm tra; khi sửa điền sẵn số cũ, để trống = giữ nguyên.
function FormKiemTra({ muc, sua = false, phiShipCu, dangGui, loi, onGui, onDong }) {
  const [soHong, setSoHong] = useState(() => Object.fromEntries(muc.map((m) => [m.id, sua ? String(m.soHong ?? 0) : '0'])))
  const [ghiChu, setGhiChu] = useState('')
  const [phiShip, setPhiShip] = useState(sua && phiShipCu != null ? String(phiShipCu) : '')
  const gui = (e) => {
    e.preventDefault()
    onGui({
      ghiChu,
      phiShipHoanVe: phiShip === '' ? null : Number(phiShip),
      muc: muc.map((m) => ({ mucDoiTraId: m.id, soHong: soHong[m.id] === '' ? null : Number(soHong[m.id]) })),
    })
  }
  return (
    <form className="form-thao-tac" onSubmit={gui} noValidate>
      {sua ? (
        <p className="goi-y">Nhập lại <strong>số chai hỏng đúng</strong> cho từng dòng. Giảm số hỏng (báo hỏng nhầm) → chai được nhập lại kho để bán tiếp;
          tăng số hỏng → chai bị trừ khỏi tồn. Tiền đã hoàn / đơn đổi không thay đổi.</p>
      ) : (
        <p className="goi-y">Kiểm tra từng chai (đúng SKU, tem, còn nguyên seal / không rò rỉ). Chai nguyên vẹn được nhập lại kho để bán tiếp; chai hỏng ghi hàng hỏng.</p>
      )}
      {loi.muc && <small className="loi">{loi.muc}</small>}
      {muc.map((m) => (
        <ONhap key={m.id} nhan={`${m.tenSanPham} ${m.dungTichMl}ml (${m.sku}) – trả ${m.soLuong} chai, số chai hỏng`}
          type="number" min="0" max={m.soLuong} value={soHong[m.id]} loi={loi[`soHong.${m.id}`]}
          onChange={(e) => setSoHong({ ...soHong, [m.id]: e.target.value })} />
      ))}
      <ONhap nhan={sua ? 'Phí ship cửa hàng đã trả cho kiện hàng về (₫, để trống = giữ số cũ)'
        : 'Phí ship cửa hàng đã trả cho kiện hàng về (₫, bắt buộc – 0 nếu không mất phí)'}
        type="number" min="0" step="1000" value={phiShip} loi={loi.phiShipHoanVe} onChange={(e) => setPhiShip(e.target.value)} />
      <ONhap nhan={sua ? 'Lý do sửa (bắt buộc, nội bộ)' : 'Ghi chú kiểm tra (nội bộ, tùy chọn)'} value={ghiChu}
        maxLength={sua ? 300 : 500} loi={loi.ghiChu} onChange={(e) => setGhiChu(e.target.value)} />
      <div className="nhom-nut">
        <button type="submit" disabled={dangGui}>{sua ? 'Lưu kết quả đã sửa, cập nhật kho' : 'Lưu kết quả, cập nhật kho'}</button>
        <button type="button" className="nut-phu" onClick={onDong}>Đóng</button>
      </div>
    </form>
  )
}

// Mọi đơn (cả VNPay) đều chuyển khoản trả tay (bỏ tra cứu / hoàn tiền qua API VNPay 2026-12-02: API đó của môi trường sandbox luôn lỗi)
function FormHoanTien({ y, conHoanDuoc, dangGui, loi, onGui, onDong }) {
  const [soTien, setSoTien] = useState(String(Math.min(y.giaTriHangTra, conHoanDuoc)))
  const [ghiChu, setGhiChu] = useState('')
  return (
    <form className="form-thao-tac form-ngang" noValidate
      onSubmit={(e) => { e.preventDefault(); onGui({ soTienHoan: soTien === '' ? null : Number(soTien), ghiChu }) }}>
      <div className="ca-dong">
          <p className="goi-y">
            Chuyển khoản trả khách vào tài khoản dưới đây trước, rồi ghi lại số tiền, mã giao dịch ở đây.
            Đề xuất {dinhDangTien(y.giaTriHangTra)} (giá trị hàng trả); tối đa {dinhDangTien(conHoanDuoc)}.
          </p>
          {y.soTaiKhoanNhan || y.anhQrNhan
            ? <TaiKhoanNhanHoan y={y} chepDuoc />
            : <p className="thong-bao canh-bao">Khách chưa gửi tài khoản nhận tiền: liên hệ khách ({y.maDon}) để lấy số tài khoản.</p>}
        </div>
      <ONhap nhan="Số tiền đã hoàn (₫)" type="number" min="1" max={conHoanDuoc} value={soTien} loi={loi.soTienHoan}
        onChange={(e) => setSoTien(e.target.value)} />
      <ONhap nhan="Mã giao dịch / ghi chú (khách xem được)" value={ghiChu} maxLength={200} loi={loi.ghiChu}
        onChange={(e) => setGhiChu(e.target.value)} />
      <div className="nhom-nut">
        <button type="submit" disabled={dangGui}>Đã hoàn tiền</button>
        <button type="button" className="nut-phu" onClick={onDong}>Đóng</button>
      </div>
    </form>
  )
}

// Chọn hàng giao cho khách: mặc định đúng các biến thể khách trả, đổi / thêm qua ô tìm biến thể.
function FormDoiHang({ y, don, dangGui, loi, onGui, onDong }) {
  const [dong, setDong] = useState(() => y.muc.map((m) => ({
    bienTheId: m.bienTheId, ten: `${m.tenSanPham} ${m.dungTichMl}ml`, sku: m.sku, gia: m.giaHienTai, conLai: m.conLai, soLuong: m.soLuong,
  })))
  const [tim, setTim] = useState('')
  const [goiY, setGoiY] = useState([])
  const taiQuayBanDau = don.diaChiGiao === NHAN_TAI_QUAY
  const [taiQuay, setTaiQuay] = useState(taiQuayBanDau)
  const [nguoiNhan, setNguoiNhan] = useState(don.nguoiNhan)
  const [sdt, setSdt] = useState(don.sdtNhan)
  const [diaChi, setDiaChi] = useState(taiQuayBanDau ? '' : don.diaChiGiao)
  const [ghiChu, setGhiChu] = useState('')

  useEffect(() => {
    if (tim.trim().length < 2) { setGoiY([]); return undefined }
    const hen = setTimeout(() => {
      axiosClient.get('/quan-tri/don-hang/bien-the', { params: { tuKhoa: tim.trim() } })
        .then(({ data }) => setGoiY(data)).catch(() => setGoiY([]))
    }, 300)
    return () => clearTimeout(hen)
  }, [tim])

  const them = (bt) => {
    setDong((ds) => ds.some((d) => d.bienTheId === bt.bienTheId)
      ? ds.map((d) => (d.bienTheId === bt.bienTheId ? { ...d, soLuong: d.soLuong + 1 } : d))
      : [...ds, { bienTheId: bt.bienTheId, ten: `${bt.tenSanPham} ${bt.dungTichMl}ml`, sku: bt.sku, gia: bt.giaHienTai, conLai: bt.conLai, soLuong: 1 }])
    setTim('')
    setGoiY([])
  }
  const tamTinh = dong.reduce((t, d) => t + d.gia * d.soLuong, 0)
  const tru = Math.min(y.giaTriHangTra, tamTinh)
  const gui = (e) => {
    e.preventDefault()
    onGui({
      muc: dong.filter((d) => d.soLuong > 0).map((d) => ({ bienTheId: d.bienTheId, soLuong: d.soLuong })),
      nhanTaiQuay: taiQuay, nguoiNhan, sdtNhan: sdt, diaChiGiao: taiQuay ? null : diaChi, ghiChu,
    })
  }
  return (
    <form className="form-thao-tac" onSubmit={gui} noValidate>
      <p className="goi-y">Hàng đổi được giữ và trừ kho như đơn thường; đơn mới ở trạng thái Đã xác nhận, kho đóng gói và giao.</p>
      <div className="bang-cuon">
        <table className="bang">
          <thead><tr><th>Giao cho khách</th><th>SKU</th><th className="so">Giá hiện tại</th><th className="so">Còn bán</th><th className="so">SL</th><th /></tr></thead>
          <tbody>
            {dong.map((d) => (
              <tr key={d.bienTheId}>
                <td>{d.ten}</td><td><code>{d.sku}</code></td>
                <td className="so">{dinhDangTien(d.gia)}</td>
                <td className={`so ${d.conLai < d.soLuong ? 'giam' : ''}`}>{d.conLai}</td>
                <td className="so"><input type="number" min="1" value={d.soLuong} style={{ width: 64 }}
                  onChange={(e) => setDong(dong.map((x) => (x.bienTheId === d.bienTheId ? { ...x, soLuong: Math.max(1, Number(e.target.value) || 1) } : x)))} /></td>
                <td><button type="button" className="nut-phu" onClick={() => setDong(dong.filter((x) => x.bienTheId !== d.bienTheId))}>Bỏ</button></td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      <div className="o-tim-goi-y">
        <ONhap nhan="Thêm / đổi sang sản phẩm khác (tên, SKU)" value={tim} onChange={(e) => setTim(e.target.value)} />
        {goiY.length > 0 && (
          <ul className="ds-goi-y">
            {goiY.map((bt) => (
              <li key={bt.bienTheId}>
                <button type="button" onClick={() => them(bt)} disabled={bt.conLai === 0}>
                  {bt.tenSanPham} {bt.dungTichMl}ml · {bt.sku} · {dinhDangTien(bt.giaHienTai)} · còn {bt.conLai}
                </button>
              </li>
            ))}
          </ul>
        )}
      </div>
      {loi.muc && <small className="loi">{loi.muc}</small>}
      <p className="dong-tien"><span>Tiền hàng đổi</span><span>{dinhDangTien(tamTinh)}</span></p>
      <p className="dong-tien"><span>Trừ giá trị hàng trả</span><span>−{dinhDangTien(tru)}</span></p>
      <p className="dong-tien tong"><span>Khách bù khi nhận (COD)</span><strong>{dinhDangTien(tamTinh - tru)}</strong></p>
      {y.giaTriHangTra > tamTinh && <p className="thong-bao canh-bao">Hàng đổi rẻ hơn hàng trả {dinhDangTien(y.giaTriHangTra - tamTinh)}: phần dư không được hoàn.</p>}

      <label className="o-tick"><input type="checkbox" checked={taiQuay} onChange={(e) => setTaiQuay(e.target.checked)} /> Khách nhận hàng đổi tại cửa hàng ngay (trừ kho luôn)</label>
      <div className="form-ngang">
        <ONhap nhan="Người nhận" value={nguoiNhan} maxLength={100} loi={loi.nguoiNhan} onChange={(e) => setNguoiNhan(e.target.value)} />
        <ONhap nhan="Số điện thoại" value={sdt} maxLength={10} loi={loi.sdtNhan} onChange={(e) => setSdt(e.target.value)} />
        {!taiQuay && <ONhap nhan="Địa chỉ giao" value={diaChi} maxLength={500} loi={loi.diaChiGiao} onChange={(e) => setDiaChi(e.target.value)} />}
      </div>
      <ONhap nhan="Ghi chú (tùy chọn)" value={ghiChu} maxLength={200} loi={loi.ghiChu} onChange={(e) => setGhiChu(e.target.value)} />
      <div className="nhom-nut">
        <button type="submit" disabled={dangGui || dong.length === 0}>Tạo đơn đổi & hoàn tất</button>
        <button type="button" className="nut-phu" onClick={onDong}>Đóng</button>
      </div>
    </form>
  )
}
