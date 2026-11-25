// (UI-3 nâng cấp 2026-11-24) Màu thanh "mùi hương chính" (accord) theo tên – gần với màu Fragrantica dùng.
// Quản trị gõ tên tự do (tiếng Việt hoặc tiếng Anh); tên không khớp thì dùng màu bạc.

// Bỏ dấu tiếng Việt, chữ thường, gộp khoảng trắng (đ → d)
export const boDau = (s) => (s || '').normalize('NFD').replace(/[̀-ͯ]/g, '').replace(/đ/gi, 'd')
  .toLowerCase().replace(/[-_]/g, ' ').replace(/\s+/g, ' ').trim()

// Thứ tự quan trọng: cụm cụ thể đứng trước (hoa trắng trước hoa, cay nồng trước cay…).
// Mỗi mục: [các từ khóa (đã bỏ dấu), màu nền]. Từ khóa một chữ ngắn so khớp nguyên từ.
const BANG_MAU = [
  [['cam chanh', 'citrus', 'chanh', 'bergamot'], '#F9FF52'],
  [['the mat', 'thom mat', 'tuoi mat', 'mat lanh', 'fresh'], '#7BD13A'],
  [['cay nong', 'warm spicy'], '#CC3300'],
  [['cay tuoi', 'fresh spicy'], '#83C928'],
  [['cay nhe', 'soft spicy', 'gia vi'], '#E8A68E'],
  [['ho phach', 'amber', 'ambroxan'], '#C9713C'],
  [['vani', 'va ni', 'vanilla'], '#FFFAC2'],
  [['oai huong', 'lavender'], '#E9DFF3'],
  [['xa huong', 'musk', 'musky'], '#EEE4F3'],
  [['huong hoi', 'hoi', 'anise', 'anis'], '#EBDDF0'],
  [['thao duoc', 'herbal'], '#A3BFA0'],
  [['thao moc', 'aromatic'], '#86C3B5'],
  [['hoa trang', 'white floral'], '#F1F4FA'],
  [['hoa hong', 'rose'], '#F05A8A'],
  [['dien vi', 'iris'], '#B7A7DB'],
  [['hoa', 'floral'], '#FF8FB1'],
  [['trai cay', 'fruity', 'qua'], '#FC6A3E'],
  [['nhiet doi', 'tropical'], '#FFB347'],
  [['ngot', 'sweet'], '#EE4B4E'],
  [['mat ong', 'honey'], '#F4C24F'],
  [['caramel'], '#C68E17'],
  [['phan', 'powdery'], '#EBDCCB'],
  [['da thuoc', 'thuoc da', 'leather'], '#8A5E3C'],
  [['tram huong', 'oud'], '#4A2A17'],
  [['go', 'woody', 'dan huong', 'tuyet tung', 'sandalwood', 'cedar'], '#7A4A1E'],
  [['dat', 'earthy', 'hoac huong', 'patchouli'], '#6B5B3A'],
  [['khoi', 'smoky'], '#8C8C8C'],
  [['nhua thom', 'balsamic'], '#A2502B'],
  [['thuoc la', 'tobacco'], '#A66E40'],
  [['ca phe', 'coffee'], '#6F4E37'],
  [['que', 'cinnamon'], '#C96A2D'],
  [['bien', 'marine', 'muoi', 'salty'], '#3FB7D9'],
  [['nuoc', 'aquatic', 'ozone', 'ozonic'], '#8ED8F3'],
  [['xanh', 'green', 'la'], '#2E9E43'],
  [['kim loai', 'metallic'], '#A8B4C0'],
  [['dua', 'coconut'], '#F3E9DC'],
  [['hanh nhan', 'almond'], '#EED6AF'],
  [['dong vat', 'animalic'], '#8B5A2B'],
]

const MAU_MAC_DINH = '#D5DAE1'

function khop(ten, tuKhoa) {
  if (tuKhoa.includes(' ')) return ten.includes(tuKhoa)
  return ten.split(' ').includes(tuKhoa)
}

// Chữ đậm hay trắng tùy độ sáng của nền
function mauChu(hex) {
  const [r, g, b] = [1, 3, 5].map((i) => parseInt(hex.slice(i, i + 2), 16) / 255)
    .map((c) => (c <= 0.03928 ? c / 12.92 : ((c + 0.055) / 1.055) ** 2.4))
  const doSang = 0.2126 * r + 0.7152 * g + 0.0722 * b
  return doSang > 0.25 ? '#172235' : '#FFFFFF'
}

export function mauMuiHuong(ten) {
  const t = boDau(ten)
  const muc = BANG_MAU.find(([tuKhoa]) => tuKhoa.some((k) => khop(t, k)))
  const nen = muc ? muc[1] : MAU_MAC_DINH
  return { nen, chu: mauChu(nen) }
}

// Lời đọc cho độ lưu / toả hương
export function moTaLuuHuong(gio) {
  if (gio == null) return null
  if (gio <= 3) return 'Ngắn'
  if (gio <= 6) return 'Vừa phải'
  if (gio <= 9) return 'Lâu'
  return 'Rất lâu'
}

export function moTaToaHuong(met) {
  if (met == null) return null
  if (met <= 0.5) return 'Gần da'
  if (met <= 1.5) return 'Vừa phải'
  if (met <= 3) return 'Xa'
  return 'Rất xa'
}

export const dinhDangMet = (met) => String(met).replace('.', ',')
