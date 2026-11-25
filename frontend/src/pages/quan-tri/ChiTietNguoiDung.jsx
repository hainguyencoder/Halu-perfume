import { useCallback, useEffect, useState } from 'react'
import { Link, useLocation, useNavigate, useParams } from 'react-router-dom'
import axiosClient from '../../api/axiosClient.js'
import { TEN_VAI_TRO } from '../../store/AuthContext.jsx'
import { dinhDangThoiGian } from '../../utils/kho.js'
import { TRANG_THAI_DON, KENH_BAN } from '../../utils/donHang.js'
import { dinhDangTien } from '../../utils/sanPham.js'
import { docLoi } from '../../utils/loi.js'
import { MAU_VAI_TRO, MOI_VAI_TRO, VIEC_CUA_VAI_TRO } from '../../utils/nguoiDung.js'

// Chi tiết một tài khoản (UC14, S13): thông tin, số liệu mua hàng, đơn gần đây; đổi vai trò, khóa / mở khóa.
// Nút nào hiện do backend trả trong `thaoTac` (tài khoản của chính mình thì không có nút).
export default function ChiTietNguoiDung() {
  const { id } = useParams()
  const navigate = useNavigate()
  const location = useLocation()
  const [ct, setCt] = useState(null)
  const [loi, setLoi] = useState(null)
  const [thongBao, setThongBao] = useState(location.state?.thongBao ?? null)
  const [vaiTroMoi, setVaiTroMoi] = useState('')
  const [hoiKhoa, setHoiKhoa] = useState(false)
  const [dangXuLy, setDangXuLy] = useState(false)

  const nhan = useCallback((data) => {
    setCt(data)
    setVaiTroMoi(data.nguoiDung.vaiTro)
  }, [])

  useEffect(() => {
    axiosClient.get(`/quan-tri/nguoi-dung/${id}`)
      .then(({ data }) => nhan(data))
      .catch((err) => setLoi(docLoi(err).thongBao))
  }, [id, nhan])

  const lam = async (viec, goi) => {
    setDangXuLy(true)
    setLoi(null)
    setThongBao(null)
    try {
      const { data } = await goi()
      nhan(data)
      setHoiKhoa(false)
      setThongBao(viec(data.nguoiDung))
    } catch (err) {
      setLoi(docLoi(err).thongBao)
    } finally {
      setDangXuLy(false)
    }
  }

  const doiVaiTro = () => lam(
    (n) => `Đã đổi vai trò của ${n.hoTen} thành ${TEN_VAI_TRO[n.vaiTro]} – có hiệu lực ngay, đã gửi email báo cho họ.`,
    () => axiosClient.put(`/quan-tri/nguoi-dung/${id}/vai-tro`, { vaiTro: vaiTroMoi }),
  )
  const khoa = () => lam(
    (n) => `Đã khóa tài khoản ${n.email}: người này đã bị đăng xuất và không đăng nhập lại được.`,
    () => axiosClient.post(`/quan-tri/nguoi-dung/${id}/khoa`),
  )
  const moKhoa = () => lam(
    (n) => `Đã mở khóa tài khoản ${n.email}.`,
    () => axiosClient.post(`/quan-tri/nguoi-dung/${id}/mo-khoa`),
  )

  if (!ct) {
    return (
      <div className="trang-quan-tri">
        <p className="duong-dan"><Link to="/quan-tri/nguoi-dung">Người dùng</Link></p>
        {loi ? <p className="thong-bao loi">{loi}</p> : <p>Đang tải…</p>}
      </div>
    )
  }

  const n = ct.nguoiDung
  const tk = ct.thongKe
  const coThe = (t) => ct.thaoTac.includes(t)

  return (
    <div className="trang-quan-tri">
      <p className="duong-dan"><Link to="/quan-tri/nguoi-dung">Người dùng</Link> › {n.hoTen}</p>
      <div className="tieu-de-trang">
        <h1>{n.hoTen}{n.laToi && <small className="goi-y"> (bạn)</small>}</h1>
        <div>
          <span className={`nhan ${MAU_VAI_TRO[n.vaiTro]}`}>{TEN_VAI_TRO[n.vaiTro]}</span>
          {n.dangHoatDong ? <span className="nhan xanh">Hoạt động</span> : <span className="nhan do">Bị khóa</span>}
        </div>
      </div>
      {thongBao && <p className="thong-bao thanh-cong">{thongBao}</p>}
      {loi && <p className="thong-bao loi">{loi}</p>}

      <section className="khung">
        <h2>Thông tin</h2>
        <dl className="thong-tin-ck">
          <dt>Email</dt><dd>{n.email}</dd>
          <dt>Số điện thoại</dt><dd>{n.soDienThoai || '—'}</dd>
          <dt>Ngày tạo</dt><dd>{dinhDangThoiGian(n.ngayTao)}</dd>
          <dt>Sổ địa chỉ</dt><dd>{tk.soDiaChi} địa chỉ</dd>
          <dt>Đánh giá đã viết</dt><dd>{tk.soDanhGia}</dd>
        </dl>
      </section>

      <section className="khung">
        <h2>Mua hàng</h2>
        <div className="the-so-lieu">
          <div><strong>{tk.soDon}</strong><span>Đơn đã đặt</span></div>
          <div><strong>{tk.soDonDaNhan}</strong><span>Đơn đã nhận hàng</span></div>
          <div className={tk.soDonDangXuLy > 0 ? 'canh-bao' : ''}><strong>{tk.soDonDangXuLy}</strong><span>Đơn đang xử lý</span></div>
          <div><strong>{tk.soDonHuy}</strong><span>Đơn đã hủy</span></div>
          <div><strong>{dinhDangTien(tk.tongDaTra)}</strong><span>Tiền đã trả cửa hàng (trừ tiền hoàn)</span></div>
        </div>
        {tk.lanDatGanNhat && <p className="goi-y">Lần đặt gần nhất: {dinhDangThoiGian(tk.lanDatGanNhat)}</p>}
        {ct.donGanDay.length > 0 && (
          <div className="bang-cuon">
            <table className="bang">
              <thead><tr><th>Mã đơn</th><th>Ngày đặt</th><th>Kênh</th><th>Trạng thái</th><th className="so">Tổng tiền</th></tr></thead>
              <tbody>
                {ct.donGanDay.map((d) => (
                  <tr key={d.id} className="dong-bam" onClick={() => navigate(`/quan-tri/don-hang/${d.id}`)}>
                    <td><Link to={`/quan-tri/don-hang/${d.id}`}>{d.maDon}</Link></td>
                    <td>{dinhDangThoiGian(d.ngayDat)}</td>
                    <td>{KENH_BAN[d.kenh]}</td>
                    <td><span className={`nhan ${TRANG_THAI_DON[d.trangThai].mau}`}>{TRANG_THAI_DON[d.trangThai].ten}</span></td>
                    <td className="so">{dinhDangTien(d.tongTien)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>

      <section className="khung">
        <h2>Phân quyền</h2>
        {ct.luuY.map((l) => <p key={l} className="goi-y">{l}</p>)}
        {coThe('DOI_VAI_TRO') && (
          <div className="form-thao-tac">
            <label className="o-nhap">
              <span>Vai trò</span>
              <select value={vaiTroMoi} onChange={(e) => setVaiTroMoi(e.target.value)}>
                {MOI_VAI_TRO.map((v) => <option key={v} value={v}>{TEN_VAI_TRO[v]}</option>)}
              </select>
            </label>
            <p className="goi-y">{VIEC_CUA_VAI_TRO[vaiTroMoi]}</p>
            <div className="nhom-nut">
              <button type="button" disabled={dangXuLy || vaiTroMoi === n.vaiTro} onClick={doiVaiTro}>Lưu vai trò</button>
            </div>
          </div>
        )}
        {coThe('KHOA') && (
          hoiKhoa ? (
            <div className="form-thao-tac">
              <p>Khóa tài khoản <strong>{n.email}</strong>? Người này bị đăng xuất ngay và không đăng nhập được cho tới khi mở khóa.</p>
              <div className="nhom-nut">
                <button type="button" className="nut-nguy-hiem-dac" disabled={dangXuLy} onClick={khoa}>Khóa tài khoản</button>
                <button type="button" className="nut-phu" onClick={() => setHoiKhoa(false)}>Thôi</button>
              </div>
            </div>
          ) : (
            <div className="nhom-nut">
              <button type="button" className="nut-phu nut-nguy-hiem" onClick={() => setHoiKhoa(true)}>Khóa tài khoản…</button>
            </div>
          )
        )}
        {coThe('MO_KHOA') && (
          <div className="nhom-nut">
            <button type="button" disabled={dangXuLy} onClick={moKhoa}>Mở khóa tài khoản</button>
          </div>
        )}
      </section>
    </div>
  )
}
