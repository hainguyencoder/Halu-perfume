import { useEffect, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import axiosClient from '../../api/axiosClient.js'
import { TEN_VAI_TRO, useAuth } from '../../store/AuthContext.jsx'
import { dinhDangTien } from '../../utils/sanPham.js'
import { docLoi } from '../../utils/loi.js'

// Trang đầu của quản trị: số đơn cần xử lý (mọi nhân viên, lát 6) và cảnh báo sắp hết hàng
// (chủ cửa hàng, NV kho – sơ đồ hoạt động 2.5); tiền chờ đối soát (chủ cửa hàng, NV bán hàng – lát 7);
// cấu hình email Gmail + gửi thử (chủ cửa hàng – lát 8); đổi trả cần xử lý (mọi nhân viên – lát 9);
// đánh giá thấp chưa trả lời (chủ cửa hàng – lát 10); doanh thu 30 ngày (chủ cửa hàng – lát 11).
export default function TongQuan() {
  const { phien } = useAuth()
  const navigate = useNavigate()
  const xemKho = ['CHU_CUA_HANG', 'NV_KHO'].includes(phien.vaiTro)
  const [kho, setKho] = useState(null)
  const [dem, setDem] = useState(null)
  const xemDoiSoat = ['CHU_CUA_HANG', 'NV_BAN_HANG'].includes(phien.vaiTro)
  const [doiSoat, setDoiSoat] = useState(null)
  const laChu = phien.vaiTro === 'CHU_CUA_HANG'
  const [email, setEmail] = useState(null)
  const [kqEmail, setKqEmail] = useState(null)
  const [dangGuiThu, setDangGuiThu] = useState(false)
  const [doiTra, setDoiTra] = useState(null)
  const [danhGia, setDanhGia] = useState(null)
  const [baoCao, setBaoCao] = useState(null)

  useEffect(() => {
    axiosClient.get('/quan-tri/don-hang/dem').then(({ data }) => setDem(data)).catch(() => {})
    axiosClient.get('/quan-tri/doi-tra/dem').then(({ data }) => setDoiTra(data)).catch(() => {})
    if (laChu) axiosClient.get('/quan-tri/email').then(({ data }) => setEmail(data)).catch(() => {})
    if (laChu) axiosClient.get('/quan-tri/danh-gia/dem').then(({ data }) => setDanhGia(data)).catch(() => {})
    if (laChu) axiosClient.get('/quan-tri/bao-cao').then(({ data }) => setBaoCao(data)).catch(() => {})
    if (xemDoiSoat) axiosClient.get('/quan-tri/doi-soat/tong-quan').then(({ data }) => setDoiSoat(data)).catch(() => {})
    if (!xemKho) return
    axiosClient.get('/quan-tri/kho/tong-quan').then(({ data }) => setKho(data)).catch(() => {})
  }, [xemKho, xemDoiSoat, laChu])

  const guiEmailThu = async () => {
    setDangGuiThu(true)
    setKqEmail(null)
    try {
      const { data } = await axiosClient.post('/quan-tri/email/thu')
      setKqEmail({ thanhCong: data.thongBao })
    } catch (err) {
      setKqEmail({ loi: docLoi(err).thongBao })
    } finally {
      setDangGuiThu(false)
    }
  }

  // Việc của từng vai trò: NV bán hàng xác nhận đơn, NV kho đóng gói / bàn giao / theo dõi giao
  const theDon = [
    { trangThai: 'CHO_XAC_NHAN', ten: 'Chờ xác nhận', viec: 'NV bán hàng xác nhận', canhBao: true },
    { trangThai: 'DA_XAC_NHAN', ten: 'Chờ đóng gói', viec: 'Kho bắt đầu đóng gói', canhBao: true },
    { trangThai: 'DANG_DONG_GOI', ten: 'Đang đóng gói', viec: 'Nhập vận đơn, bàn giao' },
    { trangThai: 'DANG_GIAO', ten: 'Đang giao', viec: 'Cập nhật kết quả giao' },
  ]

  return (
    <div className="trang-quan-tri">
      <div className="tq-dau">
        <h1>Xin chào, {phien.hoTen}</h1>
        <p>{TEN_VAI_TRO[phien.vaiTro]} · Bấm vào ô số để mở danh sách tương ứng.</p>
      </div>
      {baoCao && (
        <section className="khung">
          <h2>30 ngày gần nhất</h2>
          <div className="the-so-lieu">
            <button type="button" onClick={() => navigate('/quan-tri/bao-cao')}>
              <strong>{dinhDangTien(baoCao.tien.doanhThu)}</strong>
              <span>Doanh thu thực (tiền đã về − đã hoàn)</span>
            </button>
            <button type="button" onClick={() => navigate('/quan-tri/bao-cao')}>
              <strong>{baoCao.donHang.soDonDat}</strong>
              <span>Đơn đặt · {baoCao.donHang.soDonHuy} đã hủy</span>
            </button>
            <button type="button" onClick={() => navigate('/quan-tri/nguoi-dung')}>
              <strong>{baoCao.khachHang.khachMoi}</strong>
              <span>Khách mới đăng ký</span>
            </button>
          </div>
        </section>
      )}
      {dem && (
        <section className="khung">
          <h2>Đơn cần xử lý</h2>
          <div className="the-so-lieu">
            {theDon.map((t) => (
              <button key={t.trangThai} type="button" className={t.canhBao && dem[t.trangThai] > 0 ? 'canh-bao' : ''}
                onClick={() => navigate(`/quan-tri/don-hang?trangThai=${t.trangThai}&sapXep=CU_NHAT`)}>
                <strong>{dem[t.trangThai]}</strong>
                <span>{t.ten} · {t.viec}</span>
              </button>
            ))}
          </div>
        </section>
      )}
      <div className="tq-luoi">
        {doiTra && (
          <section className="khung">
            <h2>Đổi trả cần xử lý</h2>
            <div className="the-so-lieu">
              {[
                { buoc: 'CHO_DUYET', ten: 'Chờ duyệt · NV bán hàng' },
                { buoc: 'CHO_KIEM_TRA', ten: 'Chờ hàng về · kho kiểm tra' },
                { buoc: 'CHO_HOAN_TAT', ten: 'Chờ hoàn tiền / đơn đổi · NV bán hàng' },
              ].map((t) => (
                <button key={t.buoc} type="button" className={doiTra[t.buoc] > 0 ? 'canh-bao' : ''}
                  onClick={() => navigate(`/quan-tri/doi-tra?buoc=${t.buoc}`)}>
                  <strong>{doiTra[t.buoc]}</strong>
                  <span>{t.ten}</span>
                </button>
              ))}
            </div>
          </section>
        )}
        {danhGia && (
          <section className="khung">
            <h2>Đánh giá sản phẩm</h2>
            <div className="the-so-lieu">
              <button type="button" className={danhGia.CAN_TRA_LOI > 0 ? 'canh-bao' : ''} onClick={() => navigate('/quan-tri/danh-gia?loc=CAN_TRA_LOI')}>
                <strong>{danhGia.CAN_TRA_LOI}</strong>
                <span>Đánh giá ≤ 3 sao chưa trả lời</span>
              </button>
              <button type="button" onClick={() => navigate('/quan-tri/danh-gia?loc=DANG_HIEN')}>
                <strong>{danhGia.DANG_HIEN}</strong>
                <span>Đang hiện ở trang sản phẩm</span>
              </button>
            </div>
          </section>
        )}
        {doiSoat && (
          <section className="khung">
            <h2>Chờ đối soát</h2>
            <div className="the-so-lieu">
              <button type="button" className={doiSoat.soChuyenKhoan > 0 ? 'canh-bao' : ''} onClick={() => navigate('/quan-tri/doi-soat')}>
                <strong>{doiSoat.soChuyenKhoan}</strong>
                <span>Chuyển khoản chờ xác nhận · {dinhDangTien(doiSoat.tienChuyenKhoan)}</span>
              </button>
              <button type="button" className={doiSoat.soCod > 0 ? 'canh-bao' : ''} onClick={() => navigate('/quan-tri/doi-soat?loai=COD')}>
                <strong>{doiSoat.soCod}</strong>
                <span>COD / tiền két chờ đối soát · {dinhDangTien(doiSoat.tienCod)}</span>
              </button>
            </div>
          </section>
        )}
        {kho && (
          <section className="khung">
            <h2>Tồn kho</h2>
            {kho.soSapHet === 0 ? (
              <p className="thong-bao thanh-cong">
                Tất cả {kho.soBienTheDangBan} biến thể đang bán đều còn trên {kho.nguongCanhBao} chai.
              </p>
            ) : (
              <p className="thong-bao canh-bao">
                ⚠ {kho.soSapHet} biến thể đang bán cần nhập thêm (còn ≤ {kho.nguongCanhBao} chai bán được)
                {kho.soHetHang > 0 && <>, trong đó <strong>{kho.soHetHang} đã hết hàng</strong></>}.{' '}
                <Link to="/quan-tri/kho?tinhTrang=SAP_HET&sapXep=CON_LAI_TANG">Xem danh sách</Link>
              </p>
            )}
          </section>
        )}
        {email && (
          <section className="khung">
            <h2>Email gửi khách</h2>
            {email.daCauHinh ? (
              <p>Gửi từ <strong>{email.diaChiGui}</strong>: link quên mật khẩu, xác nhận đơn, báo đơn được xác nhận /
                đang giao / đã giao / bị hủy.</p>
            ) : (
              <p className="thong-bao canh-bao">
                Chưa cấu hình Gmail: khách sẽ không nhận được email. Điền <code>spring.mail.username</code> và
                mật khẩu ứng dụng <code>spring.mail.password</code> trong <code>application-local.properties</code> rồi chạy lại backend.
              </p>
            )}
            {kqEmail?.thanhCong && <p className="thong-bao thanh-cong">{kqEmail.thanhCong}</p>}
            {kqEmail?.loi && <p className="thong-bao loi">{kqEmail.loi}</p>}
            <button type="button" className="nut-phu" disabled={dangGuiThu || !email.daCauHinh} onClick={guiEmailThu}>
              {dangGuiThu ? 'Đang gửi…' : 'Gửi email thử cho tôi'}
            </button>
          </section>
        )}
      </div>
    </div>
  )
}
