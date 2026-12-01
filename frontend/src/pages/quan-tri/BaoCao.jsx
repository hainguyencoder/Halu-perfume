import { useEffect, useMemo, useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import axiosClient from '../../api/axiosClient.js'
import BieuDoCot from '../../components/BieuDoCot.jsx'
import { KENH_BAN, PHUONG_THUC, TRANG_THAI_DON, THE_TRANG_THAI, dinhDangNgay } from '../../utils/donHang.js'
import { dinhDangTien } from '../../utils/sanPham.js'
import { docLoi } from '../../utils/loi.js'

// Báo cáo thống kê cho chủ cửa hàng (UC16, S15). Kỳ báo cáo nằm trên URL (?tuNgay=&denNgay=) để gửi lại được.
// Doanh thu chỉ tính tiền đã về thật (đã thanh toán / đã đối soát), trừ tiền đã hoàn cho khách.

// Ngày theo giờ máy (Asia/Ho_Chi_Minh) dạng yyyy-MM-dd
const ngay = (d) => `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`

function cacKy() {
  const homNay = new Date()
  const truoc = (soNgay) => { const d = new Date(homNay); d.setDate(d.getDate() - soNgay); return d }
  const dauThang = new Date(homNay.getFullYear(), homNay.getMonth(), 1)
  const dauThangTruoc = new Date(homNay.getFullYear(), homNay.getMonth() - 1, 1)
  const cuoiThangTruoc = new Date(homNay.getFullYear(), homNay.getMonth(), 0)
  return [
    { ma: '7', ten: '7 ngày', tu: ngay(truoc(6)), den: ngay(homNay) },
    { ma: '30', ten: '30 ngày', tu: ngay(truoc(29)), den: ngay(homNay) },
    { ma: 'thang', ten: 'Tháng này', tu: ngay(dauThang), den: ngay(homNay) },
    { ma: 'thang-truoc', ten: 'Tháng trước', tu: ngay(dauThangTruoc), den: ngay(cuoiThangTruoc) },
    { ma: 'nam', ten: 'Năm nay', tu: ngay(new Date(homNay.getFullYear(), 0, 1)), den: ngay(homNay) },
  ]
}

const nhanMoc = (moc, theo) => {
  if (theo === 'THANG') { const [n, t] = moc.split('-'); return `Tháng ${Number(t)}/${n}` }
  return dinhDangNgay(moc)
}
const nhanNgan = (moc, theo) => {
  const [n, t, d] = moc.split('-')
  return theo === 'THANG' ? `${t}/${n.slice(2)}` : `${d}/${t}`
}

// Phần trăm thay đổi so với kỳ trước; null khi kỳ trước bằng 0
function soSanh(nay, truoc) {
  if (!truoc) return null
  return Math.round(((nay - truoc) / Math.abs(truoc)) * 100)
}

function ChuSoSanh({ nay, truoc }) {
  const p = soSanh(nay, truoc)
  if (p === null) return <small className="goi-y">Kỳ trước chưa có số liệu</small>
  return (
    <small className={p >= 0 ? 'so-tang' : 'so-giam'}>
      {p >= 0 ? '▲' : '▼'} {Math.abs(p)}% so với kỳ trước
    </small>
  )
}

function taiCsv(bc) {
  const dong = [['Mốc', 'Tiền nhận', 'Tiền hoàn', 'Doanh thu thực', 'Số đơn có tiền về']]
  bc.bieuDo.forEach((d) => dong.push([nhanMoc(d.moc, bc.theo), d.tienNhan, d.tienHoan, d.doanhThu, d.soDon]))
  dong.push([])
  dong.push(['Sản phẩm bán chạy', 'Thương hiệu', 'Chai đã giao', 'Chai trả lại', 'Chai giữ lại', 'Doanh số niêm yết', 'Mã giảm giá', 'Doanh số thực tế'])
  bc.sanPhamBanChay.forEach((s) => dong.push([s.ten, s.thuongHieu ?? '', s.soLuongBan, s.soLuongTra, s.soLuongThuc, s.doanhSoNiemYet, s.giamGia, s.doanhSoThuc]))
  dong.push([])
  const cp = bc.chiPhi
  dong.push(['Chi phí cửa hàng tự chịu (không trừ vào doanh thu thực)', 'Số lượng', 'Số tiền'])
  dong.push(['Chai hỏng do khách trả (theo giá bán trên đơn)', cp.hangHong.soChai, cp.hangHong.tien])
  dong.push(['Phí ship hàng trả về', cp.shipHoanVe.soKien, cp.shipHoanVe.tien])
  dong.push(['Phí ship đơn miễn phí giao', cp.shipMienPhi.soDon, cp.shipMienPhi.tien])
  dong.push(['Tổng', '', cp.tong])
  const csv = dong.map((d) => d.map((o) => `"${String(o).replaceAll('"', '""')}"`).join(',')).join('\r\n')
  const url = URL.createObjectURL(new Blob(['﻿' + csv], { type: 'text/csv;charset=utf-8' }))
  const a = document.createElement('a')
  a.href = url
  a.download = `bao-cao-${bc.tuNgay}_${bc.denNgay}.csv`
  a.click()
  URL.revokeObjectURL(url)
}

// Bảng chia theo kênh / cách thanh toán, có thanh tỉ lệ (một màu, dài = phần doanh thu)
function BangNhom({ tieuDe, dong, ten, tong }) {
  return (
    <section className="khung">
      <h2>{tieuDe}</h2>
      {dong.length === 0 ? <p className="trong">Chưa có tiền về trong kỳ.</p> : (
        <div className="bang-cuon">
          <table className="bang">
            <thead><tr><th>{tieuDe.replace('Theo ', '')}</th><th className="so">Đơn</th><th className="so">Doanh thu thực</th><th>Tỉ lệ</th></tr></thead>
            <tbody>
              {dong.map((d) => {
                const tiLe = tong > 0 ? Math.max(0, d.doanhThu / tong) : 0
                return (
                  <tr key={d.ma}>
                    <td>{ten(d.ma)}{d.tienHoan > 0 && <small>Đã hoàn {dinhDangTien(d.tienHoan)}</small>}</td>
                    <td className="so">{d.soDon}</td>
                    <td className="so">{dinhDangTien(d.doanhThu)}</td>
                    <td className="o-ti-le"><span className="thanh-ti-le"><span style={{ width: `${tiLe * 100}%` }} /></span>{Math.round(tiLe * 100)}%</td>
                  </tr>
                )
              })}
            </tbody>
          </table>
        </div>
      )}
    </section>
  )
}

export default function BaoCao() {
  const [thamSo, setThamSo] = useSearchParams()
  const ky = useMemo(cacKy, [])
  const tuNgay = thamSo.get('tuNgay') || ky[1].tu
  const denNgay = thamSo.get('denNgay') || ky[1].den
  const [oTu, setOTu] = useState(tuNgay)
  const [oDen, setODen] = useState(denNgay)
  const [bc, setBc] = useState(null)
  const [loi, setLoi] = useState(null)
  const [dangTai, setDangTai] = useState(true)
  const [xemBang, setXemBang] = useState(false)

  useEffect(() => {
    setOTu(tuNgay)
    setODen(denNgay)
    setDangTai(true)
    setLoi(null)
    axiosClient.get('/quan-tri/bao-cao', { params: { tuNgay, denNgay } })
      .then(({ data }) => setBc(data))
      .catch((err) => setLoi(docLoi(err).thongBao))
      .finally(() => setDangTai(false))
  }, [tuNgay, denNgay])

  const chonKy = (tu, den) => setThamSo({ tuNgay: tu, denNgay: den })
  const kyDangChon = ky.find((k) => k.tu === tuNgay && k.den === denNgay)?.ma

  const t = bc?.tien
  const truoc = bc?.kyTruoc
  const dh = bc?.donHang
  const cp = bc?.chiPhi

  return (
    <div className="trang-quan-tri trang-bao-cao">
      <div className="tieu-de-trang">
        <h1>Báo cáo</h1>
        {bc && <button type="button" className="nut-phu" onClick={() => taiCsv(bc)}>Tải CSV</button>}
      </div>

      <div className="bo-loc">
        <div className="the-trang-thai">
          {ky.map((k) => (
            <button key={k.ma} type="button" className={kyDangChon === k.ma ? 'dang-chon' : ''} onClick={() => chonKy(k.tu, k.den)}>{k.ten}</button>
          ))}
        </div>
        <form className="o-ngay" onSubmit={(e) => { e.preventDefault(); if (oTu && oDen) chonKy(oTu, oDen) }}>
          <input type="date" value={oTu} max={oDen} onChange={(e) => setOTu(e.target.value)} aria-label="Từ ngày" />
          –
          <input type="date" value={oDen} min={oTu} onChange={(e) => setODen(e.target.value)} aria-label="Đến ngày" />
          <button type="submit" className="nut-phu">Xem</button>
        </form>
      </div>

      {loi && <p className="thong-bao loi">{loi}</p>}
      {!bc ? (!loi && <p>Đang tải…</p>) : (
        <div className={dangTai ? 'dang-tai-lai' : ''}>
          <p className="goi-y">
            Từ {dinhDangNgay(bc.tuNgay)} đến {dinhDangNgay(bc.denNgay)} · so với {dinhDangNgay(truoc.tuNgay)} – {dinhDangNgay(truoc.denNgay)}
          </p>

          <div className="the-so-lieu the-bao-cao">
            <div className="noi-bat">
              <span>Doanh thu thực</span>
              <strong>{dinhDangTien(t.doanhThu)}</strong>
              <ChuSoSanh nay={t.doanhThu} truoc={truoc.doanhThu} />
            </div>
            <div>
              <span>Tiền đã nhận · {t.soDonCoTien} đơn</span>
              <strong>{dinhDangTien(t.tienNhan)}</strong>
              <small className="goi-y">Trung bình {dinhDangTien(t.giaTriTrungBinh)} / đơn</small>
            </div>
            <div>
              <span>Đã hoàn cho khách</span>
              <strong>{dinhDangTien(t.tienHoan)}</strong>
            </div>
            <div>
              <span>Đơn đặt trong kỳ</span>
              <strong>{dh.soDonDat}</strong>
              <ChuSoSanh nay={dh.soDonDat} truoc={truoc.soDonDat} />
            </div>
            <div>
              <span>Khách</span>
              <strong>{bc.khachHang.khachMua}</strong>
              <small className="goi-y">tài khoản có đơn · {bc.khachHang.khachMoi} khách mới đăng ký</small>
            </div>
            <div>
              <span>Chai hỏng do khách trả</span>
              <strong>{dinhDangTien(cp.hangHong.tien)}</strong>
              <small className="goi-y">{cp.hangHong.soChai} chai · theo giá bán trên đơn</small>
            </div>
            <div className={cp.shipHoanVe.soChuaNhap > 0 ? 'canh-bao' : ''}>
              <span>Phí ship hàng trả về</span>
              <strong>{dinhDangTien(cp.shipHoanVe.tien)}</strong>
              <small className="goi-y">
                {cp.shipHoanVe.soKien} kiện cửa hàng trả cước
                {cp.shipHoanVe.soChuaNhap > 0 && ` · ${cp.shipHoanVe.soChuaNhap} yêu cầu kho chưa nhập phí`}
              </small>
            </div>
            <div>
              <span>Phí ship đơn miễn phí giao</span>
              <strong>{dinhDangTien(cp.shipMienPhi.tien)}</strong>
              <small className="goi-y">{cp.shipMienPhi.soDon} đơn · phí thật trả đơn vị vận chuyển</small>
            </div>
          </div>
          <p className="goi-y">
            Chi phí cửa hàng tự chịu trong kỳ: <strong>{dinhDangTien(cp.tong)}</strong> – chủ cửa hàng trả riêng,
            không trừ vào doanh thu thực.
          </p>

          <section className="khung">
            <div className="tieu-de-trang">
              <h2>Doanh thu thực theo {bc.theo === 'THANG' ? 'tháng' : 'ngày'}</h2>
              <button type="button" className="nut-chu" onClick={() => setXemBang((x) => !x)}>
                {xemBang ? 'Xem biểu đồ' : 'Xem dạng bảng'}
              </button>
            </div>
            {xemBang ? (
              <div className="bang-cuon">
                <table className="bang">
                  <thead><tr><th>{bc.theo === 'THANG' ? 'Tháng' : 'Ngày'}</th><th className="so">Tiền nhận</th><th className="so">Tiền hoàn</th><th className="so">Doanh thu thực</th><th className="so">Đơn</th></tr></thead>
                  <tbody>
                    {bc.bieuDo.map((d) => (
                      <tr key={d.moc} className={d.soDon === 0 && d.tienHoan === 0 ? 'mo' : ''}>
                        <td>{nhanMoc(d.moc, bc.theo)}</td>
                        <td className="so">{dinhDangTien(d.tienNhan)}</td>
                        <td className="so">{d.tienHoan ? dinhDangTien(d.tienHoan) : '—'}</td>
                        <td className="so">{dinhDangTien(d.doanhThu)}</td>
                        <td className="so">{d.soDon}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            ) : t.tienNhan === 0 && t.tienHoan === 0 ? (
              <p className="trong">Chưa có tiền về trong kỳ này.</p>
            ) : (
              <BieuDoCot
                moTa={`Doanh thu thực theo ${bc.theo === 'THANG' ? 'tháng' : 'ngày'} từ ${dinhDangNgay(bc.tuNgay)} đến ${dinhDangNgay(bc.denNgay)}`}
                diem={bc.bieuDo.map((d) => ({ ...d, giaTri: d.doanhThu }))}
                nhanMoc={(m) => nhanMoc(m, bc.theo)}
                nhanNgan={(m) => nhanNgan(m, bc.theo)}
                chuGiaTri={(v) => `Doanh thu thực ${dinhDangTien(v)}`}
                noiDungGoiY={(d) => (
                  <>
                    <small>Nhận {dinhDangTien(d.tienNhan)} · {d.soDon} đơn</small>
                    {d.tienHoan > 0 && <small>Hoàn {dinhDangTien(d.tienHoan)}</small>}
                  </>
                )}
              />
            )}
            <p className="goi-y">
              Tính theo ngày cửa hàng nhận tiền của khách: chuyển khoản lúc nhân viên xác nhận, COD lúc giao xong / thu tại quầy và
              chỉ khi đã đối soát. Tiền hoàn trừ vào đúng ngày hoàn từng lần (một đơn trả hàng nhiều lần thì mỗi lần tính một ngày).
              {bc.choThuHo.soDon > 0 && (
                <> Hiện còn <Link to="/quan-tri/doi-soat?loai=COD">{bc.choThuHo.soDon} đơn COD / tiền két ({dinhDangTien(bc.choThuHo.soTien)})</Link> chưa
                  đối soát nên chưa tính.</>
              )}
            </p>
          </section>

          <section className="khung">
            <h2>Đơn hàng đặt trong kỳ</h2>
            <div className="the-so-lieu">
              <div><strong>{dh.soDonThanhCong}</strong><span>Đã tới tay khách (đã giao, hoàn tất)</span></div>
              <div><strong>{dh.soDonDangXuLy}</strong><span>Đang xử lý (chưa giao xong)</span></div>
              <div className={dh.soDonHuy > 0 ? 'nguy-hiem' : ''}>
                <strong>{dh.soDonHuy}</strong>
                <span>Đã hủy{dh.soDonDat > 0 && ` · ${Math.round((dh.soDonHuy / dh.soDonDat) * 100)}% số đơn`}</span>
              </div>
            </div>
            <div className="nhom-nut">
              {THE_TRANG_THAI.map((tt) => (
                <span key={tt} className={`nhan ${TRANG_THAI_DON[tt].mau}`}>{TRANG_THAI_DON[tt].ten}: {dh.theoTrangThai[tt]}</span>
              ))}
            </div>
          </section>

          <div className="luoi-2">
            <BangNhom tieuDe="Theo kênh bán" dong={bc.theoKenh} ten={(m) => KENH_BAN[m]} tong={t.doanhThu} />
            <BangNhom tieuDe="Theo cách thanh toán" dong={bc.theoPhuongThuc} ten={(m) => PHUONG_THUC[m]?.ten ?? m} tong={t.doanhThu} />
          </div>

          <section className="khung">
            <h2>Sản phẩm bán chạy</h2>
            {bc.sanPhamBanChay.length === 0 ? <p className="trong">Chưa có đơn nào đặt trong kỳ được giao tới khách.</p> : (
              <div className="bang-cuon">
                <table className="bang">
                  <thead>
                    <tr><th>#</th><th>Sản phẩm</th><th className="so">Chai đã giao</th><th className="so">Trả lại</th><th className="so">Bán được</th><th className="so">Doanh số niêm yết</th><th className="so">Doanh số thực tế</th></tr>
                  </thead>
                  <tbody>
                    {bc.sanPhamBanChay.map((s, i) => (
                      <tr key={s.sanPhamId}>
                        <td>{i + 1}</td>
                        <td>
                          <div className="o-san-pham-bang">
                            {s.anh ? <img src={s.anh} alt="" className="anh-bang" /> : <span className="anh-bang" />}
                            <div>
                              <Link to={`/quan-tri/san-pham/${s.sanPhamId}`}>{s.ten}</Link>
                              <small>{s.thuongHieu}{!s.dangBan && ' · đang ẩn'}</small>
                            </div>
                          </div>
                        </td>
                        <td className="so">{s.soLuongBan}</td>
                        <td className="so">{s.soLuongTra || '—'}</td>
                        <td className="so"><strong>{s.soLuongThuc}</strong></td>
                        <td className="so">{dinhDangTien(s.doanhSoNiemYet)}</td>
                        <td className="so">
                          <strong>{dinhDangTien(s.doanhSoThuc)}</strong>
                          {s.giamGia > 0 && <small>Mã giảm {dinhDangTien(s.giamGia)}</small>}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
            <p className="goi-y">Tính trên đơn đặt trong kỳ đã giao tới khách, trừ chai khách trả lại (đổi trả đã hoàn tất).
              Niêm yết = số chai × giá bán lúc đặt; thực tế = sau khi trừ mã giảm giá (tiền giảm của đơn chia cho từng sản phẩm
              theo tỉ lệ giá trị), chưa tính phí giao hàng.</p>
          </section>

          <section className="khung">
            <h2>Tồn kho hiện tại</h2>
            <div className="the-so-lieu">
              <div><strong>{bc.tonKho.tongChai}</strong><span>Chai trong kho · {bc.tonKho.dangGiu} đang giữ cho đơn</span></div>
              <div><strong>{dinhDangTien(bc.tonKho.giaTriTon)}</strong><span>Giá trị tồn theo giá niêm yết</span></div>
              <div className={bc.tonKho.soSapHet > 0 ? 'canh-bao' : ''}>
                <strong>{bc.tonKho.soSapHet}</strong><span>Biến thể sắp hết (≤ {bc.tonKho.nguongCanhBao} chai) / {bc.tonKho.soBienTheDangBan} đang bán</span>
              </div>
              <div className={bc.tonKho.soHetHang > 0 ? 'nguy-hiem' : ''}><strong>{bc.tonKho.soHetHang}</strong><span>Biến thể hết hàng</span></div>
            </div>
            {bc.tonKho.soSapHet > 0 && <Link to="/quan-tri/kho?tinhTrang=SAP_HET&sapXep=CON_LAI_TANG">Xem biến thể cần nhập thêm</Link>}
          </section>
        </div>
      )}
    </div>
  )
}
