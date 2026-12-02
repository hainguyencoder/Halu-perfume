import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { ThungRac, TuiXach } from '../../components/BieuTuong.jsx'
import BuocMuaHang from '../../components/BuocMuaHang.jsx'
import ChonSoLuong from '../../components/ChonSoLuong.jsx'
import DuongDan from '../../components/DuongDan.jsx'
import { useAuth } from '../../store/AuthContext.jsx'
import { useGioHang } from '../../store/GioHangContext.jsx'
import { dinhDangTien } from '../../utils/sanPham.js'
import GoiYMaGiamGia from '../../components/GoiYMaGiamGia.jsx'
import KhungCho from '../../components/KhungCho.jsx'
import { useHopThoai } from '../../store/HopThoaiContext.jsx'

// Trang giỏ hàng (UC04, sơ đồ S6): sửa số lượng, xóa dòng, xem tạm tính.
// Khách vãng lai cũng dùng được (giỏ tạm trên trình duyệt); đặt hàng cần đăng nhập (trang /dat-hang).
// UI-5: tiêu đề giữa + thanh bước mua hàng, bảng sản phẩm (ảnh dọc, số lượng, thành tiền), khung tóm tắt bên phải.
export default function GioHang() {
  const { xacNhan } = useHopThoai()
  const { phien } = useAuth()
  const navigate = useNavigate()
  const { gio, dangTai, thongBaoGop, anThongBaoGop, capNhat, xoa, lamTrong } = useGioHang()
  const [dangGui, setDangGui] = useState(null) // bienTheId đang cập nhật, 'tat-ca' khi xóa hết
  const [loi, setLoi] = useState(null) // { bienTheId, thongBao }

  const lam = async (bienTheId, viec) => {
    setDangGui(bienTheId)
    setLoi(null)
    try {
      await viec()
    } catch (err) {
      setLoi({ bienTheId, thongBao: err.message })
    } finally {
      setDangGui(null)
    }
  }

  const xoaHet = async () => {
    if (await xacNhan({ tieuDe: 'Xóa hết giỏ hàng?', noiDung: 'Tất cả sản phẩm trong giỏ sẽ bị xóa.', nutDongY: 'Xóa hết', nguyHiem: true })) {
      lam('tat-ca', lamTrong)
    }
  }

  if (dangTai && !gio.muc.length) return <KhungCho kieu="dong" />

  return (
    <div className="trang-gio-hang">
      <DuongDan muc={[{ nhan: 'Giỏ hàng' }]} />
      <div className="dsp-dau"><h1>Giỏ hàng</h1></div>
      <BuocMuaHang buoc={0} />

      {thongBaoGop.length > 0 && (
        <div className="thong-bao canh-bao gh-thong-bao">
          <p>Đã gộp giỏ hàng trước khi đăng nhập vào tài khoản. Một số sản phẩm có thay đổi:</p>
          <ul>{thongBaoGop.map((tb) => <li key={tb}>{tb}</li>)}</ul>
          <button type="button" className="nut-phu" onClick={anThongBaoGop}>Đã hiểu</button>
        </div>
      )}
      {loi?.bienTheId === 'tat-ca' && <p className="thong-bao loi gh-thong-bao">{loi.thongBao}</p>}

      {gio.muc.length === 0 ? (
        <div className="trang-trong">
          <span className="trang-trong-icon"><TuiXach co={40} /></span>
          <h2>Giỏ hàng đang trống</h2>
          <p>Chọn mùi hương bạn thích rồi bấm "Thêm vào giỏ" để mua.</p>
          <div className="nhom-nut">
            <Link to="/san-pham" className="nut nut-lon">Xem sản phẩm</Link>
            <Link to="/goi-y" className="nut-phu nut-lon">Để HALU gợi ý mùi hương</Link>
          </div>
        </div>
      ) : (
        <div className="gh-luoi">
          <div className="gh-cot-trai">
            <div className="gh-dau-bang" aria-hidden="true">
              <span>Sản phẩm</span><span>Số lượng</span><span>Thành tiền</span>
            </div>
            <ul className="gh-ds">
              {gio.muc.map((m) => {
                const muaDuoc = m.tinhTrang === 'CO_THE_MUA'
                const ngungBan = m.tinhTrang === 'NGUNG_BAN'
                return (
                  <li key={m.bienTheId} className={`gh-dong ${muaDuoc ? '' : 'co-van-de'}`}>
                    <Link to={`/san-pham/${m.slug}`} className="gh-anh" tabIndex={-1} aria-hidden="true">
                      {m.anh ? <img src={m.anh} alt="" /> : <span>Chưa có ảnh</span>}
                    </Link>
                    <div className="gh-thong-tin">
                      <small className="thuong-hieu">{m.thuongHieu}</small>
                      {ngungBan ? <strong className="ten-san-pham">{m.tenSanPham}</strong>
                        : <Link to={`/san-pham/${m.slug}`} className="ten-san-pham">{m.tenSanPham}</Link>}
                      <span className="gh-phu">{m.dungTichMl} ml · SKU {m.sku}</span>
                      <span className="gia">
                        {dinhDangTien(m.donGia)}
                        {m.giaGoc && <s>{dinhDangTien(m.giaGoc)}</s>}
                      </span>
                      {m.doiTraDuoc === false && <small className="nhan-khong-doi-tra">Hàng chiết – không áp dụng đổi trả</small>}
                      {m.canhBao && <small className="loi">{m.canhBao}</small>}
                      {loi?.bienTheId === m.bienTheId && <small className="loi">{loi.thongBao}</small>}
                    </div>
                    <div className="gh-so-luong">
                      {!ngungBan && (
                        <ChonSoLuong giaTri={m.soLuong} toiDa={gio.soLuongToiDa}
                          disabled={!!dangGui}
                          onDoi={(sl) => lam(m.bienTheId, () => capNhat(m.bienTheId, sl))} />
                      )}
                    </div>
                    <strong className="gh-thanh-tien">{dinhDangTien(m.thanhTien)}</strong>
                    <button type="button" className="gh-xoa" disabled={!!dangGui} title="Xóa khỏi giỏ"
                      aria-label={`Xóa ${m.tenSanPham} ${m.dungTichMl} ml khỏi giỏ`}
                      onClick={() => lam(m.bienTheId, () => xoa(m.bienTheId))}><ThungRac co={20} /></button>
                  </li>
                )
              })}
            </ul>
            <div className="gh-duoi-bang">
              <Link to="/san-pham">← Tiếp tục mua sắm</Link>
              <button type="button" className="nut-chu gh-xoa-het" onClick={xoaHet} disabled={!!dangGui}>Xóa hết giỏ hàng</button>
            </div>
          </div>

          <aside className="tom-tat-don">
            <h2>Tóm tắt đơn hàng</h2>
            <p className="dong-tien"><span>Số sản phẩm</span><span>{gio.tongSoLuong}</span></p>
            <p className="dong-tien tong"><span>Tạm tính</span><strong>{dinhDangTien(gio.tamTinh)}</strong></p>
            <p className="goi-y">Phí giao hàng và mã giảm giá được tính ở bước đặt hàng.</p>
            {/* Lát 5 nâng cấp: báo khách có mã dùng được / mua thêm bao nhiêu thì dùng được */}
            <GoiYMaGiamGia tamTinh={gio.tamTinh} motDong />
            {!gio.coTheDatHang && (
              <p className="thong-bao canh-bao">Có sản phẩm hết hàng hoặc ngừng bán, vui lòng xóa hoặc giảm số lượng trước khi đặt hàng.</p>
            )}
            {phien ? (
              <button type="button" className="nut-lon" disabled={!gio.coTheDatHang || !!dangGui} onClick={() => navigate('/dat-hang')}>
                Tiến hành đặt hàng
              </button>
            ) : (
              <Link to="/dang-nhap" state={{ tu: '/gio-hang' }} className="nut nut-lon">Đăng nhập để đặt hàng</Link>
            )}
          </aside>
        </div>
      )}
    </div>
  )
}
