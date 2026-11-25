import { useEffect, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import axiosClient from '../../api/axiosClient.js'
import ChonSoLuong from '../../components/ChonSoLuong.jsx'
import ONhap from '../../components/ONhap.jsx'
import { docLoi } from '../../utils/loi.js'
import { dinhDangTien } from '../../utils/sanPham.js'
import GoiYMaGiamGia from '../../components/GoiYMaGiamGia.jsx'

const SO_LUONG_TOI_DA = 10 // app.gio-hang.so-luong-toi-da

// Nhân viên tạo đơn thay khách (UC18): tại quầy, qua Zalo, Facebook. "Đi như luồng Đặt hàng" (S7):
// giữ hàng, mã giảm giá, phí ship; COD / chuyển khoản đã nhận tiền thì đơn được xác nhận luôn.
// Khách lấy hàng tại quầy: đơn đi thẳng tới "Đã giao", trừ kho ngay.
export default function TaoDonTaiQuay() {
  const navigate = useNavigate()
  const [form, setForm] = useState({
    kenh: 'CUA_HANG', nhanTaiQuay: true, nguoiNhan: '', sdtNhan: '', diaChiGiao: '',
    phuongThuc: 'COD', daNhanTien: false, maGiaoDich: '', maGiamGia: '', phiShip: '', ghiChu: '',
  })
  const [khach, setKhach] = useState(null)
  const [muc, setMuc] = useState([]) // [{ bienThe, soLuong }]
  const [xemTruoc, setXemTruoc] = useState(null)
  const [loi, setLoi] = useState(null)
  const [dangGui, setDangGui] = useState(false)

  const doi = (k) => (e) => setForm({ ...form, [k]: e.target.type === 'checkbox' ? e.target.checked : e.target.value })
  const coTaiQuay = form.kenh === 'CUA_HANG'
  const nhanTaiQuay = coTaiQuay && form.nhanTaiQuay

  // Tính lại tiền (phí ship, mã giảm giá) mỗi khi giỏ / mã / phí thay đổi
  const khoaXemTruoc = JSON.stringify([muc.map((m) => [m.bienThe.bienTheId, m.soLuong]), form.maGiamGia, nhanTaiQuay, form.phiShip])
  useEffect(() => {
    if (muc.length === 0) { setXemTruoc(null); return undefined }
    const hen = setTimeout(() => {
      axiosClient.post('/quan-tri/don-hang/xem-truoc', {
        muc: muc.map((m) => ({ bienTheId: m.bienThe.bienTheId, soLuong: m.soLuong })),
        maGiamGia: form.maGiamGia.trim() || null,
        nhanTaiQuay,
        phiShip: form.phiShip === '' ? null : Number(form.phiShip),
      }).then(({ data }) => setXemTruoc(data)).catch(() => {})
    }, 350)
    return () => clearTimeout(hen)
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [khoaXemTruoc])

  // Chép một địa chỉ trong sổ của khách vào form
  const dungDiaChi = (dc, hoTen, sdt) => {
    setForm((f) => ({
      ...f,
      nguoiNhan: dc?.nguoiNhan || hoTen || f.nguoiNhan,
      sdtNhan: dc?.soDienThoai || sdt || f.sdtNhan,
      diaChiGiao: dc ? dc.chuoiDayDu : f.diaChiGiao,
    }))
  }

  const chonKhach = (k) => {
    setKhach(k)
    if (!k) return
    dungDiaChi(k.diaChi[0], k.hoTen, k.soDienThoai)
  }

  const themSanPham = (bt) => {
    setMuc((ds) => {
      const co = ds.find((m) => m.bienThe.bienTheId === bt.bienTheId)
      if (co) return ds.map((m) => (m === co ? { ...m, soLuong: Math.min(m.soLuong + 1, toiDa(bt)) } : m))
      return [...ds, { bienThe: bt, soLuong: 1 }]
    })
  }

  const gui = async (e) => {
    e.preventDefault()
    setLoi(null)
    setDangGui(true)
    try {
      const { data } = await axiosClient.post('/quan-tri/don-hang', {
        kenh: form.kenh,
        khachHangId: khach?.id ?? null,
        nguoiNhan: form.nguoiNhan,
        sdtNhan: form.sdtNhan.trim(),
        nhanTaiQuay,
        diaChiGiao: nhanTaiQuay ? null : form.diaChiGiao,
        phuongThuc: form.phuongThuc,
        daNhanTien: form.phuongThuc === 'CHUYEN_KHOAN' && form.daNhanTien,
        maGiaoDich: form.maGiaoDich || null,
        maGiamGia: form.maGiamGia.trim() || null,
        phiShip: nhanTaiQuay || form.phiShip === '' ? null : Number(form.phiShip),
        ghiChu: form.ghiChu || null,
        muc: muc.map((m) => ({ bienTheId: m.bienThe.bienTheId, soLuong: m.soLuong })),
        tongTienDuKien: xemTruoc?.tongTien ?? null,
      })
      navigate(`/quan-tri/don-hang/${data.don.id}`, { state: { thongBao: `Đã tạo đơn ${data.don.maDon}.` } })
    } catch (err) {
      setLoi(docLoi(err))
      window.scrollTo({ top: 0, behavior: 'smooth' })
    } finally {
      setDangGui(false)
    }
  }

  const c = loi?.chiTiet || {}
  return (
    <div className="trang-quan-tri">
      <p className="duong-dan"><Link to="/quan-tri/don-hang">Đơn hàng</Link> / Tạo đơn tại quầy</p>
      <h1>Tạo đơn tại quầy, Zalo, Facebook</h1>
      {loi && <p className="thong-bao loi">{loi.thongBao}</p>}

      <form onSubmit={gui} noValidate>
        <div className="gio-luoi">
          <div>
            <section className="khung">
              <h2>Sản phẩm</h2>
              <TimBienThe onChon={themSanPham} />
              {c.muc && <small className="loi">{c.muc}</small>}
              {muc.length === 0 ? <p className="goi-y">Chưa chọn sản phẩm nào.</p> : (
                <div className="bang-cuon">
                  <table className="bang">
                    <thead><tr><th>Sản phẩm</th><th className="so">Đơn giá</th><th>SL</th><th className="so">Thành tiền</th><th></th></tr></thead>
                    <tbody>
                      {muc.map((m) => (
                        <tr key={m.bienThe.bienTheId}>
                          <td>{m.bienThe.tenSanPham} {m.bienThe.dungTichMl}ml<small className="goi-y">{m.bienThe.sku} · còn {m.bienThe.conLai}</small></td>
                          <td className="so">{dinhDangTien(m.bienThe.giaHienTai)}</td>
                          <td>
                            <ChonSoLuong giaTri={m.soLuong} toiDa={toiDa(m.bienThe)}
                              onDoi={(sl) => setMuc((ds) => ds.map((x) => (x === m ? { ...x, soLuong: sl } : x)))} />
                          </td>
                          <td className="so">{dinhDangTien(m.bienThe.giaHienTai * m.soLuong)}</td>
                          <td><button type="button" className="nut-phu nut-nguy-hiem" aria-label="Bỏ dòng"
                            onClick={() => setMuc((ds) => ds.filter((x) => x !== m))}>×</button></td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}
            </section>

            <section className="khung">
              <h2>Khách hàng</h2>
              <div className="luoi-2">
                <ONhap nhan="Kênh" value={form.kenh} loi={c.kenh}
                  onChange={(e) => setForm({ ...form, kenh: e.target.value })}
                  luaChon={[{ giaTri: 'CUA_HANG', nhan: 'Tại cửa hàng' }, { giaTri: 'ZALO', nhan: 'Zalo' }, { giaTri: 'FACEBOOK', nhan: 'Facebook' }]} />
                {coTaiQuay && (
                  <label className="o-tick o-tick-giua">
                    <input type="checkbox" checked={form.nhanTaiQuay} onChange={doi('nhanTaiQuay')} />
                    Khách lấy hàng ngay tại quầy (không giao)
                  </label>
                )}
              </div>
              <TimKhach khach={khach} onChon={chonKhach} />
              {khach && khach.diaChi.length > 1 && !nhanTaiQuay && (
                <ONhap nhan="Chọn từ sổ địa chỉ của khách" value="" chonTrong="— Chọn địa chỉ —"
                  onChange={(e) => {
                    const dc = khach.diaChi.find((d) => String(d.id) === e.target.value)
                    if (dc) dungDiaChi(dc)
                  }}
                  luaChon={khach.diaChi.map((d) => ({ giaTri: d.id, nhan: `${d.nguoiNhan} – ${d.chuoiDayDu}` }))} />
              )}
              <div className="luoi-2">
                <ONhap nhan={nhanTaiQuay ? 'Tên khách' : 'Người nhận'} value={form.nguoiNhan} loi={c.nguoiNhan} maxLength={100} onChange={doi('nguoiNhan')} />
                <ONhap nhan="Số điện thoại" value={form.sdtNhan} loi={c.sdtNhan} inputMode="numeric" maxLength={10} onChange={doi('sdtNhan')} />
              </div>
              {!nhanTaiQuay && (
                <ONhap nhan="Địa chỉ giao hàng" value={form.diaChiGiao} loi={c.diaChiGiao} maxLength={500}
                  placeholder="Số nhà, đường, phường/xã, tỉnh/thành" onChange={doi('diaChiGiao')} />
              )}
              <ONhap nhan="Ghi chú" value={form.ghiChu} loi={c.ghiChu} maxLength={500} onChange={doi('ghiChu')} />
            </section>
          </div>

          <aside className="tom-tat-gio">
            <section className="khung">
              <h2>Thanh toán</h2>
              <ONhap nhan="Cách thanh toán" value={form.phuongThuc} loi={c.phuongThuc} onChange={doi('phuongThuc')}
                luaChon={[
                  { giaTri: 'COD', nhan: nhanTaiQuay ? 'Tiền mặt tại quầy' : 'COD (thu khi giao)' },
                  { giaTri: 'CHUYEN_KHOAN', nhan: 'Chuyển khoản' },
                ]} />
              {form.phuongThuc === 'CHUYEN_KHOAN' && (
                <>
                  <label className="o-tick">
                    <input type="checkbox" checked={form.daNhanTien} onChange={doi('daNhanTien')} />
                    Đã thấy tiền vào tài khoản
                  </label>
                  {c.daNhanTien && <small className="loi">{c.daNhanTien}</small>}
                  {form.daNhanTien
                    ? <ONhap nhan="Mã giao dịch (tùy chọn)" value={form.maGiaoDich} loi={c.maGiaoDich} maxLength={100} onChange={doi('maGiaoDich')} />
                    : <p className="goi-y">Chưa nhận tiền: đơn chờ khách chuyển khoản (có hạn), mở đơn để lấy mã QR gửi khách.</p>}
                </>
              )}
              <ONhap nhan="Mã giảm giá" value={form.maGiamGia} loi={c.maGiamGia || xemTruoc?.loiMaGiamGia} maxLength={40}
                onChange={(e) => setForm({ ...form, maGiamGia: e.target.value.toUpperCase() })} />
              {xemTruoc?.moTaGiam && <small className="con-hang">{xemTruoc.maGiamGia}: {xemTruoc.moTaGiam}</small>}
              {/* Lát 6 nâng cấp: gợi ý mã công khai theo tạm tính, bấm "Dùng" để điền mã (tính lại tiền tự động) */}
              <GoiYMaGiamGia tamTinh={xemTruoc?.tamTinh || 0} maDangDung={xemTruoc?.maGiamGia}
                onDung={(ma) => setForm((f) => ({ ...f, maGiamGia: ma }))} />
              {!nhanTaiQuay && (
                <ONhap nhan="Phí giao hàng (trống = theo bảng phí)"
                  type="number" min="0" value={form.phiShip} loi={c.phiShip} onChange={doi('phiShip')} />
              )}
              {xemTruoc && (
                <>
                  <p className="dong-tien"><span>Tạm tính</span><span>{dinhDangTien(xemTruoc.tamTinh)}</span></p>
                  <p className="dong-tien"><span>Phí giao hàng</span><span>{xemTruoc.phiShip === 0 ? 'Miễn phí' : dinhDangTien(xemTruoc.phiShip)}</span></p>
                  {xemTruoc.giamGia > 0 && <p className="dong-tien"><span>Giảm giá</span><span>−{dinhDangTien(xemTruoc.giamGia)}</span></p>}
                  <p className="dong-tien tong"><span>Tổng</span><strong>{dinhDangTien(xemTruoc.tongTien)}</strong></p>
                </>
              )}
              <button type="submit" disabled={dangGui || muc.length === 0}>
                {dangGui ? 'Đang tạo…' : nhanTaiQuay ? 'Tạo đơn & giao tại quầy' : 'Tạo đơn'}
              </button>
            </section>
          </aside>
        </div>
      </form>
    </div>
  )
}

const toiDa = (bt) => Math.max(1, Math.min(SO_LUONG_TOI_DA, bt.conLai))

// Ô tìm biến thể đang bán (tên, thương hiệu, SKU); bấm để thêm vào đơn
function TimBienThe({ onChon }) {
  const [tuKhoa, setTuKhoa] = useState('')
  const [ds, setDs] = useState(null)

  useEffect(() => {
    const tk = tuKhoa.trim()
    if (tk.length < 2) { setDs(null); return undefined }
    const hen = setTimeout(() => {
      axiosClient.get('/quan-tri/don-hang/bien-the', { params: { tuKhoa: tk } })
        .then(({ data }) => setDs(data)).catch(() => setDs([]))
    }, 300)
    return () => clearTimeout(hen)
  }, [tuKhoa])

  return (
    <div className="o-tim-goi-y">
      <input type="search" placeholder="Tìm sản phẩm: tên, thương hiệu hoặc SKU" value={tuKhoa}
        onChange={(e) => setTuKhoa(e.target.value)} aria-label="Tìm sản phẩm" />
      {ds && (
        <ul className="ds-goi-y">
          {ds.length === 0 && <li className="goi-y">Không thấy sản phẩm đang bán phù hợp</li>}
          {ds.map((bt) => (
            <li key={bt.bienTheId}>
              <button type="button" disabled={bt.conLai === 0} onClick={() => { onChon(bt); setTuKhoa(''); setDs(null) }}>
                <span>{bt.tenSanPham} {bt.dungTichMl}ml <small className="goi-y">{bt.thuongHieu} · {bt.sku}</small></span>
                <span>{dinhDangTien(bt.giaHienTai)} <small className={bt.conLai === 0 ? 'het-hang' : 'goi-y'}>{bt.conLai === 0 ? 'hết hàng' : `còn ${bt.conLai}`}</small></span>
              </button>
            </li>
          ))}
        </ul>
      )}
    </div>
  )
}

// Tìm tài khoản khách (email, SĐT, tên) để gắn đơn – khách xem được đơn trong tài khoản; bỏ trống = khách lẻ
function TimKhach({ khach, onChon }) {
  const [tuKhoa, setTuKhoa] = useState('')
  const [ds, setDs] = useState(null)

  useEffect(() => {
    const tk = tuKhoa.trim()
    if (tk.length < 2) { setDs(null); return undefined }
    const hen = setTimeout(() => {
      axiosClient.get('/quan-tri/don-hang/khach-hang', { params: { tuKhoa: tk } })
        .then(({ data }) => setDs(data)).catch(() => setDs([]))
    }, 300)
    return () => clearTimeout(hen)
  }, [tuKhoa])

  if (khach) {
    return (
      <p className="thong-bao thanh-cong">
        Gắn với tài khoản <strong>{khach.hoTen}</strong> ({khach.email}){' '}
        <button type="button" className="nut-phu" onClick={() => onChon(null)}>Bỏ</button>
      </p>
    )
  }
  return (
    <div className="o-tim-goi-y">
      <input type="search" placeholder="Khách có tài khoản? Tìm theo email, SĐT, tên (bỏ trống = khách lẻ)" value={tuKhoa}
        onChange={(e) => setTuKhoa(e.target.value)} aria-label="Tìm tài khoản khách" />
      {ds && (
        <ul className="ds-goi-y">
          {ds.length === 0 && <li className="goi-y">Không thấy tài khoản phù hợp</li>}
          {ds.map((k) => (
            <li key={k.id}>
              <button type="button" onClick={() => { onChon(k); setTuKhoa(''); setDs(null) }}>
                <span>{k.hoTen} <small className="goi-y">{k.email}</small></span>
                <span className="goi-y">{k.soDienThoai || ''}</span>
              </button>
            </li>
          ))}
        </ul>
      )}
    </div>
  )
}
