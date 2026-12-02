import { useCallback, useEffect, useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import axiosClient from '../../api/axiosClient.js'
import PhanTrang from '../../components/PhanTrang.jsx'
import { dinhDangThoiGian } from '../../utils/kho.js'
import { KENH_BAN, giayConLai, tenDonViThu } from '../../utils/donHang.js'
import { docLoi } from '../../utils/loi.js'
import { dinhDangTien } from '../../utils/sanPham.js'
import { useHopThoai } from '../../store/HopThoaiContext.jsx'

// Đối soát thanh toán (UC19, sơ đồ S17) – NV bán hàng, chủ cửa hàng.
// Chuyển khoản: dò sao kê theo nội dung (= mã đơn), nhập số tiền đã vào → khớp thì ghi Đã thanh toán và tự xác nhận đơn.
// COD: đối chiếu bảng kê của đơn vị vận chuyển / tiền két tại quầy → khớp thì ghi Đã đối soát.
// Nhập nhiều đơn rồi bấm "Đối soát" một lượt; đơn lệch giữ nguyên và được liệt kê kèm lý do.
export default function DoiSoat() {
  const { xacNhan } = useHopThoai()
  const [params, setParams] = useSearchParams()
  const loai = params.get('loai') === 'COD' ? 'COD' : 'CHUYEN_KHOAN'
  const donVi = params.get('donVi') || ''
  const tuKhoaUrl = params.get('tuKhoa') || ''
  const trang = Number(params.get('trang')) || 0

  const [tongQuan, setTongQuan] = useState(null)
  const [ds, setDs] = useState(null)
  const [loi, setLoi] = useState(null)
  const [tuKhoa, setTuKhoa] = useState(tuKhoaUrl)
  const [nhap, setNhap] = useState({}) // { [donHangId]: { soTien, maGD } }
  const [ketQua, setKetQua] = useState(null)
  const [dangGui, setDangGui] = useState(false)

  const tai = useCallback(() => {
    const p = { loai, trang, kichThuoc: 50 }
    if (donVi && loai === 'COD') p.donVi = donVi
    if (tuKhoaUrl) p.tuKhoa = tuKhoaUrl
    axiosClient.get('/quan-tri/doi-soat', { params: p })
      .then(({ data }) => { setDs(data); setLoi(null) })
      .catch((err) => setLoi(docLoi(err).thongBao))
    axiosClient.get('/quan-tri/doi-soat/tong-quan').then(({ data }) => setTongQuan(data)).catch(() => {})
  }, [loai, donVi, tuKhoaUrl, trang])

  useEffect(() => { tai() }, [tai])

  const doi = (moi) => {
    const tron = { loai, donVi, tuKhoa: tuKhoaUrl, trang: 0, ...moi }
    const p = {}
    if (tron.loai === 'COD') p.loai = 'COD'
    if (tron.loai === 'COD' && tron.donVi) p.donVi = tron.donVi
    if (tron.tuKhoa) p.tuKhoa = tron.tuKhoa
    if (tron.trang) p.trang = String(tron.trang)
    setParams(p)
  }

  const doiLoai = (l) => { setNhap({}); setKetQua(null); doi({ loai: l, donVi: '' }) }
  const datNhap = (id, k, v) => setNhap((n) => ({ ...n, [id]: { soTien: '', maGD: '', ...n[id], [k]: v } }))

  const dong = ds ? ds.noiDung.filter((d) => nhap[d.donHangId]?.soTien !== undefined && nhap[d.donHangId].soTien !== '') : []
  const tongNhap = dong.reduce((a, d) => a + Number(nhap[d.donHangId].soTien), 0)

  const doiSoat = async () => {
    if (dong.length === 0) return
    if (!(await xacNhan({ tieuDe: 'Xác nhận đối soát?', noiDung: `Đối soát ${dong.length} đơn, tổng nhập ${dinhDangTien(tongNhap)}.`, nutDongY: 'Đối soát' }))) return
    setDangGui(true)
    setLoi(null)
    try {
      const { data } = await axiosClient.post('/quan-tri/doi-soat', {
        dong: dong.map((d) => ({
          donHangId: d.donHangId,
          soTienNhan: Number(nhap[d.donHangId].soTien),
          maGiaoDich: nhap[d.donHangId].maGD?.trim() || null,
        })),
      })
      setKetQua(data)
      // Đơn khớp biến khỏi danh sách: bỏ ô nhập của chúng, giữ ô của đơn lệch để sửa
      setNhap((n) => {
        const con = { ...n }
        for (const k of data.khop) delete con[k.donHangId]
        return con
      })
      tai()
    } catch (err) {
      setLoi(docLoi(err).thongBao)
    } finally {
      setDangGui(false)
    }
  }

  const ck = loai === 'CHUYEN_KHOAN'

  return (
    <div className="trang-quan-tri">
      <h1>Đối soát thanh toán</h1>
      <p className="goi-y">
        {ck
          ? 'Mở sao kê ngân hàng, tìm giao dịch có nội dung là mã đơn, nhập số tiền thực nhận. Khớp đúng số thì đơn được ghi Đã thanh toán và tự xác nhận.'
          : 'Đối chiếu bảng kê COD của đơn vị vận chuyển (hoặc tiền két tại quầy), nhập số tiền thực nhận cho từng đơn. Khớp đúng số thì ghi Đã đối soát.'}
      </p>

      {tongQuan && (
        <div className="the-so-lieu">
          <button type="button" className={ck ? 'dang-chon' : ''} onClick={() => doiLoai('CHUYEN_KHOAN')}>
            <strong>{tongQuan.soChuyenKhoan}</strong>
            <span>Chuyển khoản chờ xác nhận · {dinhDangTien(tongQuan.tienChuyenKhoan)}</span>
          </button>
          <button type="button" className={!ck ? 'dang-chon' : ''} onClick={() => doiLoai('COD')}>
            <strong>{tongQuan.soCod}</strong>
            <span>COD chờ đối soát · {dinhDangTien(tongQuan.tienCod)}</span>
          </button>
        </div>
      )}

      {!ck && tongQuan && tongQuan.codTheoDonVi.length > 0 && (
        <div className="the-trang-thai" role="tablist" aria-label="Đơn vị thu tiền">
          <button type="button" role="tab" aria-selected={!donVi} className={!donVi ? 'dang-chon' : ''} onClick={() => doi({ donVi: '' })}>
            Tất cả<span>{tongQuan.soCod}</span>
          </button>
          {tongQuan.codTheoDonVi.map((n) => (
            <button key={n.donVi} type="button" role="tab" aria-selected={donVi === n.donVi}
              className={donVi === n.donVi ? 'dang-chon' : ''} onClick={() => doi({ donVi: n.donVi })}
              title={dinhDangTien(n.tongTien)}>
              {tenDonViThu(n.donVi)}<span>{n.soDon}</span>
            </button>
          ))}
        </div>
      )}

      <form className="bo-loc" onSubmit={(e) => { e.preventDefault(); doi({ tuKhoa: tuKhoa.trim() }) }}>
        <input type="search" placeholder={ck ? 'Mã đơn / nội dung CK, tên, SĐT' : 'Mã đơn, mã vận đơn, tên, SĐT'}
          value={tuKhoa} onChange={(e) => setTuKhoa(e.target.value)} />
        <button type="submit">Tìm</button>
      </form>

      {loi && <p className="thong-bao loi">{loi}</p>}
      {ketQua && <KetQua kq={ketQua} onDong={() => setKetQua(null)} />}

      {!ds ? <p>Đang tải…</p> : (
        <>
          <div className="bang-cuon">
            <table className="bang bang-doi-soat">
              <thead>
                <tr>
                  <th>{ck ? 'Mã đơn = nội dung CK' : 'Mã đơn'}</th>
                  <th>Người nhận</th>
                  <th>{ck ? 'Đặt lúc / hạn' : 'Thu tiền'}</th>
                  <th className="so">Cần nhận</th>
                  <th>Thực nhận (₫)</th>
                  <th>{ck ? 'Mã giao dịch' : 'Mã bảng kê / phiếu thu'}</th>
                </tr>
              </thead>
              <tbody>
                {ds.noiDung.length === 0 && (
                  <tr><td colSpan={6} className="trong">{ck ? 'Không có đơn nào chờ chuyển khoản' : 'Không có tiền COD nào chờ đối soát'}</td></tr>
                )}
                {ds.noiDung.map((d) => {
                  const n = nhap[d.donHangId] || { soTien: '', maGD: '' }
                  const lech = n.soTien !== '' && Number(n.soTien) !== d.soTien
                  const quaHan = ck && d.hanThanhToan && giayConLai(d.hanThanhToan) <= 0
                  return (
                    <tr key={d.donHangId} className={n.soTien === '' ? '' : lech ? 'dong-lech' : 'dong-khop'}>
                      <td>
                        <Link to={`/quan-tri/don-hang/${d.donHangId}`}><code>{d.noiDungCK || d.maDon}</code></Link>
                        <small className="goi-y">{KENH_BAN[d.kenh]}</small>
                      </td>
                      <td>{d.nguoiNhan}<small className="goi-y">{d.sdtNhan}</small></td>
                      <td className="khong-xuong-dong">
                        {ck ? (
                          <>
                            {dinhDangThoiGian(d.ngayDat)}
                            <small className={quaHan ? 'loi' : 'goi-y'}>{quaHan ? 'Đã quá hạn ' : 'Hạn '}{dinhDangThoiGian(d.hanThanhToan)}</small>
                          </>
                        ) : (
                          <>
                            {tenDonViThu(d.donVi)}{d.maVanDon && <> · <code>{d.maVanDon}</code></>}
                            {d.trangThai === 'DANG_GIAO'
                              ? <small className="goi-y">Đang giao, khách chưa xác nhận – đối soát khớp thì đơn ghi Đã nhận hàng</small>
                              : <small className="goi-y">{d.thoiGianThu ? dinhDangThoiGian(d.thoiGianThu) : '—'}</small>}
                          </>
                        )}
                      </td>
                      <td className="so"><strong>{dinhDangTien(d.soTien)}</strong></td>
                      <td>
                        <span className="o-tien-nhan">
                          <input type="number" min="0" step="1000" inputMode="numeric" aria-label={`Thực nhận đơn ${d.maDon}`}
                            value={n.soTien} onChange={(e) => datNhap(d.donHangId, 'soTien', e.target.value)} />
                          <button type="button" className="nut-phu" title="Điền đúng số cần nhận"
                            onClick={() => datNhap(d.donHangId, 'soTien', String(d.soTien))}>Đủ</button>
                        </span>
                        {lech && (
                          <small className="loi">{Number(n.soTien) < d.soTien ? 'Thiếu ' : 'Thừa '}{dinhDangTien(Math.abs(Number(n.soTien) - d.soTien))}</small>
                        )}
                      </td>
                      <td>
                        <input type="text" maxLength={100} aria-label={`Mã giao dịch đơn ${d.maDon}`} value={n.maGD}
                          onChange={(e) => datNhap(d.donHangId, 'maGD', e.target.value)} />
                      </td>
                    </tr>
                  )
                })}
              </tbody>
            </table>
          </div>
          <PhanTrang trang={ds.trang} tongTrang={ds.tongTrang} doiTrang={(t) => doi({ trang: t })} />

          <div className="thanh-luu nhom-nut">
            <button type="button" disabled={dangGui || dong.length === 0} onClick={doiSoat}>
              {dangGui ? 'Đang đối soát…' : `Đối soát ${dong.length} đơn đã nhập`}
            </button>
            {dong.length > 0 && <span className="goi-y">Tổng thực nhận đã nhập: <strong>{dinhDangTien(tongNhap)}</strong></span>}
          </div>
        </>
      )}
    </div>
  )
}

// Kết quả một lượt: đơn khớp (đã ghi nhận) và đơn lệch / không làm được kèm lý do
function KetQua({ kq, onDong }) {
  return (
    <section className="khung ket-qua-doi-soat">
      <div className="tieu-de-trang">
        <h2>Kết quả đối soát</h2>
        <button type="button" className="nut-phu" onClick={onDong}>Đóng</button>
      </div>
      {kq.khop.length > 0 && (
        <div className="thong-bao thanh-cong">
          <p>Khớp {kq.khop.length} đơn, đã ghi nhận {dinhDangTien(kq.tongDaKhop)}:</p>
          <ul>{kq.khop.map((d) => <li key={d.donHangId}><code>{d.maDon}</code> · {dinhDangTien(d.soTienCan)}</li>)}</ul>
        </div>
      )}
      {kq.lech.length > 0 && (
        <div className="thong-bao canh-bao">
          <p>{kq.lech.length} đơn lệch / chưa ghi nhận (giữ nguyên, kiểm tra lại với khách hoặc đơn vị vận chuyển):</p>
          <ul>
            {kq.lech.map((d, i) => (
              <li key={`${d.donHangId}-${i}`}>
                {d.maDon ? <Link to={`/quan-tri/don-hang/${d.donHangId}`}><code>{d.maDon}</code></Link> : `Đơn #${d.donHangId}`}: {d.lyDo}
              </li>
            ))}
          </ul>
        </div>
      )}
    </section>
  )
}
