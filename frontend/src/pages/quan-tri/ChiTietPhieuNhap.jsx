import { useEffect, useState } from 'react'
import { Link, useLocation, useParams } from 'react-router-dom'
import axiosClient from '../../api/axiosClient.js'
import { dinhDangNgay } from '../../utils/donHang.js'
import { dinhDangThoiGian } from '../../utils/kho.js'
import { docLoi } from '../../utils/loi.js'

// Chi tiết phiếu nhập (S19c): xem và in. Phiếu đã lập không sửa / xóa; nhập sai thì điều chỉnh bằng kiểm kê.
export default function ChiTietPhieuNhap() {
  const { maPhieu } = useParams()
  const { state } = useLocation()
  const [p, setP] = useState(null)
  const [loi, setLoi] = useState(null)

  useEffect(() => {
    axiosClient.get(`/quan-tri/kho/phieu-nhap/${encodeURIComponent(maPhieu)}`)
      .then(({ data }) => setP(data))
      .catch((err) => setLoi(docLoi(err).thongBao))
  }, [maPhieu])

  const soSanPham = p ? new Set(p.dong.map((d) => d.sanPhamId)).size : 0

  return (
    <div className="trang-quan-tri">
      <p className="duong-dan">
        <Link to="/quan-tri/kho">Tồn kho</Link> › <Link to="/quan-tri/kho/phieu-nhap">Phiếu nhập</Link> › {maPhieu}
      </p>
      {state?.thongBao && <p className="thong-bao thanh-cong">{state.thongBao}</p>}
      {loi && <p className="thong-bao loi">{loi}</p>}
      {!p ? (!loi && <p>Đang tải…</p>) : (
        <>
          <div className="tieu-de-trang">
            <h1>Phiếu nhập {p.maPhieu}</h1>
            <div className="nhom-nut">
              <button type="button" onClick={() => window.print()}>In phiếu</button>
              <Link to={`/quan-tri/kho/lich-su?maPhieu=${p.maPhieu}`} className="nut-phu">Xem trong lịch sử kho</Link>
              <Link to="/quan-tri/kho/phieu-nhap/moi" className="nut-phu">Lập phiếu mới</Link>
            </div>
          </div>

          <section className="khung">
            <dl className="thong-tin-phieu">
              <dt>Nhà cung cấp</dt><dd><strong>{p.nhaCungCap}</strong></dd>
              <dt>Chứng từ</dt>
              <dd>{p.soChungTu ? <>Số <strong>{p.soChungTu}</strong>{p.ngayChungTu && <> ngày {dinhDangNgay(p.ngayChungTu)}</>}</> : 'Không có chứng từ'}</dd>
              <dt>Ngày nhập</dt><dd>{dinhDangThoiGian(p.thoiGian)}</dd>
              <dt>Người lập</dt><dd>{p.nguoiLap}</dd>
              {p.ghiChu && <><dt>Ghi chú</dt><dd>{p.ghiChu}</dd></>}
            </dl>
          </section>

          <div className="bang-cuon">
            <table className="bang">
              <thead>
                <tr>
                  <th>STT</th><th>Sản phẩm</th><th>SKU</th>
                  <th className="so">Số lượng nhập</th><th className="so">Tồn sau khi nhập</th>
                </tr>
              </thead>
              <tbody>
                {p.dong.map((d, i) => (
                  <tr key={d.bienTheId}>
                    <td>{i + 1}</td>
                    <td>
                      <Link to={`/quan-tri/kho/lich-su?bienTheId=${d.bienTheId}`}>{d.tenSanPham} <strong>{d.dungTichMl}ml</strong></Link>
                      <small className="goi-y">{d.thuongHieu}</small>
                    </td>
                    <td><code>{d.sku}</code></td>
                    <td className="so tang">+{d.soLuong}</td>
                    <td className="so">{d.tonSau}</td>
                  </tr>
                ))}
              </tbody>
              <tfoot>
                <tr>
                  <th colSpan={3}>Tổng: {p.soDong} dòng · {soSanPham} sản phẩm</th>
                  <th className="so">{p.tongSoLuong}</th><th></th>
                </tr>
              </tfoot>
            </table>
          </div>
          <p className="goi-y">Phiếu đã lập không sửa được. Nhập sai thì điều chỉnh bằng phiếu kiểm kê ở trang Tồn kho, ghi lý do "sửa phiếu {p.maPhieu}".</p>

          <PhieuIn p={p} />
        </>
      )}
    </div>
  )
}

// Bản in (dáng mẫu 01-VT, bỏ cột tiền). Chỉ hiện khi in.
function PhieuIn({ p }) {
  const ngay = new Date(p.thoiGian)
  return (
    <div className="phieu-in phieu-nhap-in">
      <p>HALU Perfume</p>
      <h2>PHIẾU NHẬP KHO</h2>
      <p className="giua">
        Ngày {String(ngay.getDate()).padStart(2, '0')} tháng {String(ngay.getMonth() + 1).padStart(2, '0')} năm {ngay.getFullYear()}
        {' '}· Số: <strong>{p.maPhieu}</strong>
      </p>
      <p>Nhà cung cấp (người giao hàng): <strong>{p.nhaCungCap}</strong></p>
      <p>
        Theo chứng từ số: {p.soChungTu || '……………'} ngày {p.ngayChungTu ? dinhDangNgay(p.ngayChungTu) : '……………'}
      </p>
      {p.ghiChu && <p>Ghi chú: {p.ghiChu}</p>}
      <table>
        <thead>
          <tr><th>STT</th><th>Tên hàng</th><th>Mã (SKU)</th><th>Dung tích</th><th>Đơn vị</th><th>Số lượng thực nhập</th></tr>
        </thead>
        <tbody>
          {p.dong.map((d, i) => (
            <tr key={d.bienTheId}>
              <td>{i + 1}</td><td>{d.tenSanPham} – {d.thuongHieu}</td><td>{d.sku}</td><td>{d.dungTichMl} ml</td>
              <td>chai</td><td>{d.soLuong}</td>
            </tr>
          ))}
          <tr><td colSpan={5}><strong>Cộng</strong></td><td><strong>{p.tongSoLuong}</strong></td></tr>
        </tbody>
      </table>
      <div className="ky-ten">
        <div><strong>Người lập phiếu</strong><small>(Ký, họ tên)</small><span>{p.nguoiLap.replace(/\s*\(.*\)$/, '')}</span></div>
        <div><strong>Người giao hàng</strong><small>(Ký, họ tên)</small></div>
        <div><strong>Thủ kho</strong><small>(Ký, họ tên)</small></div>
      </div>
    </div>
  )
}
