import { tachKhoi } from '../utils/baiViet.js'

// Hiện nội dung bài viết dạng chữ thường (không dùng HTML, nên không lo chèn mã độc):
// - đoạn văn cách nhau bằng dòng trống
// - dòng bắt đầu "## " là tiêu đề mục, "### " là tiêu đề nhỏ
// - các dòng bắt đầu "- " liền nhau là danh sách gạch đầu dòng
// - dòng "---" là đường kẻ ngăn
// Truyền `noiDung` (chuỗi) hoặc `khoi` (đã tách bằng tachKhoi / chiaMuc).
export default function NoiDungBaiViet({ noiDung, khoi, className = '' }) {
  const ds = khoi || tachKhoi(noiDung)
  return (
    <div className={`noi-dung-bai ${className}`.trim()}>
      {ds.map((k, i) => {
        if (k.loai === 'h2') return <h2 key={i}>{k.dong[0]}</h2>
        if (k.loai === 'h3') return <h3 key={i}>{k.dong[0]}</h3>
        if (k.loai === 'hr') return <hr key={i} />
        if (k.loai === 'ul') return <ul key={i}>{k.dong.map((d, j) => <li key={j}>{d}</li>)}</ul>
        return (
          <p key={i}>
            {k.dong.map((d, j) => <span key={j}>{j > 0 && <br />}{d}</span>)}
          </p>
        )
      })}
    </div>
  )
}
