import { useEffect, useState } from 'react'
import { Link, useNavigate, useSearchParams } from 'react-router-dom'
import axiosClient from '../../api/axiosClient.js'
import ONhap from '../../components/ONhap.jsx'
import { docLoi } from '../../utils/loi.js'

const homNay = () => {
  const d = new Date()
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}

// Phiếu nhập kho theo chứng từ NCC (S19c): đầu phiếu (NCC, số / ngày chứng từ, ghi chú) + nhiều dòng hàng.
// Tìm sản phẩm rồi thêm từng dung tích hoặc cả sản phẩm; dòng để trống số lượng thì bỏ qua khi lưu.
// Chỉ quản lý số lượng: không giá nhập, thuế. ?bienTheId=… (nút "Nhập" ở trang Tồn kho) thêm sẵn dòng đó.
export default function LapPhieuNhap() {
  const navigate = useNavigate()
  const [params] = useSearchParams()
  const [dau, setDau] = useState({ nhaCungCap: '', soChungTu: '', ngayChungTu: '', ghiChu: '' })
  const [dong, setDong] = useState([]) // [{ bienThe: TonKhoResponse, soLuong: '' }]
  const [goiYNcc, setGoiYNcc] = useState([])
  const [tuKhoa, setTuKhoa] = useState('')
  const [ketQua, setKetQua] = useState(null)
  const [dangTim, setDangTim] = useState(false)
  const [daKiemHang, setDaKiemHang] = useState(false)
  const [loi, setLoi] = useState({ thongBao: null, chiTiet: {}, dong: {} })
  const [dangGui, setDangGui] = useState(false)

  useEffect(() => {
    axiosClient.get('/quan-tri/kho/nha-cung-cap').then(({ data }) => setGoiYNcc(data)).catch(() => {})
    const id = params.get('bienTheId')
    if (id) {
      axiosClient.get(`/quan-tri/kho/bien-the/${id}`)
        .then(({ data }) => { if (!data.chietTuSku) setDong([{ bienThe: data, soLuong: '' }]) })
        .catch(() => {})
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])

  // Tìm sản phẩm sau khi ngừng gõ 300 ms
  useEffect(() => {
    const tu = tuKhoa.trim()
    if (tu.length < 2) { setKetQua(null); setDangTim(false); return undefined }
    setDangTim(true)
    const hen = setTimeout(() => {
      axiosClient.get('/quan-tri/kho', { params: { tuKhoa: tu, kichThuoc: 60, sapXep: 'TEN' } })
        .then(({ data }) => setKetQua(data.noiDung))
        .catch((err) => setLoi((l) => ({ ...l, thongBao: docLoi(err).thongBao })))
        .finally(() => setDangTim(false))
    }, 300)
    return () => clearTimeout(hen)
  }, [tuKhoa])

  const coDong = (id) => dong.some((d) => d.bienThe.bienTheId === id)

  // Thêm dòng; dung tích của sản phẩm đã có trong phiếu thì xếp ngay sau các dòng cùng sản phẩm
  const them = (dsBienThe) => {
    setDong((cu) => {
      let moi = [...cu]
      dsBienThe.forEach((bt) => {
        if (bt.chietTuSku || moi.some((d) => d.bienThe.bienTheId === bt.bienTheId)) return
        const cuoiCungSp = moi.map((d) => d.bienThe.sanPhamId).lastIndexOf(bt.sanPhamId)
        const dongMoi = { bienThe: bt, soLuong: '' }
        moi = cuoiCungSp < 0 ? [...moi, dongMoi]
          : [...moi.slice(0, cuoiCungSp + 1), dongMoi, ...moi.slice(cuoiCungSp + 1)]
      })
      return moi
    })
    setLoi((l) => ({ ...l, dong: {} }))
  }

  const doiSoLuong = (id, gt) => setDong((cu) => cu.map((d) => (d.bienThe.bienTheId === id ? { ...d, soLuong: gt } : d)))
  const xoa = (id) => {
    setDong((cu) => cu.filter((d) => d.bienThe.bienTheId !== id))
    setLoi((l) => ({ ...l, dong: {} }))
  }

  // Gom kết quả tìm theo sản phẩm
  const nhomKetQua = []
  ;(ketQua || []).forEach((bt) => {
    const nhom = nhomKetQua.find((n) => n.sanPhamId === bt.sanPhamId)
    if (nhom) nhom.bienThe.push(bt)
    else nhomKetQua.push({ sanPhamId: bt.sanPhamId, ten: bt.tenSanPham, thuongHieu: bt.thuongHieu, anh: bt.anh, bienThe: [bt] })
  })

  const dongGui = dong.filter((d) => Number(d.soLuong) > 0)
  const tongSoLuong = dongGui.reduce((t, d) => t + Number(d.soLuong), 0)
  const soSanPham = new Set(dongGui.map((d) => d.bienThe.sanPhamId)).size
  const khongChungTu = !dau.soChungTu.trim()

  const gui = async (e) => {
    e.preventDefault()
    if (dongGui.length === 0) {
      setLoi({ thongBao: 'Phiếu chưa có dòng hàng nào có số lượng', chiTiet: {}, dong: {} })
      return
    }
    if (!daKiemHang) {
      setLoi({ thongBao: 'Hãy đếm và kiểm hàng (đúng SKU, đủ số lượng, còn tem) so với chứng từ rồi đánh dấu xác nhận', chiTiet: {}, dong: {} })
      return
    }
    setDangGui(true)
    setLoi({ thongBao: null, chiTiet: {}, dong: {} })
    try {
      const { data } = await axiosClient.post('/quan-tri/kho/phieu-nhap', {
        nhaCungCap: dau.nhaCungCap,
        soChungTu: dau.soChungTu,
        ngayChungTu: dau.ngayChungTu || null,
        ghiChu: dau.ghiChu,
        muc: dongGui.map((d) => ({ bienTheId: d.bienThe.bienTheId, soLuong: Number(d.soLuong) })),
      })
      navigate(`/quan-tri/kho/phieu-nhap/${data.maPhieu}`, {
        state: { thongBao: `Đã lập phiếu nhập ${data.maPhieu}: ${data.soDong} dòng, ${data.tongSoLuong} chai đã cộng vào kho` },
      })
    } catch (err) {
      const l = docLoi(err)
      // Lỗi "muc[i].…" ứng với dòng thứ i trong các dòng đã gửi → đổi sang bienTheId để hiện đúng dòng
      const theoDong = {}
      Object.entries(l.chiTiet).forEach(([k, v]) => {
        const m = k.match(/^muc\[(\d+)\]/)
        if (m && dongGui[Number(m[1])]) theoDong[dongGui[Number(m[1])].bienThe.bienTheId] = v
      })
      setLoi({ ...l, dong: theoDong })
      setDangGui(false)
    }
  }

  const c = loi.chiTiet
  return (
    <div className="trang-quan-tri">
      <p className="duong-dan">
        <Link to="/quan-tri/kho">Tồn kho</Link> › <Link to="/quan-tri/kho/phieu-nhap">Phiếu nhập</Link> › Lập phiếu
      </p>
      <div className="tieu-de-trang"><h1>Lập phiếu nhập kho</h1></div>

      <form onSubmit={gui} noValidate>
        <section className="khung">
          <h2>Chứng từ nhà cung cấp</h2>
          <div className="luoi-2">
            <ONhap nhan="Nhà cung cấp *" list="ds-ncc" value={dau.nhaCungCap} maxLength={150} autoFocus
              onChange={(e) => setDau({ ...dau, nhaCungCap: e.target.value })} loi={c.nhaCungCap}
              placeholder="VD: Công ty TNHH ABC" />
            <ONhap nhan="Số chứng từ (hóa đơn / phiếu giao hàng)" value={dau.soChungTu} maxLength={100}
              onChange={(e) => setDau({ ...dau, soChungTu: e.target.value })} loi={c.soChungTu}
              placeholder="Gõ đúng như trên giấy, VD: 1C26TAA-0001234" />
            <ONhap nhan="Ngày chứng từ" type="date" max={homNay()} value={dau.ngayChungTu}
              onChange={(e) => setDau({ ...dau, ngayChungTu: e.target.value })} loi={c.ngayChungTu} />
          </div>
          <datalist id="ds-ncc">{goiYNcc.map((t) => <option key={t} value={t} />)}</datalist>
          <ONhap nhan={khongChungTu ? 'Ghi chú * (không có chứng từ: ghi rõ nguồn hàng)' : 'Ghi chú (giao thiếu / dư so với chứng từ…)'}
            nhieuDong rows={2} maxLength={500} value={dau.ghiChu}
            onChange={(e) => setDau({ ...dau, ghiChu: e.target.value })} loi={c.ghiChu} />
        </section>

        <section className="khung">
          <h2>Hàng nhập <small className="goi-y">· {dong.length} dòng</small></h2>
          <label className="o-nhap">
            <span>Tìm sản phẩm để thêm (tên, thương hiệu, SKU)</span>
            <input type="search" value={tuKhoa} onChange={(e) => setTuKhoa(e.target.value)} placeholder="Gõ ít nhất 2 ký tự…" />
          </label>
          {dangTim && <p className="goi-y">Đang tìm…</p>}
          {!dangTim && ketQua && nhomKetQua.length === 0 && <p className="goi-y">Không tìm thấy sản phẩm nào</p>}
          {nhomKetQua.length > 0 && (
            <ul className="ket-qua-nhap">
              {nhomKetQua.map((n) => {
                const conThem = n.bienThe.filter((bt) => !bt.chietTuSku && !coDong(bt.bienTheId))
                return (
                  <li key={n.sanPhamId}>
                    <div className="ten-sp-nhap">
                      {n.anh ? <img className="anh-bang" src={n.anh} alt="" /> : null}
                      <span><strong>{n.ten}</strong><small className="goi-y">{n.thuongHieu}</small></span>
                      {conThem.length > 1 && (
                        <button type="button" className="nut-phu" onClick={() => them(conThem)}>
                          + Thêm cả {conThem.length} dung tích
                        </button>
                      )}
                    </div>
                    <div className="nhom-nut">
                      {n.bienThe.map((bt) => (
                        <button key={bt.bienTheId} type="button" className="nut-phu"
                          disabled={!!bt.chietTuSku || coDong(bt.bienTheId)} onClick={() => them([bt])}
                          title={bt.chietTuSku ? 'Hàng chiết do cửa hàng tự chiết, dùng phiếu chiết' : `Tồn thật ${bt.tonThuc}`}>
                          {coDong(bt.bienTheId) ? '✓ ' : '+ '}{bt.dungTichMl}ml · {bt.sku}
                          {bt.chietTuSku ? ' (chiết)' : !bt.dangBan ? ' (ngừng bán)' : ''}
                        </button>
                      ))}
                    </div>
                  </li>
                )
              })}
            </ul>
          )}

          <div className="bang-cuon">
            <table className="bang">
              <thead>
                <tr>
                  <th>Sản phẩm</th><th>SKU</th><th className="so">Tồn hiện tại</th>
                  <th>Số lượng thực nhận</th><th></th>
                </tr>
              </thead>
              <tbody>
                {dong.length === 0 && (
                  <tr><td colSpan={5} className="trong">Chưa có dòng nào – tìm sản phẩm ở trên để thêm</td></tr>
                )}
                {dong.map((d, i) => {
                  const bt = d.bienThe
                  const dauNhom = i === 0 || dong[i - 1].bienThe.sanPhamId !== bt.sanPhamId
                  return (
                    <tr key={bt.bienTheId} className={dauNhom ? 'dau-nhom' : ''}>
                      <td>
                        {dauNhom ? <>{bt.tenSanPham} </> : <span className="goi-y">↳ </span>}
                        <strong>{bt.dungTichMl}ml</strong>
                        {dauNhom && <small className="goi-y">{bt.thuongHieu}</small>}
                      </td>
                      <td><code>{bt.sku}</code></td>
                      <td className="so">{bt.tonThuc}</td>
                      <td>
                        <input type="number" min="1" max="100000" value={d.soLuong} className="o-so-luong"
                          aria-label={`Số lượng ${bt.sku}`} onChange={(e) => doiSoLuong(bt.bienTheId, e.target.value)} />
                        {loi.dong[bt.bienTheId] && <small className="loi">{loi.dong[bt.bienTheId]}</small>}
                      </td>
                      <td>
                        <button type="button" className="nut-phu nut-nguy-hiem" onClick={() => xoa(bt.bienTheId)}>Xóa</button>
                      </td>
                    </tr>
                  )
                })}
              </tbody>
            </table>
          </div>
          <p className="goi-y">
            Sẽ nhập <strong>{dongGui.length}</strong> dòng của <strong>{soSanPham}</strong> sản phẩm, tổng
            {' '}<strong>{tongSoLuong}</strong> chai.{dong.length > dongGui.length && ' Dòng để trống số lượng sẽ được bỏ qua.'}
          </p>
          {c.muc && <p className="thong-bao loi">{c.muc}</p>}
        </section>

        {loi.thongBao && <p className="thong-bao loi">{loi.thongBao}</p>}
        <label className="o-tick">
          <input type="checkbox" checked={daKiemHang} onChange={(e) => setDaKiemHang(e.target.checked)} />
          Đã đếm và kiểm hàng so với chứng từ: đúng SKU, đủ số lượng, còn tem, còn hạn dùng
        </label>
        <p className="goi-y">Phiếu lưu xong là cộng vào kho ngay và không sửa được. Nhập sai thì điều chỉnh bằng phiếu kiểm kê.</p>
        <div className="nhom-nut">
          <button type="submit" disabled={dangGui}>{dangGui ? 'Đang lưu…' : 'Lưu phiếu nhập'}</button>
          <Link to="/quan-tri/kho/phieu-nhap" className="nut-phu">Hủy</Link>
        </div>
      </form>
    </div>
  )
}
