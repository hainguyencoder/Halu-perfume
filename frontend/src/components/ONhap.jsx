// Một ô nhập có nhãn và dòng lỗi bên dưới.
// nhieuDong = ô nhập nhiều dòng (textarea); luaChon = [{ giaTri, nhan }] thì thành ô chọn (select).
export default function ONhap({ nhan, loi, nhieuDong, luaChon, chonTrong, ...props }) {
  let o
  if (luaChon) {
    o = (
      <select {...props}>
        {chonTrong !== undefined && <option value="">{chonTrong}</option>}
        {luaChon.map((lc) => (
          <option key={lc.giaTri} value={lc.giaTri}>{lc.nhan}</option>
        ))}
      </select>
    )
  } else if (nhieuDong) {
    o = <textarea rows={5} {...props} />
  } else {
    o = <input {...props} />
  }
  return (
    <label className="o-nhap">
      <span>{nhan}</span>
      {o}
      {loi && <small className="loi">{loi}</small>}
    </label>
  )
}
