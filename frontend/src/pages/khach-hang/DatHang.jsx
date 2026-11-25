import { useCallback, useEffect, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import axiosClient from '../../api/axiosClient.js'
import BuocMuaHang from '../../components/BuocMuaHang.jsx'
import DuongDan from '../../components/DuongDan.jsx'
import GoiYMaGiamGia from '../../components/GoiYMaGiamGia.jsx'
import FormDiaChi from '../../components/FormDiaChi.jsx'
import ONhap from '../../components/ONhap.jsx'
import { useAuth } from '../../store/AuthContext.jsx'
import KhungCho from '../../components/KhungCho.jsx'
import { useGioHang } from '../../store/GioHangContext.jsx'
import { useThongBaoNhanh } from '../../store/ThongBaoNhanhContext.jsx'
import { PHUONG_THUC, moTrangThanhToan } from '../../utils/donHang.js'
import { docLoi } from '../../utils/loi.js'
import { dinhDangTien } from '../../utils/sanPham.js'

// Trang đặt hàng (UC10, sơ đồ S7): chọn địa chỉ, nhập mã giảm giá, chọn cách thanh toán, bấm Đặt hàng.
// Số tiền luôn lấy từ backend (POST /don-hang/xem-truoc); khi đặt gửi kèm tổng tiền đang thấy để
// backend báo lại nếu giá vừa đổi.
// Lát 12: VNPay / MoMo – đặt xong xin link thanh toán rồi chuyển khách sang cổng (S8); cổng chưa cấu hình thì khóa.
// UI-5: thanh bước mua hàng, 3 mục đánh số 01–03 bên trái, khung đơn hàng (ảnh nhỏ, mã giảm giá, tổng) dính bên phải.
export default function DatHang() {
  const { phien } = useAuth()
  const { taiLai: taiLaiGio } = useGioHang()
  const { bao } = useThongBaoNhanh()
  const navigate = useNavigate()

  const [diaChi, setDiaChi] = useState(null)
  const [diaChiId, setDiaChiId] = useState(null)
  const [themDiaChi, setThemDiaChi] = useState(false)

  const [xemTruoc, setXemTruoc] = useState(null)
  const [maNhap, setMaNhap] = useState('')
  const [maApDung, setMaApDung] = useState(null)
  const [loiMa, setLoiMa] = useState(null)
  const [dangThuMa, setDangThuMa] = useState(false)

  const [phuongThuc, setPhuongThuc] = useState('COD')
  const [ghiChu, setGhiChu] = useState('')
  const [loi, setLoi] = useState(null)
  const [loiTai, setLoiTai] = useState(null)
  const [dangDat, setDangDat] = useState(false)

  const taiDiaChi = useCallback(async (chonId) => {
    const { data } = await axiosClient.get('/dia-chi')
    setDiaChi(data)
    setDiaChiId((cu) => {
      const muon = chonId ?? cu
      if (muon && data.some((d) => d.id === muon)) return muon
      return data.find((d) => d.macDinh)?.id ?? data[0]?.id ?? null
    })
    setThemDiaChi(data.length === 0)
  }, [])

  // Tính lại tiền; ma = mã muốn thử (null = không dùng mã)
  const tinhTien = useCallback(async (ma) => {
    const { data } = await axiosClient.post('/don-hang/xem-truoc', { maGiamGia: ma || null })
    setXemTruoc(data)
    setMaApDung(data.maGiamGia)
    setLoiMa(data.loiMaGiamGia)
    return data
  }, [])

  useEffect(() => {
    Promise.all([taiDiaChi(), tinhTien(null)]).catch((err) => setLoiTai(docLoi(err).thongBao))
  }, [taiDiaChi, tinhTien])

  const apDungMa = async (e) => {
    e.preventDefault()
    if (!maNhap.trim()) return
    setDangThuMa(true)
    try {
      const d = await tinhTien(maNhap.trim())
      if (d.maGiamGia) bao(`Đã áp mã ${d.maGiamGia}.`)
    } catch (err) {
      setLoiMa(docLoi(err).thongBao)
    } finally {
      setDangThuMa(false)
    }
  }

  // Bấm "Dùng" ở danh sách gợi ý: áp mã như khi gõ tay (vẫn có thể bị từ chối nếu mã vừa hết lượt)
  const dungMaGoiY = async (ma) => {
    setMaNhap(ma)
    setDangThuMa(true)
    try {
      const d = await tinhTien(ma)
      if (d.maGiamGia) bao(`Đã áp mã ${d.maGiamGia}.`)
    } catch (err) {
      setLoiMa(docLoi(err).thongBao)
    } finally {
      setDangThuMa(false)
    }
  }

  const boMa = async () => {
    setMaNhap('')
    await tinhTien(null).catch(() => {})
  }

  const luuDiaChiMoi = async (form) => {
    const { data } = await axiosClient.post('/dia-chi', form)
    await taiDiaChi(data.id)
  }

  const datHang = async () => {
    setLoi(null)
    setDangDat(true)
    try {
      const { data } = await axiosClient.post('/don-hang', {
        diaChiId, phuongThuc, maGiamGia: maApDung, ghiChu, tongTienDuKien: xemTruoc.tongTien,
      })
      taiLaiGio() // giỏ đã được làm trống
      if (PHUONG_THUC[phuongThuc]?.online) {
        try {
          await moTrangThanhToan(axiosClient, data.maDon)
          return
        } catch (errTT) {
          // Đơn đã tạo, hàng đang giữ: sang trang đơn để khách bấm thanh toán lại
          navigate(`/don-hang/${data.maDon}`, {
            replace: true, state: { moiDat: true, don: data, loiThanhToan: docLoi(errTT).thongBao },
          })
          return
        }
      }
      navigate(`/don-hang/${data.maDon}`, { replace: true, state: { moiDat: true, don: data } })
    } catch (err) {
      const l = docLoi(err)
      setLoi(l)
      // Giá / tồn kho / mã vừa đổi: tính lại để khách thấy số mới
      // (mã không còn dùng được thì xem trước tự bỏ mã và trả lý do vào ô mã)
      if (err.response?.status === 409 || l.chiTiet.maGiamGia) tinhTien(maApDung).catch(() => {})
      if (l.chiTiet.diaChiId) taiDiaChi().catch(() => {})
    } finally {
      setDangDat(false)
    }
  }

  if (loiTai) return <p className="thong-bao loi">{loiTai}</p>
  if (!xemTruoc || !diaChi) return <KhungCho kieu="dong" />

  const gio = xemTruoc.gioHang
  if (!gio.muc.length) {
    return (
      <div className="trang-trong">
        <h2>Giỏ hàng đang trống</h2>
        <p>Chưa có gì để đặt.</p>
        <Link to="/san-pham" className="nut nut-lon">Xem sản phẩm</Link>
      </div>
    )
  }

  const choDat = gio.coTheDatHang && diaChiId && !themDiaChi && !dangDat
  const tenCong = PHUONG_THUC[phuongThuc]?.online ? PHUONG_THUC[phuongThuc].ten : null
  return (
    <div className="trang-dat-hang">
      <DuongDan muc={[{ nhan: 'Giỏ hàng', den: '/gio-hang' }, { nhan: 'Đặt hàng' }]} />
      <div className="dsp-dau"><h1>Đặt hàng</h1></div>
      <BuocMuaHang buoc={1} />

      {!gio.coTheDatHang && (
        <p className="thong-bao canh-bao gh-thong-bao">
          Có sản phẩm hết hàng hoặc ngừng bán. <Link to="/gio-hang">Quay lại giỏ hàng</Link> để sửa trước khi đặt.
        </p>
      )}

      <div className="gh-luoi">
        <div className="dh-cac-muc">
          <section className="dh-muc">
            <h2><span className="gy-so">01</span>Địa chỉ giao hàng</h2>
            {diaChi.length > 0 && !themDiaChi && (
              <>
                <div className="ds-chon">
                  {diaChi.map((dc) => (
                    <label key={dc.id} className={`o-chon ${diaChiId === dc.id ? 'dang-chon' : ''}`}>
                      <input type="radio" name="diaChi" checked={diaChiId === dc.id} onChange={() => setDiaChiId(dc.id)} />
                      <span>
                        <strong>{dc.nguoiNhan}</strong> · {dc.soDienThoai}
                        {dc.macDinh && <span className="nhan xanh">Mặc định</span>}
                        <small>{dc.chuoiDayDu}</small>
                      </span>
                    </label>
                  ))}
                </div>
                <div className="nhom-nut dh-nut-phu">
                  <button type="button" className="nut-phu" onClick={() => setThemDiaChi(true)}>+ Giao tới địa chỉ khác</button>
                  <Link to="/tai-khoan/dia-chi">Quản lý sổ địa chỉ</Link>
                </div>
              </>
            )}
            {themDiaChi && (
              <FormDiaChi banDau={{ nguoiNhan: phien?.hoTen || '', macDinh: diaChi.length === 0 }}
                hienMacDinh={diaChi.length > 0} nutLuu="Lưu và giao tới địa chỉ này"
                onLuu={luuDiaChiMoi} onHuy={diaChi.length ? () => setThemDiaChi(false) : null} />
            )}
          </section>

          <section className="dh-muc">
            <h2><span className="gy-so">02</span>Cách thanh toán</h2>
            <div className="ds-chon dh-thanh-toan">
              {Object.entries(PHUONG_THUC).map(([ma, pt]) => {
                const tat = pt.online && !xemTruoc.thanhToanOnline?.includes(ma)
                return (
                  <label key={ma} className={`o-chon ${phuongThuc === ma ? 'dang-chon' : ''} ${tat ? 'tat' : ''}`}>
                    <input type="radio" name="phuongThuc" value={ma} checked={phuongThuc === ma}
                      disabled={tat} onChange={() => setPhuongThuc(ma)} />
                    <span>
                      <strong>{pt.ten}</strong>
                      <small>{tat ? 'Cửa hàng chưa bật cách thanh toán này.' : pt.moTa}</small>
                    </span>
                  </label>
                )
              })}
            </div>
            {loi?.chiTiet?.phuongThuc && <p className="thong-bao loi">{loi.chiTiet.phuongThuc}</p>}
            {phuongThuc === 'CHUYEN_KHOAN' && (
              <p className="goi-y">
                Sau khi đặt, bạn có {xemTruoc.hanThanhToanPhut} phút để chuyển khoản. Quá hạn chưa nhận được tiền
                thì đơn tự hủy.
              </p>
            )}
            {tenCong && (
              <p className="goi-y">
                Bấm Đặt hàng, bạn được chuyển sang trang {tenCong} để thanh toán trong
                {' '}{xemTruoc.hanThanhToanPhut} phút. Chưa thanh toán xong thì đơn tự hủy khi hết hạn.
              </p>
            )}
          </section>

          <section className="dh-muc">
            <h2><span className="gy-so">03</span>Ghi chú cho cửa hàng</h2>
            <ONhap nhan="Ghi chú (không bắt buộc)" nhieuDong rows={3} maxLength={500} value={ghiChu}
              loi={loi?.chiTiet?.ghiChu} placeholder="Ví dụ: giao giờ hành chính, gói quà…"
              onChange={(e) => setGhiChu(e.target.value)} />
          </section>
        </div>

        <aside className="tom-tat-don">
          <h2>Đơn hàng <small>({gio.tongSoLuong} sản phẩm)</small></h2>
          <ul className="ds-sp-nho">
            {gio.muc.map((m) => (
              <li key={m.bienTheId} className={m.tinhTrang === 'CO_THE_MUA' ? '' : 'co-van-de'}>
                <span className="sp-nho-anh">
                  {m.anh && <img src={m.anh} alt="" />}
                  <span className="sp-nho-so" aria-label={`Số lượng ${m.soLuong}`}>{m.soLuong}</span>
                </span>
                <span className="sp-nho-ten">
                  {m.tenSanPham}
                  <small>{m.dungTichMl} ml</small>
                  {m.doiTraDuoc === false && <small className="nhan-khong-doi-tra">Hàng chiết – không áp dụng đổi trả</small>}
                  {m.canhBao && <small className="loi">{m.canhBao}</small>}
                </span>
                <span className="sp-nho-tien">{dinhDangTien(m.thanhTien)}</span>
              </li>
            ))}
          </ul>

          <form className="o-ma-giam" onSubmit={apDungMa}>
            {maApDung ? (
              <p className="thong-bao thanh-cong">
                Mã <strong>{maApDung}</strong>: {xemTruoc.moTaGiam}{' '}
                <button type="button" className="nut-chu" onClick={boMa}>Bỏ mã</button>
              </p>
            ) : (
              <>
                <div className="thanh-tim">
                  <input value={maNhap} onChange={(e) => setMaNhap(e.target.value.toUpperCase())}
                    placeholder="Mã giảm giá" aria-label="Mã giảm giá" maxLength={30} />
                  <button type="submit" className="nut-phu" disabled={dangThuMa || !maNhap.trim()}>Áp dụng</button>
                </div>
                {loiMa && <small className="loi">{loiMa}</small>}
              </>
            )}
          </form>
          {/* Lát 5 nâng cấp: mã công khai đủ / gần đủ điều kiện cho đơn này */}
          <GoiYMaGiamGia tamTinh={xemTruoc.tamTinh} maDangDung={maApDung} onDung={dungMaGoiY} dangBan={dangThuMa} />

          <p className="dong-tien"><span>Tạm tính</span><span>{dinhDangTien(xemTruoc.tamTinh)}</span></p>
          <p className="dong-tien">
            <span>Phí giao hàng</span>
            <span>{xemTruoc.phiShip === 0 ? 'Miễn phí' : dinhDangTien(xemTruoc.phiShip)}</span>
          </p>
          {xemTruoc.giamGia > 0 && (
            <p className="dong-tien"><span>Giảm giá</span><span>−{dinhDangTien(xemTruoc.giamGia)}</span></p>
          )}
          <p className="dong-tien tong"><span>Tổng thanh toán</span><strong>{dinhDangTien(xemTruoc.tongTien)}</strong></p>
          {xemTruoc.mienPhiShipTu > 0 && xemTruoc.phiShip > 0 && (
            <p className="goi-y">Miễn phí giao hàng cho đơn từ {dinhDangTien(xemTruoc.mienPhiShipTu)}.</p>
          )}

          {loi && <p className="thong-bao loi">{loi.thongBao}</p>}
          <button type="button" className="nut-lon" onClick={datHang} disabled={!choDat}>
            {dangDat ? 'Đang đặt hàng…' : tenCong ? `Đặt hàng và thanh toán ${tenCong}` : 'Đặt hàng'}
          </button>
          {!diaChiId && <small className="goi-y">Vui lòng thêm địa chỉ giao hàng.</small>}
          <Link to="/gio-hang" className="tom-tat-quay-lai">← Sửa giỏ hàng</Link>
        </aside>
      </div>
    </div>
  )
}
