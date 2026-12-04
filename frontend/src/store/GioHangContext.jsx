import { createContext, useCallback, useContext, useEffect, useRef, useState } from 'react'
import axiosClient from '../api/axiosClient.js'
import { useAuth } from './AuthContext.jsx'
import { docLoi } from '../utils/loi.js'

// Giỏ hàng (sơ đồ S6).
// - Đã đăng nhập: giỏ nằm trong CSDL, mọi thao tác gọi /api/gio-hang.
// - Khách vãng lai: giỏ tạm [{ bienTheId, soLuong }] lưu trong localStorage; giá, còn hàng hỏi /api/gio-hang/tam.
// - Đăng nhập xong: giỏ tạm được gộp vào giỏ trong CSDL rồi xóa khỏi trình duyệt.
// Các hàm thao tác ném Error(thongBao) khi không làm được (ví dụ không đủ hàng).

const KHOA_TAM = 'gioHangTam'
const GIO_RONG = { muc: [], tongSoLuong: 0, tamTinh: 0, coTheDatHang: false, soLuongToiDa: 10, thongBao: [] }

function docTam() {
  try {
    const ds = JSON.parse(localStorage.getItem(KHOA_TAM) || '[]')
    return Array.isArray(ds) ? ds.filter((m) => m && m.bienTheId && m.soLuong > 0) : []
  } catch {
    return []
  }
}

function luuTam(ds) {
  if (ds.length) localStorage.setItem(KHOA_TAM, JSON.stringify(ds))
  else localStorage.removeItem(KHOA_TAM)
}

function loiThanhError(err) {
  return err instanceof Error && !err.response && !err.request ? err : new Error(docLoi(err).thongBao)
}

const GioHangContext = createContext(null)

export function GioHangProvider({ children }) {
  const { phien } = useAuth()
  const daDangNhap = !!phien // token nằm trong cookie HttpOnly (lát 1 nâng cấp bảo mật)
  const [gio, setGio] = useState(GIO_RONG)
  const [dangTai, setDangTai] = useState(true)
  // Các câu báo khi gộp giỏ tạm (dòng bị bỏ / giảm số lượng), hiện ở trang giỏ hàng
  const [thongBaoGop, setThongBaoGop] = useState([])

  // Hỏi backend giá, còn hàng của giỏ tạm; dòng nào biến thể đã bị xóa thì bỏ khỏi trình duyệt
  const xemTam = async (ds) => {
    if (!ds.length) return GIO_RONG
    const { data } = await axiosClient.post('/gio-hang/tam', { muc: ds })
    const conTonTai = new Set(data.muc.map((m) => m.bienTheId))
    luuTam(ds.filter((m) => conTonTai.has(m.bienTheId)))
    return data
  }

  const taiLai = useCallback(async () => {
    try {
      const data = daDangNhap ? (await axiosClient.get('/gio-hang')).data : await xemTam(docTam())
      setGio(data)
    } catch {
      // không tải được thì giữ nguyên giỏ đang hiện
    } finally {
      setDangTai(false)
    }
  }, [daDangNhap])

  // Lần gộp giỏ tạm đang chạy: tải giỏ phải chờ gộp xong
  const dangGop = useRef(Promise.resolve())

  // Mỗi khi đăng nhập / đăng xuất: gộp giỏ tạm (nếu có) rồi tải giỏ
  useEffect(() => {
    setDangTai(true)
    const tam = docTam()
    if (daDangNhap && tam.length) {
      luuTam([]) // xóa trước để không gộp hai lần
      dangGop.current = axiosClient.post('/gio-hang/gop', { muc: tam })
        .then(({ data }) => setThongBaoGop(data.thongBao || []))
        .catch(() => luuTam(tam)) // gộp lỗi: giữ lại giỏ tạm, lần đăng nhập sau gộp tiếp
    } else if (!daDangNhap) {
      setThongBaoGop([])
    }
    dangGop.current.finally(taiLai)
  }, [daDangNhap, taiLai])

  // Khách vãng lai: thử danh sách mới; dòng vừa đổi phải mua được thì mới lưu
  const thuTam = async (dsMoi, bienTheId) => {
    const data = await axiosClient.post('/gio-hang/tam', { muc: dsMoi }).then((r) => r.data)
    const dong = data.muc.find((m) => m.bienTheId === bienTheId)
    if (!dong) throw new Error('Không tìm thấy sản phẩm')
    if (dong.tinhTrang !== 'CO_THE_MUA') throw new Error(dong.canhBao)
    luuTam(dsMoi)
    setGio(data)
    return data
  }

  const them = async (bienTheId, soLuong) => {
    try {
      if (daDangNhap) {
        const { data } = await axiosClient.post('/gio-hang/muc', { bienTheId, soLuong })
        setGio(data)
        return data
      }
      const ds = docTam()
      const cu = ds.find((m) => m.bienTheId === bienTheId)
      const moi = (cu?.soLuong || 0) + soLuong
      if (moi > gio.soLuongToiDa) {
        throw new Error(cu ? `Giỏ hàng đã có ${cu.soLuong}, mỗi sản phẩm mua tối đa ${gio.soLuongToiDa}`
          : `Mỗi sản phẩm mua tối đa ${gio.soLuongToiDa}`)
      }
      // dòng mới thêm đứng đầu, giống giỏ trong CSDL
      return await thuTam([{ bienTheId, soLuong: moi }, ...ds.filter((m) => m.bienTheId !== bienTheId)], bienTheId)
    } catch (err) {
      throw loiThanhError(err)
    }
  }

  const capNhat = async (bienTheId, soLuong) => {
    try {
      if (daDangNhap) {
        const { data } = await axiosClient.put(`/gio-hang/muc/${bienTheId}`, { soLuong })
        setGio(data)
        return data
      }
      const ds = docTam()
      const cu = ds.find((m) => m.bienTheId === bienTheId)
      const dsMoi = ds.map((m) => (m.bienTheId === bienTheId ? { ...m, soLuong } : m))
      if (cu && soLuong < cu.soLuong) {
        // giảm số lượng luôn được
        const data = await xemTam(dsMoi)
        setGio(data)
        return data
      }
      if (soLuong > gio.soLuongToiDa) throw new Error(`Mỗi sản phẩm mua tối đa ${gio.soLuongToiDa}`)
      return await thuTam(dsMoi, bienTheId)
    } catch (err) {
      throw loiThanhError(err)
    }
  }

  const xoa = async (bienTheId) => {
    try {
      const data = daDangNhap
        ? (await axiosClient.delete(`/gio-hang/muc/${bienTheId}`)).data
        : await xemTam(docTam().filter((m) => m.bienTheId !== bienTheId))
      setGio(data)
      return data
    } catch (err) {
      throw loiThanhError(err)
    }
  }

  const lamTrong = async () => {
    try {
      if (daDangNhap) await axiosClient.delete('/gio-hang')
      else luuTam([])
      setGio(GIO_RONG)
    } catch (err) {
      throw loiThanhError(err)
    }
  }

  const value = {
    gio, dangTai, soLuong: gio.tongSoLuong, thongBaoGop,
    anThongBaoGop: () => setThongBaoGop([]),
    taiLai, them, capNhat, xoa, lamTrong,
  }
  return <GioHangContext.Provider value={value}>{children}</GioHangContext.Provider>
}

export function useGioHang() {
  return useContext(GioHangContext)
}
