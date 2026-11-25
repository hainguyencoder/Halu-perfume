import { useCallback, useEffect, useState } from 'react'
import { useNavigate, useSearchParams } from 'react-router-dom'
import axiosClient from '../../api/axiosClient.js'
import ONhap from '../../components/ONhap.jsx'
import PhanTrang from '../../components/PhanTrang.jsx'
import { TEN_VAI_TRO } from '../../store/AuthContext.jsx'
import { dinhDangThoiGian } from '../../utils/kho.js'
import { docLoi } from '../../utils/loi.js'
import { NHOM_NGUOI_DUNG, VAI_TRO_NHAN_VIEN_TAO, MAU_VAI_TRO } from '../../utils/nguoiDung.js'

const FORM_TRONG = { hoTen: '', email: '', soDienThoai: '', vaiTro: 'NV_BAN_HANG', matKhau: '' }

// Chủ cửa hàng xem danh sách tài khoản, tìm theo tên / email / SĐT, tạo tài khoản nhân viên (UC14, S13).
// Khóa / mở khóa, đổi vai trò làm ở trang chi tiết.
export default function QuanLyNguoiDung() {
  const navigate = useNavigate()
  const [thamSo, setThamSo] = useSearchParams()
  const nhom = thamSo.get('nhom') ?? 'KHACH_HANG'
  const vaiTro = thamSo.get('vaiTro') || ''
  const tuKhoa = thamSo.get('tuKhoa') || ''
  const trang = Number(thamSo.get('trang') || 0)
  const [oTim, setOTim] = useState(tuKhoa)
  const [duLieu, setDuLieu] = useState(null)
  const [dem, setDem] = useState(null)
  const [loi, setLoi] = useState(null)
  const [moForm, setMoForm] = useState(false)
  const [form, setForm] = useState(FORM_TRONG)
  const [loiForm, setLoiForm] = useState({})
  const [dangLuu, setDangLuu] = useState(false)

  const tai = useCallback(() => {
    setLoi(null)
    axiosClient.get('/quan-tri/nguoi-dung', {
      params: { nhom: nhom || undefined, vaiTro: vaiTro || undefined, tuKhoa: tuKhoa || undefined, trang },
    })
      .then(({ data }) => setDuLieu(data))
      .catch((err) => setLoi(docLoi(err).thongBao))
    axiosClient.get('/quan-tri/nguoi-dung/dem').then(({ data }) => setDem(data)).catch(() => {})
  }, [nhom, vaiTro, tuKhoa, trang])

  useEffect(() => { tai() }, [tai])

  const doiLoc = (moi) => {
    const p = { nhom, vaiTro, tuKhoa, ...moi }
    const q = { nhom: p.nhom }
    if (p.nhom === 'NHAN_VIEN' && p.vaiTro) q.vaiTro = p.vaiTro
    if (p.tuKhoa) q.tuKhoa = p.tuKhoa
    if (moi.trang) q.trang = String(moi.trang)
    setThamSo(q)
  }

  const nhap = (e) => setForm((f) => ({ ...f, [e.target.name]: e.target.value }))

  const taoNhanVien = async (e) => {
    e.preventDefault()
    setDangLuu(true)
    setLoiForm({})
    try {
      const { data } = await axiosClient.post('/quan-tri/nguoi-dung', { ...form, soDienThoai: form.soDienThoai || null })
      navigate(`/quan-tri/nguoi-dung/${data.nguoiDung.id}`, {
        state: { thongBao: `Đã tạo tài khoản ${TEN_VAI_TRO[data.nguoiDung.vaiTro]} cho ${data.nguoiDung.hoTen}. `
          + 'Email báo tài khoản đã được gửi (không kèm mật khẩu) – hãy đưa mật khẩu ban đầu trực tiếp cho nhân viên.' },
      })
    } catch (err) {
      const l = docLoi(err)
      setLoiForm({ ...l.chiTiet, chung: Object.keys(l.chiTiet).length ? null : l.thongBao })
    } finally {
      setDangLuu(false)
    }
  }

  return (
    <div className="trang-quan-tri">
      <div className="tieu-de-trang">
        <h1>Người dùng</h1>
        {!moForm && <button type="button" onClick={() => { setMoForm(true); setForm(FORM_TRONG); setLoiForm({}) }}>+ Thêm nhân viên</button>}
      </div>

      {moForm && (
        <form className="khung" onSubmit={taoNhanVien} noValidate>
          <h2>Tạo tài khoản nhân viên</h2>
          <p className="goi-y">Tài khoản khách hàng do khách tự đăng ký. Muốn cho một khách làm nhân viên thì mở tài khoản đó và đổi vai trò.</p>
          <div className="luoi-2">
            <ONhap nhan="Họ tên" name="hoTen" value={form.hoTen} onChange={nhap} loi={loiForm.hoTen} />
            <ONhap nhan="Email đăng nhập" name="email" type="email" value={form.email} onChange={nhap} loi={loiForm.email} />
            <ONhap nhan="Số điện thoại (không bắt buộc)" name="soDienThoai" value={form.soDienThoai} onChange={nhap} loi={loiForm.soDienThoai} />
            <ONhap nhan="Vai trò" name="vaiTro" value={form.vaiTro} onChange={nhap} loi={loiForm.vaiTro}
              luaChon={VAI_TRO_NHAN_VIEN_TAO.map((v) => ({ giaTri: v, nhan: TEN_VAI_TRO[v] }))} />
            <ONhap nhan="Mật khẩu ban đầu (8–64 ký tự)" name="matKhau" type="text" autoComplete="off" value={form.matKhau}
              onChange={nhap} loi={loiForm.matKhau} />
          </div>
          <p className="goi-y">
            Mật khẩu ban đầu <strong>không gửi qua email</strong>: bạn đưa trực tiếp cho nhân viên, họ đổi lại trong trang Tài khoản.
            {form.vaiTro === 'CHU_CUA_HANG' && <> <strong>Chủ cửa hàng có toàn quyền</strong>, kể cả khóa tài khoản và xem báo cáo.</>}
          </p>
          {loiForm.chung && <p className="thong-bao loi">{loiForm.chung}</p>}
          <div className="nhom-nut">
            <button type="submit" disabled={dangLuu}>{dangLuu ? 'Đang tạo…' : 'Tạo tài khoản'}</button>
            <button type="button" className="nut-phu" onClick={() => setMoForm(false)}>Hủy</button>
          </div>
        </form>
      )}

      <div className="the-trang-thai">
        {Object.entries(NHOM_NGUOI_DUNG).map(([k, ten]) => (
          <button key={k} type="button" className={nhom === k ? 'dang-chon' : ''} onClick={() => doiLoc({ nhom: k, vaiTro: '' })}>
            {ten} {dem && <span>{dem[k]}</span>}
          </button>
        ))}
        <button type="button" className={nhom === '' ? 'dang-chon' : ''} onClick={() => doiLoc({ nhom: '', vaiTro: '' })}>Tất cả</button>
      </div>

      <form className="bo-loc" onSubmit={(e) => { e.preventDefault(); doiLoc({ tuKhoa: oTim.trim() }) }}>
        <input type="search" placeholder="Tìm họ tên, email, số điện thoại…" value={oTim} onChange={(e) => setOTim(e.target.value)} />
        {nhom === 'NHAN_VIEN' && (
          <select value={vaiTro} onChange={(e) => doiLoc({ vaiTro: e.target.value })} aria-label="Vai trò">
            <option value="">Mọi vai trò nhân viên</option>
            {VAI_TRO_NHAN_VIEN_TAO.map((v) => <option key={v} value={v}>{TEN_VAI_TRO[v]}{dem ? ` (${dem[v]})` : ''}</option>)}
          </select>
        )}
        <button type="submit" className="nut-phu">Tìm</button>
      </form>

      {loi && <p className="thong-bao loi">{loi}</p>}
      {!duLieu ? (!loi && <p>Đang tải…</p>) : (
        <>
          {duLieu.noiDung.length === 0 ? <p className="trong">Không có tài khoản phù hợp.</p> : (
            <div className="bang-cuon">
              <table className="bang">
                <thead>
                  <tr><th>Họ tên</th><th>Email · SĐT</th><th>Vai trò</th><th className="so">Số đơn</th><th>Ngày tạo</th><th>Trạng thái</th></tr>
                </thead>
                <tbody>
                  {duLieu.noiDung.map((n) => (
                    <tr key={n.id} className={`dong-bam${n.dangHoatDong ? '' : ' mo'}`} tabIndex={0}
                      onClick={() => navigate(`/quan-tri/nguoi-dung/${n.id}`)}
                      onKeyDown={(e) => { if (e.key === 'Enter') navigate(`/quan-tri/nguoi-dung/${n.id}`) }}>
                      <td>{n.hoTen}{n.laToi && <small>(bạn)</small>}</td>
                      <td>{n.email}{n.soDienThoai && <small>{n.soDienThoai}</small>}</td>
                      <td><span className={`nhan ${MAU_VAI_TRO[n.vaiTro]}`}>{TEN_VAI_TRO[n.vaiTro]}</span></td>
                      <td className="so">{n.soDon}</td>
                      <td>{dinhDangThoiGian(n.ngayTao)}</td>
                      <td>{n.dangHoatDong ? <span className="nhan xanh">Hoạt động</span> : <span className="nhan do">Bị khóa</span>}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
          <p className="goi-y">{duLieu.tongSo} tài khoản · bấm một dòng để xem chi tiết, đổi vai trò hoặc khóa.</p>
          <PhanTrang trang={duLieu.trang} tongTrang={duLieu.tongTrang} doiTrang={(t) => doiLoc({ trang: t })} />
        </>
      )}
    </div>
  )
}
