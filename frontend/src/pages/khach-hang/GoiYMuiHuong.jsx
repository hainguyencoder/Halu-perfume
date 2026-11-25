import { useEffect, useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import axiosClient from '../../api/axiosClient.js'
import TheSanPham from '../../components/TheSanPham.jsx'
import DuongDan from '../../components/DuongDan.jsx'
import { DANH_CHO, DIP_DUNG, MUI_HUONG, NGAN_SACH } from '../../utils/noiDung.js'
import { docLoi } from '../../utils/loi.js'
import anhUuDai from '../../assets/trang-chu/uu-dai.webp'

// Gợi ý mùi hương (UC02, S4): khách trả lời 4 câu hỏi → backend đổi thành bộ lọc (giới tính, nồng độ, nhóm hương)
// và trả danh sách hợp nhất kèm lý do. Câu trả lời nằm trên URL để gửi link cho bạn bè / quay lại được.
// Không có trong Figma (UI-2): dựng theo cùng bộ màu, tiêu đề nhấn, số thứ tự 01–04 như trang Dịch vụ.
export default function GoiYMuiHuong() {
  const [thamSo, setThamSo] = useSearchParams()
  const daTraLoi = thamSo.has('xong')
  const [traLoi, setTraLoi] = useState(() => ({
    gioiTinh: thamSo.get('gioiTinh') || '',
    dip: thamSo.get('dip') || '',
    muiHuong: thamSo.getAll('muiHuong'),
    giaDen: thamSo.get('giaDen') || '',
  }))
  const [ketQua, setKetQua] = useState(null)
  const [loi, setLoi] = useState(null)

  useEffect(() => {
    if (!daTraLoi) { setKetQua(null); return }
    let huy = false
    setKetQua(null)
    setLoi(null)
    const p = new URLSearchParams()
    for (const k of ['gioiTinh', 'dip', 'giaDen']) if (thamSo.get(k)) p.set(k, thamSo.get(k))
    thamSo.getAll('muiHuong').forEach((m) => p.append('muiHuong', m))
    axiosClient.get(`/goi-y?${p}`)
      .then(({ data }) => { if (!huy) setKetQua(data) })
      .catch((err) => { if (!huy) setLoi(docLoi(err).thongBao) })
    return () => { huy = true }
  }, [thamSo, daTraLoi])

  const doiMui = (m) => setTraLoi((t) => ({
    ...t,
    muiHuong: t.muiHuong.includes(m) ? t.muiHuong.filter((x) => x !== m) : [...t.muiHuong, m],
  }))

  const xemGoiY = (e) => {
    e.preventDefault()
    const p = new URLSearchParams()
    if (traLoi.gioiTinh) p.set('gioiTinh', traLoi.gioiTinh)
    if (traLoi.dip) p.set('dip', traLoi.dip)
    traLoi.muiHuong.forEach((m) => p.append('muiHuong', m))
    if (traLoi.giaDen) p.set('giaDen', traLoi.giaDen)
    p.set('xong', '1')
    setThamSo(p)
    window.scrollTo({ top: 0, behavior: 'smooth' })
  }

  const lamLai = () => {
    setThamSo(new URLSearchParams())
    window.scrollTo({ top: 0, behavior: 'smooth' })
  }

  if (daTraLoi) {
    return (
      <div className="trang-goi-y">
        <DuongDan muc={[{ nhan: 'Gợi ý mùi hương', den: '/goi-y' }, { nhan: 'Kết quả' }]} />
        <header className="dsp-dau">
          <h1>Mùi hương dành cho bạn</h1>
        </header>
        {loi && <p className="thong-bao loi">{loi}</p>}
        {!ketQua && !loi && <p className="trong">Đang tìm mùi hợp với bạn…</p>}
        {ketQua && (
          <>
            <div className="gy-tieu-chi">
              {ketQua.tieuChi.length > 0 && (
                <>
                  <span>Theo lựa chọn của bạn:</span>
                  <ul className="tieu-chi">
                    {ketQua.tieuChi.map((t) => <li key={t}>{t}</li>)}
                  </ul>
                </>
              )}
              <button type="button" className="nut-phu" onClick={lamLai}>Trả lời lại</button>
            </div>
            {!ketQua.khopDayDu && ketQua.sanPham.length > 0 && (
              <p className="thong-bao canh-bao">
                Cửa hàng chưa có mùi đúng nhóm hương bạn chọn trong tầm giá này. Dưới đây là những chai gần nhất với các lựa chọn còn lại.
              </p>
            )}
            {ketQua.sanPham.length === 0 ? (
              <div className="dsp-trong">
                <p>Chưa tìm được sản phẩm phù hợp (có thể do ngân sách).</p>
                <div className="nhom-nut">
                  <button type="button" className="nut-phu" onClick={lamLai}>Trả lời lại</button>
                  <Link to="/san-pham" className="nut">Xem tất cả sản phẩm</Link>
                </div>
              </div>
            ) : (
              <div className="luoi-san-pham">
                {ketQua.sanPham.map((g) => (
                  <div key={g.sanPham.id} className="o-goi-y">
                    <TheSanPham sanPham={g.sanPham} />
                    {g.lyDo.length > 0 && (
                      <ul className="ly-do-goi-y" aria-label="Vì sao hợp với bạn">
                        {g.lyDo.slice(0, 3).map((l) => <li key={l}>{l}</li>)}
                      </ul>
                    )}
                  </div>
                ))}
              </div>
            )}
          </>
        )}
      </div>
    )
  }

  const soCauDaChon = [traLoi.gioiTinh, traLoi.dip, traLoi.muiHuong.length, traLoi.giaDen].filter(Boolean).length

  return (
    <form className="trang-goi-y" onSubmit={xemGoiY}>
      <DuongDan muc={[{ nhan: 'Gợi ý mùi hương' }]} />

      <header className="gy-dau tran-vien" style={{ '--anh-nen': `url(${anhUuDai})` }}>
        <div className="gy-dau-chu">
          <p className="nhan-uu-dai">4 câu hỏi · khoảng 1 phút</p>
          <h1>Tìm mùi hương hợp với bạn</h1>
          <p>Trả lời vài câu hỏi ngắn, HALU sẽ gợi ý những chai phù hợp nhất. Câu nào chưa chắc có thể bỏ qua.</p>
        </div>
      </header>

      <CauHoi so="01" cauHoi="Bạn tìm nước hoa cho ai?">
        {DANH_CHO.map((d) => (
          <LuaChon key={d.giaTri || 'tat-ca'} kieu="radio" ten="gioiTinh" nhan={d.nhan}
            chon={traLoi.gioiTinh === d.giaTri} doi={() => setTraLoi({ ...traLoi, gioiTinh: d.giaTri })} />
        ))}
      </CauHoi>

      <CauHoi so="02" cauHoi="Bạn thường dùng vào dịp nào?">
        {DIP_DUNG.map((d) => (
          <LuaChon key={d.giaTri} kieu="radio" ten="dip" nhan={d.nhan} moTa={d.moTa}
            chon={traLoi.dip === d.giaTri} doi={() => setTraLoi({ ...traLoi, dip: d.giaTri })} />
        ))}
      </CauHoi>

      <CauHoi so="03" cauHoi="Bạn thích mùi nào?" ghiChu="Chọn một hoặc nhiều">
        {MUI_HUONG.map((m) => (
          <LuaChon key={m.giaTri} kieu="checkbox" nhan={m.nhan} moTa={m.moTa}
            chon={traLoi.muiHuong.includes(m.giaTri)} doi={() => doiMui(m.giaTri)} />
        ))}
      </CauHoi>

      <CauHoi so="04" cauHoi="Ngân sách cho một chai?">
        {NGAN_SACH.map((n) => (
          <LuaChon key={n.giaTri || 'khong'} kieu="radio" ten="giaDen" nhan={n.nhan}
            chon={traLoi.giaDen === n.giaTri} doi={() => setTraLoi({ ...traLoi, giaDen: n.giaTri })} />
        ))}
      </CauHoi>

      <div className="gy-gui">
        <button type="submit" className="nut nut-lon">Xem gợi ý</button>
        <span className="goi-y">Đã trả lời {soCauDaChon} / 4 câu</span>
      </div>
    </form>
  )
}

function CauHoi({ so, cauHoi, ghiChu, children }) {
  return (
    <fieldset className="gy-cau">
      <legend>
        <span className="gy-so" aria-hidden="true">{so}</span>
        <span>{cauHoi}{ghiChu && <small>{ghiChu}</small>}</span>
      </legend>
      <div className="lua-chon-goi-y">{children}</div>
    </fieldset>
  )
}

function LuaChon({ kieu, ten, nhan, moTa, chon, doi }) {
  return (
    <label className={`o-chon gy-o ${chon ? 'dang-chon' : ''}`}>
      <input type={kieu} name={ten} checked={chon} onChange={doi} />
      <span>{nhan}{moTa && <small>{moTa}</small>}</span>
    </label>
  )
}
