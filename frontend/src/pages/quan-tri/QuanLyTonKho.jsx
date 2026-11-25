import { useEffect, useRef, useState } from 'react'
import { Link, useNavigate, useSearchParams } from 'react-router-dom'
import axiosClient from '../../api/axiosClient.js'
import ONhap from '../../components/ONhap.jsx'
import PhanTrang from '../../components/PhanTrang.jsx'
import { LOC_TINH_TRANG, TEN_LOAI_PHIEU, TINH_TRANG_TON, soCoDau } from '../../utils/kho.js'
import { docLoi } from '../../utils/loi.js'

// Tồn kho theo biến thể (UC21, sơ đồ hoạt động 2.5): xem tồn, lập phiếu hàng hỏng / kiểm kê,
// phiếu chiết hàng (lát 13, S19b), cảnh báo sắp hết. Nhập kho là trang phiếu nhập nhiều dòng riêng (S19c). Bộ lọc nằm trên URL để trang Tổng quan dẫn thẳng tới "?tinhTrang=SAP_HET".
export default function QuanLyTonKho() {
  const [params, setParams] = useSearchParams()
  const navigate = useNavigate()
  const dieuKien = {
    tuKhoa: params.get('tuKhoa') || '',
    tinhTrang: params.get('tinhTrang') || '',
    sapXep: params.get('sapXep') || 'TEN',
    trang: Number(params.get('trang')) || 0,
  }
  const [tuKhoa, setTuKhoa] = useState(dieuKien.tuKhoa)
  const [ketQua, setKetQua] = useState(null)
  const [tongQuan, setTongQuan] = useState(null)
  const [loi, setLoi] = useState(null)
  const [thongBao, setThongBao] = useState(null)
  const [canhBao, setCanhBao] = useState(null)
  const [phieu, setPhieu] = useState(null) // { dong, loai }; phiếu chiết mở từ đầu trang thì dong = null
  const khungPhieu = useRef(null)

  const doiDieuKien = (moi) => {
    const tron = { ...dieuKien, trang: 0, ...moi }
    const p = {}
    if (tron.tuKhoa) p.tuKhoa = tron.tuKhoa
    if (tron.tinhTrang) p.tinhTrang = tron.tinhTrang
    if (tron.sapXep !== 'TEN') p.sapXep = tron.sapXep
    if (tron.trang) p.trang = String(tron.trang)
    setParams(p)
  }

  const tai = () => {
    const p = { trang: dieuKien.trang, kichThuoc: 20, sapXep: dieuKien.sapXep }
    if (dieuKien.tuKhoa) p.tuKhoa = dieuKien.tuKhoa
    if (dieuKien.tinhTrang) p.tinhTrang = dieuKien.tinhTrang
    axiosClient.get('/quan-tri/kho', { params: p })
      .then(({ data }) => setKetQua(data))
      .catch((err) => setLoi(docLoi(err).thongBao))
    axiosClient.get('/quan-tri/kho/tong-quan')
      .then(({ data }) => setTongQuan(data))
      .catch(() => {})
  }

  // eslint-disable-next-line react-hooks/exhaustive-deps
  useEffect(() => { tai() }, [params])

  useEffect(() => {
    if (phieu) khungPhieu.current?.scrollIntoView({ behavior: 'smooth', block: 'start' })
  }, [phieu])

  const moPhieu = (dong, loai) => {
    if (loai === 'NHAP_KHO') {
      navigate(`/quan-tri/kho/phieu-nhap/moi${dong ? `?bienTheId=${dong.bienTheId}` : ''}`)
      return
    }
    setThongBao(null)
    setCanhBao(null)
    setLoi(null)
    setPhieu({ dong, loai })
  }

  const xongPhieu = (data) => {
    setPhieu(null)
    setThongBao(data.thongBao)
    setCanhBao(data.canhBao || null)
    tai()
  }

  return (
    <div className="trang-quan-tri">
      <div className="tieu-de-trang">
        <h1>Tồn kho</h1>
        <div className="nhom-nut">
          <Link to="/quan-tri/kho/phieu-nhap/moi" className="nut">Lập phiếu nhập</Link>
          <button type="button" className="nut-phu" onClick={() => moPhieu(null, 'CHIET')}>Lập phiếu chiết</button>
          <Link to="/quan-tri/kho/phieu-nhap" className="nut-phu">Phiếu nhập</Link>
          <Link to="/quan-tri/kho/lich-su" className="nut-phu">Lịch sử kho</Link>
        </div>
      </div>

      {tongQuan && (
        <div className="the-so-lieu">
          <button type="button" className={dieuKien.tinhTrang === 'DANG_BAN' ? 'dang-chon' : ''}
            onClick={() => doiDieuKien({ tinhTrang: 'DANG_BAN' })}>
            <strong>{tongQuan.soBienTheDangBan}</strong><span>biến thể đang bán</span>
          </button>
          <button type="button" className={`canh-bao ${dieuKien.tinhTrang === 'SAP_HET' ? 'dang-chon' : ''}`}
            onClick={() => doiDieuKien({ tinhTrang: 'SAP_HET', sapXep: 'CON_LAI_TANG' })}>
            <strong>{tongQuan.soSapHet}</strong><span>cần nhập thêm (≤ {tongQuan.nguongCanhBao} chai)</span>
          </button>
          <button type="button" className={`nguy-hiem ${dieuKien.tinhTrang === 'HET_HANG' ? 'dang-chon' : ''}`}
            onClick={() => doiDieuKien({ tinhTrang: 'HET_HANG' })}>
            <strong>{tongQuan.soHetHang}</strong><span>hết hàng</span>
          </button>
        </div>
      )}

      {thongBao && <p className="thong-bao thanh-cong">{thongBao}</p>}
      {canhBao && <p className="thong-bao canh-bao">⚠ {canhBao}</p>}
      {loi && <p className="thong-bao loi">{loi}</p>}

      {phieu && (
        <div ref={khungPhieu}>
          {phieu.loai === 'CHIET' ? (
            <PhieuChiet key={`chiet-${phieu.dong?.bienTheId ?? ''}`} dong={phieu.dong}
              onDoiLoai={phieu.dong ? (loai) => moPhieu(phieu.dong, loai) : null}
              onXong={(data) => xongPhieu({ thongBao: data.thongBao, canhBao: data.canhBao.join(' · ') || null })}
              onHuy={() => setPhieu(null)} />
          ) : (
            <PhieuKho key={`${phieu.dong.bienTheId}-${phieu.loai}`} dong={phieu.dong} loaiBanDau={phieu.loai}
              onDoiLoai={(loai) => moPhieu(phieu.dong, loai)} onXong={xongPhieu} onHuy={() => setPhieu(null)} />
          )}
        </div>
      )}

      <form className="bo-loc" role="search"
        onSubmit={(e) => { e.preventDefault(); doiDieuKien({ tuKhoa: tuKhoa.trim() }) }}>
        <input type="search" placeholder="Tên sản phẩm, thương hiệu, SKU…" value={tuKhoa}
          onChange={(e) => setTuKhoa(e.target.value)} aria-label="Từ khóa" />
        <select value={dieuKien.tinhTrang} aria-label="Tình trạng"
          onChange={(e) => doiDieuKien({ tinhTrang: e.target.value })}>
          <option value="">Tất cả biến thể</option>
          {Object.entries(LOC_TINH_TRANG).map(([gt, ten]) => <option key={gt} value={gt}>{ten}</option>)}
        </select>
        <select value={dieuKien.sapXep} aria-label="Sắp xếp"
          onChange={(e) => doiDieuKien({ sapXep: e.target.value })}>
          <option value="TEN">Theo tên sản phẩm</option>
          <option value="CON_LAI_TANG">Ít hàng nhất trước</option>
        </select>
        <button type="submit">Tìm</button>
      </form>

      {!ketQua ? <p>Đang tải…</p> : (
        <>
          <p>{ketQua.tongSo} biến thể</p>
          <div className="bang-cuon">
            <table className="bang">
              <thead>
                <tr>
                  <th>Ảnh</th><th>Sản phẩm</th><th>SKU</th>
                  <th className="so" title="Số chai thật trong kho">Tồn thật</th>
                  <th className="so" title="Đang giữ cho đơn chưa giao">Đang giữ</th>
                  <th className="so" title="Tồn thật − đang giữ">Bán được</th>
                  <th>Tình trạng</th><th></th>
                </tr>
              </thead>
              <tbody>
                {ketQua.noiDung.length === 0 && <tr><td colSpan={8} className="trong">Không có biến thể nào</td></tr>}
                {ketQua.noiDung.map((d) => {
                  const tt = TINH_TRANG_TON[d.tinhTrang]
                  const dangMo = phieu?.dong?.bienTheId === d.bienTheId
                  return (
                    <tr key={d.bienTheId} className={dangMo ? 'dang-sua' : d.dangBan ? '' : 'mo'}>
                      <td>{d.anh ? <img className="anh-bang" src={d.anh} alt="" /> : '—'}</td>
                      <td>
                        {d.tenSanPham} <strong>{d.dungTichMl}ml</strong>
                        <small className="goi-y">{d.thuongHieu}</small>
                      </td>
                      <td>
                        <code>{d.sku}</code>
                        {d.chietTuSku && <small className="goi-y">Chiết từ {d.chietTuSku}</small>}
                      </td>
                      <td className="so">{d.tonThuc}</td>
                      <td className="so">{d.dangGiu}</td>
                      <td className="so"><strong>{d.conLai}</strong></td>
                      <td><span className={`nhan ${tt.mau}`}>{tt.ten}</span></td>
                      <td className="nhom-nut">
                        <button type="button" className="nut-phu" disabled={!!d.chietTuSku}
                          title={d.chietTuSku ? 'Hàng chiết: dùng phiếu chiết' : 'Lập phiếu nhập cho biến thể này'}
                          onClick={() => moPhieu(d, 'NHAP_KHO')}>Nhập</button>
                        <button type="button" className="nut-phu" onClick={() => moPhieu(d, 'KIEM_KE')}>Kiểm kê</button>
                        <button type="button" className="nut-phu nut-nguy-hiem"
                          onClick={() => moPhieu(d, 'HANG_HONG')}>Hỏng</button>
                        <Link className="nut-phu" to={`/quan-tri/kho/lich-su?bienTheId=${d.bienTheId}`}>Lịch sử</Link>
                      </td>
                    </tr>
                  )
                })}
              </tbody>
            </table>
          </div>
          <PhanTrang trang={ketQua.trang} tongTrang={ketQua.tongTrang}
            doiTrang={(trang) => doiDieuKien({ trang })} />
        </>
      )}
    </div>
  )
}

const RONG = { soLuong: '', lyDo: '' }

// Form một phiếu kho cho một biến thể: hàng hỏng (lý do, ảnh), kiểm kê (số đếm thực tế, lệch thì cần lý do).
// Chọn "Nhập kho" / "Chiết hàng" thì chuyển sang phiếu nhập nhiều dòng / phiếu chiết.
function PhieuKho({ dong, loaiBanDau, onDoiLoai, onXong, onHuy }) {
  const [loai, setLoai] = useState(loaiBanDau)
  const [f, setF] = useState(RONG)
  const [anh, setAnh] = useState(null)
  const [loi, setLoi] = useState({ thongBao: null, chiTiet: {} })
  const [dangGui, setDangGui] = useState(false)

  const doi = (truong) => (e) => setF({ ...f, [truong]: e.target.value })
  const doiLoai = (moi) => {
    if (moi === 'CHIET' || moi === 'NHAP_KHO') { onDoiLoai(moi); return }
    setLoai(moi)
    setF(RONG)
    setAnh(null)
    setLoi({ thongBao: null, chiTiet: {} })
  }

  const soNhap = f.soLuong === '' ? null : Number(f.soLuong)
  const lech = loai === 'KIEM_KE' && soNhap !== null ? soNhap - dong.tonThuc : null

  const gui = async (e) => {
    e.preventDefault()
    setDangGui(true)
    setLoi({ thongBao: null, chiTiet: {} })
    const duLieu = { bienTheId: dong.bienTheId, loai, soLuong: soNhap, lyDo: f.lyDo }
    try {
      let res
      if (loai === 'HANG_HONG' && anh) {
        const fd = new FormData()
        fd.append('phieu', new Blob([JSON.stringify(duLieu)], { type: 'application/json' }))
        fd.append('anh', anh)
        res = await axiosClient.post('/quan-tri/kho/phieu', fd)
      } else {
        res = await axiosClient.post('/quan-tri/kho/phieu', duLieu)
      }
      onXong(res.data)
    } catch (err) {
      setLoi(docLoi(err))
      setDangGui(false)
    }
  }

  const c = loi.chiTiet
  return (
    <form className="khung phieu-kho" onSubmit={gui} noValidate>
      <div className="tieu-de-trang">
        <h2>Phiếu {TEN_LOAI_PHIEU[loai].toLowerCase()}</h2>
        <div className="nhom-nut" role="group" aria-label="Loại phiếu">
          {Object.entries(TEN_LOAI_PHIEU).map(([gt, ten]) => (
            <button key={gt} type="button" className={gt === loai ? '' : 'nut-phu'} onClick={() => doiLoai(gt)}>
              {ten}
            </button>
          ))}
        </div>
      </div>
      <p className="goi-y">
        <strong>{dong.tenSanPham} {dong.dungTichMl}ml</strong> · SKU {dong.sku} · tồn thật <strong>{dong.tonThuc}</strong>
        {' '}· đang giữ cho đơn {dong.dangGiu} · bán được {dong.conLai}
      </p>
      {loi.thongBao && <p className="thong-bao loi">{loi.thongBao}</p>}
      {c.bienTheId && <p className="thong-bao loi">{c.bienTheId}</p>}

      {loai === 'HANG_HONG' && (
        <>
          <div className="luoi-2">
            <ONhap nhan={`Số chai hỏng * (tối đa ${dong.conLai})`} type="number" min="1" max={dong.conLai}
              value={f.soLuong} onChange={doi('soLuong')} loi={c.soLuong} autoFocus />
            <label className="o-nhap">
              <span>Ảnh chai hỏng (tùy chọn)</span>
              <input type="file" accept="image/jpeg,image/png,image/webp"
                onChange={(e) => setAnh(e.target.files?.[0] || null)} />
              {c.anh && <small className="loi">{c.anh}</small>}
            </label>
          </div>
          <ONhap nhan="Lý do hỏng *" nhieuDong rows={2} value={f.lyDo} onChange={doi('lyDo')} loi={c.lyDo}
            placeholder="VD: vỡ khi vận chuyển, rò nắp, mất tem…" />
          {dong.dangGiu > 0 && (
            <p className="goi-y">Chỉ trừ được phần chưa giữ cho đơn. Chai hỏng thuộc đơn đang giữ thì xử lý đơn trước.</p>
          )}
        </>
      )}

      {loai === 'KIEM_KE' && (
        <>
          <div className="luoi-2">
            <ONhap nhan="Số chai đếm được trên kệ *" type="number" min="0" value={f.soLuong} onChange={doi('soLuong')}
              loi={c.soLuong} autoFocus />
            <div className="o-nhap">
              <span>So với hệ thống ({dong.tonThuc} chai)</span>
              <p className={`lech ${lech === null ? '' : lech === 0 ? 'khop' : 'co-lech'}`}>
                {lech === null ? '—' : lech === 0 ? 'Khớp, không cần điều chỉnh' : `Lệch ${soCoDau(lech)} chai`}
              </p>
            </div>
          </div>
          {lech !== null && lech !== 0 && (
            <ONhap nhan="Lý do lệch *" nhieuDong rows={2} value={f.lyDo} onChange={doi('lyDo')} loi={c.lyDo}
              placeholder="VD: nhập thiếu phiếu, đếm nhầm lần trước, mất hàng…" />
          )}
        </>
      )}

      <div className="nhom-nut">
        <button type="submit" disabled={dangGui}>{dangGui ? 'Đang lưu…' : 'Lưu phiếu'}</button>
        <button type="button" className="nut-phu" onClick={onHuy}>Hủy</button>
      </div>
    </form>
  )
}

// Lát 13 (S19b) – phiếu chiết: chọn chai nguồn → các cỡ chiết gắn với nó (R26) → số chai mở, số ống thực tế từng cỡ.
// Số ống gợi ý (100 ml → 9 ống 10 ml) chỉ điền sẵn khi chai nguồn có đúng 1 cỡ chiết; nhiều cỡ thì NV tự nhập.
// Mở từ một dòng: dòng là chai nguồn hoặc hàng chiết thì chọn sẵn chai nguồn tương ứng.
function PhieuChiet({ dong, onDoiLoai, onXong, onHuy }) {
  const [dsNguon, setDsNguon] = useState(null)
  const [nguonId, setNguonId] = useState('')
  const [chiTiet, setChiTiet] = useState(null) // { nguon, coChiet: [{ bienThe, soOngMoiChai }] }
  const [soChai, setSoChai] = useState('1')
  const [soOng, setSoOng] = useState({}) // bienTheId -> chuỗi
  const [daSuaTay, setDaSuaTay] = useState(false)
  const [ghiChu, setGhiChu] = useState('')
  const [loi, setLoi] = useState({ thongBao: null, chiTiet: {} })
  const [dangGui, setDangGui] = useState(false)

  useEffect(() => {
    axiosClient.get('/quan-tri/kho/chai-nguon')
      .then(({ data }) => {
        setDsNguon(data)
        const chon = dong && data.find((n) => n.bienTheId === dong.bienTheId || n.sku === dong.chietTuSku)
        if (chon) setNguonId(String(chon.bienTheId))
      })
      .catch((err) => setLoi(docLoi(err)))
  }, [dong])

  useEffect(() => {
    setChiTiet(null)
    setSoOng({})
    setDaSuaTay(false)
    if (!nguonId) return
    axiosClient.get(`/quan-tri/kho/chiet/${nguonId}`)
      .then(({ data }) => setChiTiet(data))
      .catch((err) => setLoi(docLoi(err)))
  }, [nguonId])

  const coChiet = chiTiet?.coChiet || []
  const motCo = coChiet.length === 1
  const nChai = Number(soChai) || 0
  // Một cỡ chiết, NV chưa tự sửa: số ống = gợi ý mỗi chai × số chai mở
  const giaTriOng = (c) => {
    const id = c.bienThe.bienTheId
    if (motCo && !daSuaTay) return nChai > 0 ? String(c.soOngMoiChai * nChai) : ''
    return soOng[id] ?? ''
  }
  const mlMo = chiTiet ? nChai * chiTiet.nguon.dungTichMl : 0
  const tongOng = coChiet.reduce((t, c) => t + (Number(giaTriOng(c)) || 0), 0)
  const tongMl = coChiet.reduce((t, c) => t + (Number(giaTriOng(c)) || 0) * c.bienThe.dungTichMl, 0)
  const vuot = chiTiet && tongMl > mlMo

  const gui = async (e) => {
    e.preventDefault()
    if (!chiTiet) {
      setLoi({ thongBao: 'Vui lòng chọn chai nguồn', chiTiet: {} })
      return
    }
    setDangGui(true)
    setLoi({ thongBao: null, chiTiet: {} })
    try {
      const { data } = await axiosClient.post('/quan-tri/kho/phieu-chiet', {
        bienTheNguonId: Number(nguonId),
        soChai: soChai === '' ? null : Number(soChai),
        muc: coChiet.map((c) => ({ bienTheId: c.bienThe.bienTheId, soOng: Number(giaTriOng(c)) || 0 })),
        ghiChu,
      })
      onXong(data)
    } catch (err) {
      setLoi(docLoi(err))
      setDangGui(false)
    }
  }

  const c = loi.chiTiet
  const nguon = chiTiet?.nguon
  return (
    <form className="khung phieu-kho" onSubmit={gui} noValidate>
      <div className="tieu-de-trang">
        <h2>Phiếu chiết hàng</h2>
        {onDoiLoai && (
          <div className="nhom-nut" role="group" aria-label="Loại phiếu">
            {Object.entries(TEN_LOAI_PHIEU).map(([gt, ten]) => (
              <button key={gt} type="button" className={gt === 'CHIET' ? '' : 'nut-phu'}
                onClick={() => gt !== 'CHIET' && onDoiLoai(gt)}>
                {ten}
              </button>
            ))}
          </div>
        )}
      </div>
      <p className="goi-y">
        Mở chai gốc của cửa hàng để chiết ra ống nhỏ: chai nguồn bị trừ (không tính là bán hay hỏng), hàng chiết được cộng
        theo số ống làm ra thực tế.
      </p>
      {loi.thongBao && <p className="thong-bao loi">{loi.thongBao}</p>}

      {dsNguon && dsNguon.length === 0 ? (
        <p className="thong-bao canh-bao">
          Chưa có chai nguồn nào. Vào <Link to="/quan-tri/san-pham">Sản phẩm</Link>, mở sản phẩm hàng chiết và chọn ô
          {' '}“Chiết từ” ở từng biến thể chiết trước.
        </p>
      ) : (
        <>
          <div className="luoi-2">
            <ONhap nhan="Chai nguồn *" value={nguonId} onChange={(e) => setNguonId(e.target.value)}
              chonTrong={dsNguon ? '— Chọn chai nguồn —' : 'Đang tải…'} loi={c.bienTheNguonId}
              luaChon={(dsNguon || []).map((n) => ({
                giaTri: String(n.bienTheId),
                nhan: `${n.tenSanPham} ${n.dungTichMl}ml (${n.sku}) – bán được ${n.conLai}`,
              }))} />
            <ONhap nhan={`Số chai mở *${nguon ? ` (tối đa ${nguon.conLai})` : ''}`} type="number" min="1"
              max={nguon?.conLai} value={soChai} onChange={(e) => setSoChai(e.target.value)} loi={c.soChai} />
          </div>
          {nguon && (
            <p className="goi-y">
              <strong>{nguon.tenSanPham} {nguon.dungTichMl}ml</strong> · tồn thật {nguon.tonThuc} · đang giữ cho đơn
              {' '}{nguon.dangGiu} · bán được {nguon.conLai}. Chai đang giữ cho đơn không được mở.
            </p>
          )}

          {chiTiet && (coChiet.length === 0 ? (
            <p className="thong-bao canh-bao">Chai này chưa có cỡ chiết nào gắn vào.</p>
          ) : (
            <>
              <div className="bang-cuon">
                <table className="bang">
                  <thead>
                    <tr>
                      <th>Cỡ chiết</th><th>SKU</th><th className="so">Tồn thật</th>
                      <th className="so">{motCo ? 'Gợi ý / chai' : ''}</th><th>Số ống làm ra *</th>
                    </tr>
                  </thead>
                  <tbody>
                    {coChiet.map((co, i) => (
                      <tr key={co.bienThe.bienTheId}>
                        <td>{co.bienThe.tenSanPham} <strong>{co.bienThe.dungTichMl}ml</strong></td>
                        <td><code>{co.bienThe.sku}</code></td>
                        <td className="so">{co.bienThe.tonThuc}</td>
                        <td className="so">{motCo ? co.soOngMoiChai : ''}</td>
                        <td>
                          <input type="number" min="0" value={giaTriOng(co)} aria-label={`Số ống ${co.bienThe.dungTichMl}ml`}
                            onChange={(e) => {
                              const moi = {}
                              coChiet.forEach((k) => { moi[k.bienThe.bienTheId] = giaTriOng(k) })
                              moi[co.bienThe.bienTheId] = e.target.value
                              setSoOng(moi)
                              setDaSuaTay(true)
                            }} />
                          {c[`muc[${i}].bienTheId`] && <small className="loi">{c[`muc[${i}].bienTheId`]}</small>}
                          {c[`muc[${i}].soOng`] && <small className="loi">{c[`muc[${i}].soOng`]}</small>}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
              <p className={`lech ${vuot ? 'co-lech' : tongOng > 0 ? 'khop' : ''}`}>
                {tongOng} ống · {tongMl} ml / {mlMo} ml của {nChai} chai
                {vuot ? ' – vượt dung tích chai mở' : tongMl < mlMo && tongOng > 0 ? ` · hao hụt ${mlMo - tongMl} ml` : ''}
              </p>
              {c.muc && <p className="thong-bao loi">{c.muc}</p>}
            </>
          ))}

          <ONhap nhan="Ghi chú (hao hụt, đổ vỡ khi chiết…)" value={ghiChu} onChange={(e) => setGhiChu(e.target.value)}
            loi={c.ghiChu} />
        </>
      )}

      <div className="nhom-nut">
        <button type="submit" disabled={dangGui || !chiTiet || coChiet.length === 0}>
          {dangGui ? 'Đang lưu…' : 'Lưu phiếu chiết'}
        </button>
        <button type="button" className="nut-phu" onClick={onHuy}>Hủy</button>
      </div>
    </form>
  )
}
