import { useCallback, useEffect, useRef, useState } from 'react'
import { Link, useLocation } from 'react-router-dom'
import axiosClient from '../api/axiosClient.js'
import { useAuth } from '../store/AuthContext.jsx'
import { ChonSao, SoSao } from './SoSao.jsx'
import { dinhDangNgay } from '../utils/donHang.js'
import { TINH_TRANG_DANH_GIA, tenLyDoAn } from '../utils/noiDung.js'
import { docLoi } from '../utils/loi.js'
import KhungCho from './KhungCho.jsx'
import { useHopThoai } from '../store/HopThoaiContext.jsx'

const ngay = (s) => dinhDangNgay(s?.slice(0, 10))
const SO_MOI_LAN = 5

// Khung đánh giá ở trang chi tiết sản phẩm (S11; bố cục "Reviews" của Figma ở UI-3): thanh % theo từng mức sao
// (bấm để lọc), điểm "x trên 5", nút viết đánh giá, danh sách đang hiện (kèm câu trả lời của cửa hàng) + "Xem thêm".
// Viết / sửa đánh giá chỉ cho khách đã mua và đã nhận hàng; gửi xong hiện ngay (cửa hàng chỉ ẩn khi vi phạm, có lý do).
export default function KhungDanhGia({ sanPham, onDoiDiem }) {
  const { phien } = useAuth()
  const location = useLocation()
  const [tongHop, setTongHop] = useState(null) // { diemTrungBinh, soDanhGia, theoSao }
  const [ds, setDs] = useState([])
  const [trang, setTrang] = useState({ so: 0, tong: 0 })
  const [dangTai, setDangTai] = useState(false)
  const [soSao, setSoSao] = useState(null)
  const [cuaToi, setCuaToi] = useState(null) // DieuKienDanhGiaResponse
  const [moForm, setMoForm] = useState(location.hash === '#danh-gia')
  const [daXoa, setDaXoa] = useState(false)
  const lanTai = useRef(0)

  // trangSo = 0: tải lại từ đầu (đổi bộ lọc, vừa gửi / xóa đánh giá); > 0: nối thêm vào danh sách
  const tai = useCallback((trangSo) => {
    const lan = ++lanTai.current
    setDangTai(true)
    axiosClient.get(`/san-pham/${encodeURIComponent(sanPham.slug)}/danh-gia`,
      { params: { soSao: soSao || undefined, trang: trangSo, kichThuoc: SO_MOI_LAN } })
      .then(({ data }) => {
        if (lan !== lanTai.current) return
        setTongHop({ diemTrungBinh: data.diemTrungBinh, soDanhGia: data.soDanhGia, theoSao: data.theoSao || {}, soDaAn: data.soDaAn || 0 })
        setDs((cu) => (trangSo === 0 ? data.danhSach.noiDung : [...cu, ...data.danhSach.noiDung]))
        setTrang({ so: data.danhSach.trang, tong: data.danhSach.tongTrang })
      })
      .catch(() => {
        if (lan !== lanTai.current) return
        setTongHop((cu) => cu || { diemTrungBinh: null, soDanhGia: 0, theoSao: {} })
        if (trangSo === 0) setDs([])
      })
      .finally(() => { if (lan === lanTai.current) setDangTai(false) })
  }, [sanPham.slug, soSao])

  const taiCuaToi = useCallback(() => {
    if (!phien) { setCuaToi(null); return }
    axiosClient.get(`/danh-gia/san-pham/${sanPham.id}`)
      .then(({ data }) => setCuaToi(data))
      .catch(() => setCuaToi(null))
  }, [phien, sanPham.id])

  useEffect(() => { tai(0) }, [tai])
  useEffect(() => { taiCuaToi() }, [taiCuaToi])

  const locSao = (s) => setSoSao(soSao === s ? null : s)

  // daXoa: khách vừa xóa đánh giá của mình → đóng form, báo ở khung (form con biến mất)
  const sauKhiDoi = (daXoa) => {
    if (daXoa) setMoForm(false)
    setDaXoa(Boolean(daXoa))
    taiCuaToi()
    tai(0)
    onDoiDiem?.()
  }

  const tong = tongHop?.soDanhGia || 0
  const daGui = cuaToi?.danhGia
  const duocViet = cuaToi?.duocDanhGia && !daGui

  return (
    <section className="tc-muc khung-danh-gia" id="danh-gia" aria-labelledby="dg-tieu-de">
      <h2 id="dg-tieu-de" className="tc-tieu-de">Đánh giá</h2>
      {!tongHop ? <KhungCho kieu="chu" soLuong={3} /> : (
        <div className="tong-danh-gia">
          <ul className="thanh-sao" aria-label="Lọc theo số sao">
            {[5, 4, 3, 2, 1].map((s) => {
              const n = tongHop.theoSao?.[s] || 0
              const phanTram = tong ? Math.round((n / tong) * 100) : 0
              return (
                <li key={s}>
                  <button type="button" className={soSao === s ? 'dang-chon' : ''} disabled={n === 0 && soSao !== s}
                    onClick={() => locSao(s)} aria-pressed={soSao === s} title={`${n} đánh giá ${s} sao – bấm để chỉ xem mức này`}>
                    <span>{s} sao</span>
                    <span className="thanh"><span style={{ width: `${phanTram}%` }} /></span>
                    <span>{phanTram}%</span>
                  </button>
                </li>
              )
            })}
          </ul>
          <div className="diem-lon">
            <SoSao diem={tongHop.diemTrungBinh} />
            <strong>{tong > 0 ? `${tongHop.diemTrungBinh} trên 5` : 'Chưa có đánh giá'}</strong>
            <span className="goi-y">Chỉ khách đã mua và nhận hàng mới được đánh giá</span>
            <span className="dg-hanh-dong">
              <span>{tong} đánh giá</span>
              {!phien && (
                <Link to="/dang-nhap" state={{ tu: `${location.pathname}#danh-gia` }} className="dg-viet">+ Viết đánh giá</Link>
              )}
              {duocViet && !moForm && (
                <button type="button" className="nut-chu dg-viet" onClick={() => { setMoForm(true); setDaXoa(false) }}>+ Viết đánh giá</button>
              )}
            </span>
          </div>
        </div>
      )}

      {daXoa && !daGui && <p className="thong-bao thanh-cong dg-ly-do">Đã xóa đánh giá của bạn.</p>}
      {phien && cuaToi && !cuaToi.duocDanhGia && !daGui && <p className="goi-y dg-ly-do">{cuaToi.lyDo}.</p>}
      {(daGui || (duocViet && moForm)) && (
        <div className="dg-cua-toi">
          <FormDanhGia sanPhamId={sanPham.id} dieuKien={cuaToi} onXong={sauKhiDoi} onHuy={() => setMoForm(false)} />
        </div>
      )}

      {soSao && (
        <p className="goi-y dg-dang-loc">
          Đang xem đánh giá {soSao} sao · <button type="button" className="nut-chu" onClick={() => locSao(soSao)}>Xem tất cả</button>
        </p>
      )}
      {tongHop && ds.length === 0 && !dangTai && tong > 0 && <p className="tc-trong">Không có đánh giá {soSao} sao.</p>}
      <ul className="ds-danh-gia">
        {ds.map((d) => (
          <li key={d.id}>
            <span className="dg-anh" aria-hidden="true">{(d.hoTen || '?').trim().charAt(0).toUpperCase()}</span>
            <div className="dg-than">
              <SoSao diem={d.soSao} />
              <p>{d.noiDung}</p>
              <div className="dg-nguoi">
                <strong>{d.hoTen}</strong>
                <span>{ngay(d.ngayTao)}{d.ngaySua && ' · đã sửa'}</span>
                <span className="nhan xanh">✓ Đã mua hàng</span>
              </div>
              {d.traLoi && <TraLoiCuaHang traLoi={d.traLoi} ngayTraLoi={d.ngayTraLoi} />}
            </div>
          </li>
        ))}
      </ul>
      {tongHop?.soDaAn > 0 && (
        <p className="goi-y dg-da-an">
          {tongHop.soDaAn} đánh giá đã bị ẩn do vi phạm quy định nội dung (xúc phạm, lộ thông tin cá nhân, quảng cáo / spam,
          không liên quan đến sản phẩm). HALU không ẩn đánh giá chỉ vì chê sản phẩm.
        </p>
      )}
      {trang.so + 1 < trang.tong && (
        <button type="button" className="nut-phu nut-lon dg-xem-them" disabled={dangTai} onClick={() => tai(trang.so + 1)}>
          {dangTai ? 'Đang tải…' : 'Xem thêm đánh giá'}
        </button>
      )}
    </section>
  )
}

// Câu trả lời công khai của cửa hàng dưới một đánh giá (không lộ tên nhân viên)
function TraLoiCuaHang({ traLoi, ngayTraLoi }) {
  return (
    <div className="dg-tra-loi">
      <strong>Phản hồi từ HALU Perfume</strong> <span className="goi-y">{ngay(ngayTraLoi)}</span>
      <p>{traLoi}</p>
    </div>
  )
}

function FormDanhGia({ sanPhamId, dieuKien, onXong, onHuy }) {
  const { xacNhan } = useHopThoai()
  const daGui = dieuKien.danhGia
  const [dangSua, setDangSua] = useState(false)
  const [soSao, setSoSao] = useState(daGui?.soSao || 0)
  const [noiDung, setNoiDung] = useState(daGui?.noiDung || '')
  const [loi, setLoi] = useState(null)
  const [thongBao, setThongBao] = useState(null)
  const [dangGui, setDangGui] = useState(false)

  useEffect(() => {
    setSoSao(dieuKien.danhGia?.soSao || 0)
    setNoiDung(dieuKien.danhGia?.noiDung || '')
  }, [dieuKien])

  const gui = async (e) => {
    e.preventDefault()
    if (!soSao) { setLoi({ thongBao: 'Vui lòng chọn số sao', chiTiet: {} }); return }
    setDangGui(true)
    setLoi(null)
    setThongBao(null)
    try {
      await axiosClient.post('/danh-gia', { sanPhamId, soSao, noiDung })
      setThongBao('Cảm ơn bạn! Đánh giá đã được đăng.')
      setDangSua(false)
      onXong(false)
    } catch (err) {
      setLoi(docLoi(err))
    } finally {
      setDangGui(false)
    }
  }

  const xoa = async () => {
    if (!(await xacNhan({ tieuDe: 'Xóa đánh giá?', noiDung: 'Đánh giá của bạn sẽ bị xóa khỏi trang sản phẩm.', nutDongY: 'Xóa', nguyHiem: true }))) return
    setLoi(null)
    try {
      await axiosClient.delete(`/danh-gia/${daGui.id}`)
      onXong(true)
    } catch (err) {
      setLoi(docLoi(err))
    }
  }

  // Đã gửi, đang không sửa: hiện lại đánh giá của mình kèm tình trạng duyệt
  if (daGui && !dangSua) {
    const tt = TINH_TRANG_DANH_GIA[daGui.tinhTrang]
    return (
      <div className="danh-gia-cua-toi">
        {thongBao && <p className="thong-bao thanh-cong">{thongBao}</p>}
        {loi && <p className="thong-bao loi">{loi.thongBao}</p>}
        <div className="dau-danh-gia">
          <strong>Đánh giá của bạn</strong>
          <span className={`nhan ${tt.mau}`}>{tt.ten}</span>
          <small className="goi-y">{ngay(daGui.ngaySua || daGui.ngayTao)}</small>
        </div>
        <SoSao diem={daGui.soSao} nho />
        <p>{daGui.noiDung}</p>
        {daGui.tinhTrang === 'DA_AN' && (
          <p className="thong-bao canh-bao">
            Đánh giá đang bị ẩn vì: <strong>{tenLyDoAn(daGui.lyDoAn)}</strong>. Sửa lại nội dung cho phù hợp thì đánh giá sẽ hiện lại.
          </p>
        )}
        {daGui.traLoi && <TraLoiCuaHang traLoi={daGui.traLoi} ngayTraLoi={daGui.ngayTraLoi} />}
        <div className="nhom-nut">
          {dieuKien.duocDanhGia && <button type="button" className="nut-phu" onClick={() => { setDangSua(true); setThongBao(null) }}>Sửa đánh giá</button>}
          <button type="button" className="nut-phu nut-nguy-hiem" onClick={xoa}>Xóa</button>
        </div>
      </div>
    )
  }

  const c = loi?.chiTiet || {}
  return (
    <form className="form-thao-tac" onSubmit={gui} noValidate>
      <strong>{daGui ? 'Sửa đánh giá' : 'Viết đánh giá'}</strong>
      {loi && <p className="thong-bao loi">{loi.thongBao}</p>}
      <ChonSao giaTri={soSao} onDoi={setSoSao} disabled={dangGui} />
      {c.soSao && <small className="loi">{c.soSao}</small>}
      <label className="o-nhap">
        <span>Nhận xét (mùi hương, độ lưu hương, đóng gói…)</span>
        <textarea rows={4} maxLength={1000} value={noiDung} onChange={(e) => setNoiDung(e.target.value)} disabled={dangGui} />
        <small className="goi-y">{noiDung.trim().length}/1000 ký tự, tối thiểu 10</small>
        {c.noiDung && <small className="loi">{c.noiDung}</small>}
      </label>
      {daGui?.tinhTrang === 'DA_AN' && <p className="goi-y">Sau khi sửa, đánh giá sẽ hiện lại ngay.</p>}
      <div className="nhom-nut">
        <button type="submit" disabled={dangGui}>{dangGui ? 'Đang gửi…' : 'Gửi đánh giá'}</button>
        <button type="button" className="nut-phu" onClick={() => { setLoi(null); if (daGui) setDangSua(false); else onHuy() }}>Hủy</button>
      </div>
    </form>
  )
}
