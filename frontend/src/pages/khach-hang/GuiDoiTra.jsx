import { useEffect, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import axiosClient from '../../api/axiosClient.js'
import DuongDan from '../../components/DuongDan.jsx'
import ChonSoLuong from '../../components/ChonSoLuong.jsx'
import ONhap from '../../components/ONhap.jsx'
import { dinhDangThoiGian } from '../../utils/kho.js'
import { HINH_THUC_DT, LY_DO_DOI_TRA, NGAN_HANG_PHO_BIEN } from '../../utils/doiTra.js'
import { docLoi } from '../../utils/loi.js'
import { dinhDangTien } from '../../utils/sanPham.js'
import KhungCho from '../../components/KhungCho.jsx'

// Link xem trước của một file ảnh đã chọn (tự thu hồi khi đổi / bỏ ảnh)
function useXemAnh(tep) {
  const [url, setUrl] = useState(null)
  useEffect(() => {
    if (!tep) { setUrl(null); return undefined }
    const u = URL.createObjectURL(tep)
    setUrl(u)
    return () => URL.revokeObjectURL(u)
  }, [tep])
  return url
}

// Lát 9 (UC06, sơ đồ S10): khách gửi yêu cầu đổi trả cho đơn đã nhận, còn hạn.
// Chọn chai + số lượng, đổi hàng / hoàn tiền, lý do, ảnh chai (tùy chọn) → yêu cầu chờ cửa hàng duyệt.
// (Nâng cấp 2026-11-20) Hoàn tiền cho đơn COD / chuyển khoản (dk.canTaiKhoanHoan): bắt buộc tài khoản nhận tiền –
// ngân hàng + số tài khoản + chủ tài khoản, hoặc ảnh mã QR ngân hàng (hoặc cả hai).
export default function GuiDoiTra() {
  const { maDon } = useParams()
  const navigate = useNavigate()
  const [dk, setDk] = useState(null)
  const [loiTai, setLoiTai] = useState(null)
  const [chon, setChon] = useState({}) // mucDonHangId -> số chai
  const [hinhThuc, setHinhThuc] = useState('')
  const [lyDoChon, setLyDoChon] = useState('')
  const [moTa, setMoTa] = useState('')
  const [anh, setAnh] = useState(null)
  const xemAnh = useXemAnh(anh)
  const [tk, setTk] = useState({ nganHang: '', soTaiKhoan: '', chuTaiKhoan: '' })
  const [qr, setQr] = useState(null)
  const xemQr = useXemAnh(qr)
  const [loi, setLoi] = useState({ thongBao: null, chiTiet: {} })
  const [dangGui, setDangGui] = useState(false)

  useEffect(() => {
    axiosClient.get(`/don-hang/${maDon}/doi-tra`)
      .then(({ data }) => setDk(data))
      .catch((err) => setLoiTai(docLoi(err).thongBao))
  }, [maDon])

  if (loiTai) return <p className="thong-bao loi">{loiTai}</p>
  if (!dk) return <KhungCho kieu="dong" />

  const lyDo = [lyDoChon, moTa.trim()].filter(Boolean).join('. ')
  const dongChon = Object.entries(chon).filter(([, sl]) => sl > 0)
  const giaTri = dk.muc.reduce((t, m) => t + (chon[m.mucDonHangId] || 0) * m.donGia, 0)
  const canTk = hinhThuc === 'HOAN_TIEN' && dk.canTaiKhoanHoan
  const doiTk = (k) => (e) => setTk({ ...tk, [k]: e.target.value })

  const gui = async (e) => {
    e.preventDefault()
    const thieu = {}
    if (dongChon.length === 0) thieu.muc = 'Chọn ít nhất 1 sản phẩm muốn đổi trả'
    if (!hinhThuc) thieu.hinhThuc = 'Chọn đổi hàng hoặc hoàn tiền'
    if (!lyDo) thieu.lyDo = 'Chọn hoặc nhập lý do'
    if (canTk) {
      const coChu = Object.values(tk).some((v) => v.trim())
      if (!coChu && !qr) thieu.taiKhoanNhan = 'Nhập tài khoản nhận tiền hoàn hoặc tải ảnh mã QR ngân hàng'
      if (coChu) {
        if (!tk.nganHang.trim()) thieu.nganHang = 'Nhập tên ngân hàng'
        if (!tk.soTaiKhoan.trim()) thieu.soTaiKhoan = 'Nhập số tài khoản'
        if (!tk.chuTaiKhoan.trim()) thieu.chuTaiKhoan = 'Nhập tên chủ tài khoản'
      }
    }
    if (Object.keys(thieu).length) { setLoi({ thongBao: 'Vui lòng điền đủ thông tin', chiTiet: thieu }); return }
    setDangGui(true)
    setLoi({ thongBao: null, chiTiet: {} })
    const duLieu = {
      maDon, hinhThuc, lyDo, muc: dongChon.map(([id, sl]) => ({ mucDonHangId: Number(id), soLuong: sl })),
      ...(canTk ? tk : {}),
    }
    const guiQr = canTk && qr
    try {
      let res
      if (anh || guiQr) {
        const fd = new FormData()
        fd.append('yeuCau', new Blob([JSON.stringify(duLieu)], { type: 'application/json' }))
        if (anh) fd.append('anh', anh)
        if (guiQr) fd.append('qr', qr)
        res = await axiosClient.post('/doi-tra', fd)
      } else {
        res = await axiosClient.post('/doi-tra', duLieu)
      }
      navigate(`/doi-tra/${res.data.id}`, { state: { moiGui: true } })
    } catch (err) {
      setLoi(docLoi(err))
      setDangGui(false)
    }
  }

  const c = loi.chiTiet
  return (
    <div className="trang-don-hang">
      <DuongDan muc={[{ nhan: 'Đơn hàng của tôi', den: '/don-hang' }, { nhan: maDon, den: `/don-hang/${maDon}` }, { nhan: 'Đổi trả' }]} />
      <div className="ctd-dau">
        <div>
          <h1 className="ctd-tieu-de">Yêu cầu đổi trả – đơn {maDon}</h1>
          <p>
        Nhận hàng lúc {dinhDangThoiGian(dk.ngayNhanHang)} · gửi yêu cầu trước <strong>{dinhDangThoiGian(dk.hanDoiTra)}</strong> ({dk.soNgayDoiTra} ngày).
          </p>
        </div>
      </div>

      {!dk.coTheYeuCau ? (
        <p className="thong-bao canh-bao">{dk.lyDoKhongDuoc}. <Link to={`/don-hang/${maDon}`}>Quay lại đơn hàng</Link></p>
      ) : (
        <form className="dt-form" onSubmit={gui} noValidate>
          {loi.thongBao && <p className="thong-bao loi">{loi.thongBao}</p>}

          <h2><span className="gy-so">01</span>Sản phẩm muốn đổi trả</h2>
          <div className="ds-chon">
            {dk.muc.map((m) => {
              const sl = chon[m.mucDonHangId] || 0
              const tat = m.conTraDuoc === 0
              return (
                <div key={m.mucDonHangId} className={`o-chon dong-doi-tra ${sl > 0 ? 'dang-chon' : ''} ${tat ? 'tat' : ''}`}>
                  <label className="o-tick">
                    <input type="checkbox" disabled={tat} checked={sl > 0}
                      onChange={(e) => setChon({ ...chon, [m.mucDonHangId]: e.target.checked ? 1 : 0 })} />
                    {m.anh && <img src={m.anh} alt="" className="dt-anh-sp" width={48} height={64} />}
                    <span>
                      <strong>{m.tenSanPham} {m.dungTichMl}ml</strong>
                      <br /><small className="goi-y">{dinhDangTien(m.donGia)} · đã mua {m.daMua}{m.daYeuCau > 0 ? ` · đã yêu cầu trả ${m.daYeuCau}` : ''}</small>
                      {m.doiTraDuoc === false && <><br /><small className="nhan-khong-doi-tra">Không áp dụng đổi trả (hàng chiết)</small></>}
                    </span>
                  </label>
                  {sl > 0 && m.conTraDuoc > 1 && (
                    <ChonSoLuong giaTri={sl} toiDa={m.conTraDuoc} onDoi={(v) => setChon({ ...chon, [m.mucDonHangId]: v })} />
                  )}
                </div>
              )
            })}
          </div>
          {c.muc && <small className="loi">{c.muc}</small>}

          <h2><span className="gy-so">02</span>Bạn muốn</h2>
          <div className="ds-chon" role="radiogroup" aria-label="Hình thức">
            {Object.entries(HINH_THUC_DT).map(([ma, ht]) => (
              <label key={ma} className={`o-chon ${hinhThuc === ma ? 'dang-chon' : ''}`}>
                <input type="radio" name="hinh-thuc" value={ma} checked={hinhThuc === ma} onChange={() => setHinhThuc(ma)} />
                <span><strong>{ht.ten}</strong><small>{ht.moTa}</small></span>
              </label>
            ))}
          </div>
          {c.hinhThuc && <small className="loi">{c.hinhThuc}</small>}

          {canTk && (
            <div className="dt-tai-khoan">
              <h3>Tài khoản nhận tiền hoàn</h3>
              <p className="goi-y">
                Cửa hàng sẽ chuyển khoản tiền hoàn vào tài khoản này sau khi nhận và kiểm tra hàng. Nhập đủ 3 ô dưới đây,
                {' '}<strong>hoặc</strong> tải ảnh mã QR tài khoản ngân hàng của bạn (có thể làm cả hai).
              </p>
              <div className="form-ngang">
                <ONhap nhan="Ngân hàng" value={tk.nganHang} maxLength={100} list="goi-y-ngan-hang" loi={c.nganHang}
                  onChange={doiTk('nganHang')} />
                <datalist id="goi-y-ngan-hang">{NGAN_HANG_PHO_BIEN.map((n) => <option key={n} value={n} />)}</datalist>
                <ONhap nhan="Số tài khoản" value={tk.soTaiKhoan} maxLength={30} inputMode="numeric" loi={c.soTaiKhoan}
                  onChange={doiTk('soTaiKhoan')} />
                <ONhap nhan="Chủ tài khoản (không dấu, như trên thẻ)" value={tk.chuTaiKhoan} maxLength={100} loi={c.chuTaiKhoan}
                  onChange={(e) => setTk({ ...tk, chuTaiKhoan: e.target.value.toUpperCase() })} />
              </div>
              <label className="o-tai-anh">
                <input type="file" accept="image/jpeg,image/png,image/webp" hidden onChange={(e) => setQr(e.target.files?.[0] || null)} />
                {xemQr ? <img src={xemQr} alt="Mã QR đã chọn" style={{ maxHeight: 200 }} /> : 'Hoặc bấm để tải ảnh mã QR ngân hàng (JPG, PNG, WebP, tối đa 5MB)'}
              </label>
              {qr && <button type="button" className="nut-phu" onClick={() => setQr(null)}>Bỏ ảnh QR</button>}
              {(c.taiKhoanNhan || c.qr) && <small className="loi">{c.taiKhoanNhan || c.qr}</small>}
            </div>
          )}
          {hinhThuc === 'HOAN_TIEN' && !dk.canTaiKhoanHoan && (
            <p className="goi-y">Đơn đã thanh toán online: tiền hoàn được trả về đúng ví / thẻ bạn đã dùng, không cần nhập tài khoản.</p>
          )}

          <h2><span className="gy-so">03</span>Lý do</h2>
          <div className="ds-chon" role="radiogroup" aria-label="Lý do">
            {LY_DO_DOI_TRA.map((l) => (
              <label key={l} className={`o-chon ${lyDoChon === l ? 'dang-chon' : ''}`}>
                <input type="radio" name="ly-do" value={l} checked={lyDoChon === l} onChange={() => setLyDoChon(l)} />
                <span>{l}</span>
              </label>
            ))}
          </div>
          <ONhap nhan="Mô tả thêm (tình trạng chai, điều bạn mong muốn…)" nhieuDong value={moTa} maxLength={700}
            loi={c.lyDo} onChange={(e) => setMoTa(e.target.value)} />

          <h2><span className="gy-so">04</span>Ảnh chai <small>(nên có nếu chai vỡ / lỗi)</small></h2>
          <label className="o-tai-anh">
            <input type="file" accept="image/jpeg,image/png,image/webp" hidden onChange={(e) => setAnh(e.target.files?.[0] || null)} />
            {xemAnh ? <img src={xemAnh} alt="Ảnh đã chọn" style={{ maxHeight: 180 }} /> : 'Bấm để chọn ảnh (JPG, PNG, WebP, tối đa 5MB)'}
          </label>
          {anh && <button type="button" className="nut-phu" onClick={() => setAnh(null)}>Bỏ ảnh</button>}
          {c.anh && <small className="loi">{c.anh}</small>}

          {giaTri > 0 && (
            <p className="goi-y">Giá trị hàng trả theo giá đã mua: <strong>{dinhDangTien(giaTri)}</strong>
              {' '}(nếu đơn có mã giảm giá, số tiền hoàn / được trừ sẽ trừ phần giảm tương ứng; phí giao hàng không hoàn).</p>
          )}
          <p className="goi-y">Bạn <strong>chưa cần gửi hàng</strong> cho tới khi cửa hàng duyệt yêu cầu và gửi hướng dẫn qua email.</p>
          <div className="nhom-nut dt-gui">
            <button type="submit" className="nut-lon" disabled={dangGui}>{dangGui ? 'Đang gửi…' : 'Gửi yêu cầu'}</button>
            <Link to={`/don-hang/${maDon}`} className="nut-phu nut-lon">Hủy</Link>
          </div>
        </form>
      )}
    </div>
  )
}
