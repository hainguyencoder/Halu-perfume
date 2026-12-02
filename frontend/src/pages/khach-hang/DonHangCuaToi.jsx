import { useEffect, useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import axiosClient from '../../api/axiosClient.js'
import { GoiHang } from '../../components/BieuTuong.jsx'
import KhungTaiKhoan from '../../components/KhungTaiKhoan.jsx'
import PhanTrang from '../../components/PhanTrang.jsx'
import { dinhDangThoiGian } from '../../utils/kho.js'
import { NHOM_DON_KHACH, PHUONG_THUC, TRANG_THAI_DON, TRANG_THAI_TT, TRANG_THAI_VD } from '../../utils/donHang.js'
import { docLoi } from '../../utils/loi.js'
import { dinhDangTien } from '../../utils/sanPham.js'
import KhungCho from '../../components/KhungCho.jsx'
import { useHopThoai } from '../../store/HopThoaiContext.jsx'

// "Đơn hàng của tôi" (UC05, sơ đồ S9): thẻ theo nhóm trạng thái, mỗi đơn một thẻ; bấm vào để xem chi tiết / hủy.
// Nhóm đang xem nằm trên URL (?nhom=DANG_GIAO).
export default function DonHangCuaToi() {
  const { xacNhan } = useHopThoai()
  const [params, setParams] = useSearchParams()
  const nhom = params.get('nhom') || ''
  const trang = Number(params.get('trang')) || 0
  const [ketQua, setKetQua] = useState(null)
  const [dem, setDem] = useState(null)
  const [loi, setLoi] = useState(null)
  const [thongBao, setThongBao] = useState(null)
  const [lanTai, setLanTai] = useState(0)
  const [dangNhan, setDangNhan] = useState(null)

  useEffect(() => {
    const p = { trang, kichThuoc: 10 }
    if (nhom) p.nhom = nhom
    axiosClient.get('/don-hang', { params: p })
      .then(({ data }) => { setKetQua(data); setLoi(null) })
      .catch((err) => setLoi(docLoi(err).thongBao))
    axiosClient.get('/don-hang/dem').then(({ data }) => setDem(data)).catch(() => {})
  }, [nhom, trang, lanTai])

  // Khách bấm "Đã nhận được hàng" ngay trên thẻ đơn: hỏi lại, gửi, tải lại danh sách + số đếm
  const daNhanHang = async (maDon) => {
    if (!(await xacNhan({ tieuDe: 'Xác nhận đã nhận hàng?', noiDung: 'Bạn đã nhận đủ hàng, đúng sản phẩm? Sau khi xác nhận, đơn chuyển sang "Đã nhận hàng" và bắt đầu tính 7 ngày đổi trả.', nutDongY: 'Đã nhận hàng', nutHuy: 'Chưa' }))) return
    setDangNhan(maDon)
    setThongBao(null)
    try {
      await axiosClient.post(`/don-hang/${maDon}/da-nhan-hang`)
      setLoi(null)
      setThongBao(`Đã ghi nhận bạn nhận được đơn ${maDon}. Cảm ơn bạn!`)
    } catch (err) {
      setLoi(docLoi(err).thongBao)
    } finally {
      setDangNhan(null)
      setLanTai((n) => n + 1)
    }
  }

  const chon = (ma) => setParams(ma ? { nhom: ma } : {})
  const tong = dem ? Object.values(dem).reduce((a, b) => a + b, 0) : null

  return (
    <KhungTaiKhoan tieuDe="Đơn hàng của tôi">
      {loi && <p className="thong-bao loi">{loi}</p>}
      {thongBao && <p className="thong-bao thanh-cong">{thongBao}</p>}

      <div className="tk-tab" role="tablist" aria-label="Lọc đơn theo trạng thái">
        <button type="button" role="tab" aria-selected={!nhom} onClick={() => chon('')}>
          Tất cả{tong !== null && <span>{tong}</span>}
        </button>
        {NHOM_DON_KHACH.map((n) => (
          <button key={n.ma} type="button" role="tab" aria-selected={nhom === n.ma} onClick={() => chon(n.ma)}>
            {n.ten}{dem && <span>{dem[n.ma]}</span>}
          </button>
        ))}
      </div>

      {!ketQua ? <KhungCho kieu="dong" /> : ketQua.noiDung.length === 0 ? (
        <div className="trang-trong">
          <span className="trang-trong-icon"><GoiHang co={40} /></span>
          <h2>{nhom ? 'Không có đơn nào ở mục này' : 'Bạn chưa có đơn hàng nào'}</h2>
          <Link to="/san-pham" className="nut nut-lon">Mua sắm ngay</Link>
        </div>
      ) : (
        <>
          <ul className="don-ds">
            {ketQua.noiDung.map((d) => <TheDon key={d.maDon} d={d} dangNhan={dangNhan === d.maDon} onDaNhan={daNhanHang} />)}
          </ul>
          <PhanTrang trang={ketQua.trang} tongTrang={ketQua.tongTrang}
            doiTrang={(t) => setParams({ ...(nhom ? { nhom } : {}), ...(t ? { trang: String(t) } : {}) })} />
        </>
      )}
    </KhungTaiKhoan>
  )
}

function TheDon({ d, dangNhan, onDaNhan }) {
  const ttDon = TRANG_THAI_DON[d.trangThai]
  const ttTien = TRANG_THAI_TT[d.trangThaiTT]
  const ttVd = d.trangThaiVD ? TRANG_THAI_VD[d.trangThaiVD] : null
  return (
    <li className="don-the">
      <div className="don-the-dau">
        <span>
          <Link to={`/don-hang/${d.maDon}`} className="don-ma">Đơn {d.maDon}</Link>
          <small>Đặt lúc {dinhDangThoiGian(d.ngayDat)}</small>
        </span>
        <span className="don-nhan">
          <span className={`nhan ${ttDon.mau}`}>{ttDon.ten}</span>
          {d.trangThai !== 'DA_HUY' && <span className={`nhan ${ttTien.mau}`}>{ttTien.ten}</span>}
        </span>
      </div>

      <ul className="ds-sp-nho">
        {d.muc.map((m, i) => (
          <li key={i}>
            <span className="sp-nho-anh">{m.anh && <img src={m.anh} alt="" />}</span>
            <span className="sp-nho-ten">{m.tenSanPham}<small>{m.dungTichMl} ml × {m.soLuong}</small></span>
          </li>
        ))}
        {d.soDongKhac > 0 && <li className="sp-nho-them">và {d.soDongKhac} sản phẩm khác</li>}
      </ul>

      {d.choChuyenKhoan && (
        <p className="thong-bao canh-bao">Đang chờ bạn chuyển khoản{d.hanThanhToan ? ` (hạn ${dinhDangThoiGian(d.hanThanhToan)})` : ''}.</p>
      )}
      {d.maVanDon && (
        <p className="goi-y">{d.donVi} · mã vận đơn <strong>{d.maVanDon}</strong> {ttVd && <span className={`nhan ${ttVd.mau}`}>{ttVd.ten}</span>}</p>
      )}

      <div className="don-the-chan">
        <span className="goi-y">{d.soSanPham} sản phẩm · {PHUONG_THUC[d.phuongThuc]?.ten}</span>
        <span className="don-tong">Tổng: <strong>{dinhDangTien(d.tongTien)}</strong></span>
        <span className="nhom-nut">
          {d.coTheHuy && <Link to={`/don-hang/${d.maDon}`} state={{ moHuy: true }} className="nut-phu nut-nguy-hiem">Hủy đơn</Link>}
          {d.coTheXacNhanNhan && (
            <button type="button" className="nut" disabled={dangNhan} onClick={() => onDaNhan(d.maDon)}>
              {dangNhan ? 'Đang gửi…' : 'Đã nhận được hàng'}
            </button>
          )}
          <Link to={`/don-hang/${d.maDon}`} className={d.choChuyenKhoan ? 'nut' : 'nut-phu'}>
            {d.choChuyenKhoan ? 'Thanh toán' : 'Xem chi tiết'}
          </Link>
        </span>
      </div>
    </li>
  )
}
