import { createContext, useContext, useEffect, useState } from 'react'
import axiosClient from '../api/axiosClient.js'
import { useAuth } from './AuthContext.jsx'
import { docLoi } from '../utils/loi.js'

// Danh sách id sản phẩm đã thích (sơ đồ S5), để mọi trái tim trên trang tô đúng màu.
// Chỉ có khi đã đăng nhập; khách vãng lai bấm trái tim thì được mời đăng nhập.
const YeuThichContext = createContext(null)

export function YeuThichProvider({ children }) {
  const { phien } = useAuth()
  const daDangNhap = !!phien // token nằm trong cookie HttpOnly (lát 1 nâng cấp bảo mật)
  const [dsId, setDsId] = useState(() => new Set())

  useEffect(() => {
    let huy = false
    if (!daDangNhap) {
      setDsId(new Set())
      return undefined
    }
    axiosClient.get('/yeu-thich/id')
      .then(({ data }) => { if (!huy) setDsId(new Set(data)) })
      .catch(() => {})
    return () => { huy = true }
  }, [daDangNhap])

  const daThich = (sanPhamId) => dsId.has(sanPhamId)

  // Bấm trái tim: chưa thích thì thích, đã thích thì bỏ. Trả về trạng thái mới.
  const doi = async (sanPhamId) => {
    const thichMoi = !dsId.has(sanPhamId)
    try {
      const { data } = thichMoi
        ? await axiosClient.put(`/yeu-thich/${sanPhamId}`)
        : await axiosClient.delete(`/yeu-thich/${sanPhamId}`)
      setDsId((cu) => {
        const moi = new Set(cu)
        if (data.daThich) moi.add(sanPhamId)
        else moi.delete(sanPhamId)
        return moi
      })
      return data.daThich
    } catch (err) {
      throw new Error(docLoi(err).thongBao)
    }
  }

  return (
    <YeuThichContext.Provider value={{ daThich, doi, soLuong: dsId.size }}>
      {children}
    </YeuThichContext.Provider>
  )
}

export function useYeuThich() {
  return useContext(YeuThichContext)
}
