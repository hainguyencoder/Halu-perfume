import { useEffect, useState } from 'react'
import axiosClient from '../../api/axiosClient.js'
import { GhimBanDo } from '../../components/BieuTuong.jsx'
import KhungTaiKhoan from '../../components/KhungTaiKhoan.jsx'
import FormDiaChi from '../../components/FormDiaChi.jsx'
import { useAuth } from '../../store/AuthContext.jsx'
import { docLoi } from '../../utils/loi.js'
import KhungCho from '../../components/KhungCho.jsx'
import { useHopThoai } from '../../store/HopThoaiContext.jsx'

// Sổ địa chỉ giao hàng (UC08, sơ đồ S2): thêm, sửa, xóa, chọn địa chỉ mặc định.
export default function SoDiaChi() {
  const { xacNhan } = useHopThoai()
  const { phien } = useAuth()
  const [danhSach, setDanhSach] = useState(null)
  const [dangSua, setDangSua] = useState(null) // id địa chỉ đang sửa, 'moi' = đang thêm
  const [loi, setLoi] = useState(null)
  const [thongBao, setThongBao] = useState(null)

  const tai = () => axiosClient.get('/dia-chi')
    .then(({ data }) => setDanhSach(data))
    .catch((err) => setLoi(docLoi(err).thongBao))

  useEffect(() => {
    tai()
  }, [])

  const xong = (cau) => {
    setDangSua(null)
    setThongBao(cau)
    setLoi(null)
    tai()
  }

  const them = async (form) => {
    await axiosClient.post('/dia-chi', form)
    xong('Đã thêm địa chỉ')
  }

  const sua = (id) => async (form) => {
    await axiosClient.put(`/dia-chi/${id}`, form)
    xong('Đã lưu địa chỉ')
  }

  const lamMacDinh = async (id) => {
    setThongBao(null)
    try {
      const { data } = await axiosClient.put(`/dia-chi/${id}/mac-dinh`)
      setDanhSach(data)
    } catch (err) {
      setLoi(docLoi(err).thongBao)
    }
  }

  const xoa = async (dc) => {
    if (!(await xacNhan({ tieuDe: 'Xóa địa chỉ?', noiDung: dc.chuoiDayDu, nutDongY: 'Xóa', nguyHiem: true }))) return
    try {
      const { data } = await axiosClient.delete(`/dia-chi/${dc.id}`)
      xong(data.thongBao)
    } catch (err) {
      setLoi(docLoi(err).thongBao)
    }
  }

  return (
    <KhungTaiKhoan tieuDe="Sổ địa chỉ" duongDan={[{ nhan: 'Tài khoản', den: '/tai-khoan' }, { nhan: 'Sổ địa chỉ' }]}
      thaoTac={dangSua !== 'moi' && danhSach?.length > 0 && (
        <button type="button" onClick={() => { setDangSua('moi'); setThongBao(null) }}>+ Thêm địa chỉ</button>
      )}>
      {thongBao && <p className="thong-bao thanh-cong">{thongBao}</p>}
      {loi && <p className="thong-bao loi">{loi}</p>}

      {dangSua === 'moi' && (
        <div className="tk-the">
          <h2>Địa chỉ mới</h2>
          <FormDiaChi banDau={{ nguoiNhan: phien?.hoTen || '', macDinh: !danhSach?.length }}
            onLuu={them} onHuy={() => setDangSua(null)} nutLuu="Thêm địa chỉ" />
        </div>
      )}

      {!danhSach ? <KhungCho kieu="dong" soLuong={2} /> : danhSach.length === 0 && dangSua !== 'moi' ? (
        <div className="trang-trong">
          <span className="trang-trong-icon"><GhimBanDo co={40} /></span>
          <h2>Bạn chưa lưu địa chỉ nào</h2>
          <p>Lưu sẵn địa chỉ để đặt hàng nhanh hơn.</p>
          <button type="button" className="nut-lon" onClick={() => setDangSua('moi')}>Thêm địa chỉ đầu tiên</button>
        </div>
      ) : (
        <ul className="tk-ds-dia-chi">
          {danhSach.map((dc) => (
            <li key={dc.id} className={`tk-the tk-dia-chi ${dc.macDinh ? 'mac-dinh' : ''} ${dangSua === dc.id ? 'dang-sua' : ''}`}>
              {dangSua === dc.id ? (
                <FormDiaChi banDau={dc} onLuu={sua(dc.id)} onHuy={() => setDangSua(null)}
                  hienMacDinh={!dc.macDinh} />
              ) : (
                <>
                  <div className="tk-dia-chi-dau">
                    <strong>{dc.nguoiNhan}</strong>
                    {dc.macDinh && <span className="nhan xanh">Mặc định</span>}
                  </div>
                  <p className="tk-sdt">{dc.soDienThoai}</p>
                  <p className="dia-chi-day-du">{dc.chuoiDayDu}</p>
                  <div className="tk-dia-chi-nut">
                    <button type="button" className="nut-chu" onClick={() => { setDangSua(dc.id); setThongBao(null) }}>Sửa</button>
                    {!dc.macDinh && (
                      <button type="button" className="nut-chu" onClick={() => lamMacDinh(dc.id)}>Đặt làm mặc định</button>
                    )}
                    <button type="button" className="nut-chu nut-chu-nguy-hiem" onClick={() => xoa(dc)}>Xóa</button>
                  </div>
                </>
              )}
            </li>
          ))}
        </ul>
      )}
    </KhungTaiKhoan>
  )
}
