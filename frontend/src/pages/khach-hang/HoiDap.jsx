import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import axiosClient from '../../api/axiosClient.js'
import DuongDan from '../../components/DuongDan.jsx'
import NoiDungBaiViet from '../../components/NoiDungBaiViet.jsx'
import { TimKiem } from '../../components/BieuTuong.jsx'
import { docLoi } from '../../utils/loi.js'
import { useTieuDeTab } from '../../utils/baiViet.js'
import KhungCho from '../../components/KhungCho.jsx'

// Bỏ dấu để lọc câu hỏi không phân biệt dấu ("doi tra" khớp "đổi trả")
const boDau = (s) => s.normalize('NFD').replace(/[̀-ͯ]/g, '').replace(/đ/g, 'd').replace(/Đ/g, 'D').toLowerCase()

// Câu hỏi thường gặp (UC15; không có trong Figma, dựng theo bộ giao diện UI-4): mỗi bài FAQ là một câu hỏi,
// bấm để mở câu trả lời; ô lọc tìm ngay trong câu hỏi + câu trả lời.
export default function HoiDap() {
  const [ds, setDs] = useState(null)
  const [loi, setLoi] = useState(null)
  const [loc, setLoc] = useState('')
  useTieuDeTab('Câu hỏi thường gặp')

  useEffect(() => {
    axiosClient.get('/bai-viet/hoi-dap')
      .then(({ data }) => setDs(data))
      .catch((err) => setLoi(docLoi(err).thongBao))
  }, [])

  const tu = boDau(loc.trim())
  const hien = ds?.filter((c) => !tu || boDau(`${c.tieuDe} ${c.noiDung}`).includes(tu))

  return (
    <div className="trang-hoi-dap">
      <DuongDan muc={[{ nhan: 'Hỏi đáp' }]} />
      <h1 className="bv-tieu-de-lon">Câu hỏi thường gặp</h1>
      <p className="hd-mo-dau">Những thắc mắc khách hàng hay gửi tới HALU về đặt hàng, thanh toán, giao hàng và đổi trả.</p>

      {ds?.length > 0 && (
        <label className="tt-o-tim hd-o-loc">
          <input type="search" value={loc} onChange={(e) => setLoc(e.target.value)}
            placeholder="Tìm câu hỏi, ví dụ: đổi trả" aria-label="Tìm câu hỏi" />
          <TimKiem co={22} />
        </label>
      )}

      {loi && <p className="thong-bao loi">{loi}</p>}
      {!ds && !loi && <KhungCho kieu="chu" soLuong={5} />}
      {ds?.length === 0 && <p className="trong">Chưa có câu hỏi nào.</p>}
      {hien?.length === 0 && ds.length > 0 && <p className="trong" aria-live="polite">Không có câu hỏi nào khớp “{loc.trim()}”.</p>}

      {hien?.length > 0 && (
        <div className="ds-hoi-dap">
          {hien.map((c) => (
            <details key={c.id}>
              <summary>{c.tieuDe}</summary>
              <NoiDungBaiViet noiDung={c.noiDung} />
            </details>
          ))}
        </div>
      )}

      <section className="hd-cuoi">
        <h2>Chưa tìm thấy câu trả lời?</h2>
        <p>Xem các dịch vụ của HALU, hoặc để HALU gợi ý mùi hương hợp với bạn.</p>
        <div className="nhom-nut">
          <Link to="/goi-y" className="nut nut-lon">Gợi ý mùi hương</Link>
          <Link to="/dich-vu" className="nut-phu nut-lon">Dịch vụ của HALU</Link>
        </div>
      </section>
    </div>
  )
}
