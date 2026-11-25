import { useEffect, useRef, useState } from 'react'
import { Link } from 'react-router-dom'
import axiosClient from '../../api/axiosClient.js'
import TheSanPham from '../../components/TheSanPham.jsx'
import DaiTruot from '../../components/DaiTruot.jsx'
import TheBaiViet from '../../components/TheBaiViet.jsx'
import { laLienKetNgoai } from '../../utils/noiDung.js'
import useHienKhiCuon from '../../utils/useHienKhiCuon.js'
import anhHero from '../../assets/trang-chu/hero.webp'
import anhChaoMung from '../../assets/trang-chu/chao-mung.webp'
import anhGiaTri from '../../assets/trang-chu/gia-tri.webp'
import anhUuDai from '../../assets/trang-chu/uu-dai.webp'
import bst1 from '../../assets/trang-chu/bst-1.webp'
import bst2 from '../../assets/trang-chu/bst-2.webp'
import bst3 from '../../assets/trang-chu/bst-3.webp'
import bst4 from '../../assets/trang-chu/bst-4.webp'
import bst5 from '../../assets/trang-chu/bst-5.webp'
import bst6 from '../../assets/trang-chu/bst-6.webp'
import bst7 from '../../assets/trang-chu/bst-7.webp'
import KhungCho from '../../components/KhungCho.jsx'

// Ảnh minh họa lấy từ Figma "Local Face" (UI-1): dùng khi danh mục chưa có sản phẩm nào có ảnh
const ANH_BST = [bst1, bst2, bst3, bst4, bst5, bst6, bst7]
const SO_BST_TOI_DA = 7

// Ba nhóm sản phẩm nổi bật (thay "Best selling products" của Figma): tab → cách sắp của /api/san-pham
const NHOM_NOI_BAT = [
  { ma: 'BAN_CHAY', ten: 'Bán chạy' },
  { ma: 'MOI_NHAT', ten: 'Mới về' },
  { ma: 'DANH_GIA', ten: 'Đánh giá cao' },
]

// Trang chủ theo frame "Home page" (Figma): khối đầu trang (banner khuyến mãi lát 10 chạy vòng, chưa có banner thì hero cố định),
// lời chào, giá trị, sản phẩm nổi bật, bộ sưu tập (danh mục), khối mời gợi ý mùi hương, bài viết mới
export default function TrangChu() {
  return (
    <div className="trang-chu">
      <DauTrangChu />
      <ChaoMung />
      <GiaTri />
      <SanPhamNoiBat />
      <BoSuuTap />
      <UuDai />
      <BaiVietMoi />
    </div>
  )
}

// Khối đầu trang: có banner đang hiện → các banner chạy vòng thay cho hero; không có → hero cố định.
// Đang tải thì giữ chỗ khối navy cùng chiều cao để trang không nháy từ hero sang banner.
function DauTrangChu() {
  const [banner, setBanner] = useState(null)

  useEffect(() => {
    axiosClient.get('/banner').then(({ data }) => setBanner(data)).catch(() => setBanner([]))
  }, [])

  if (banner === null) return <section className="tc-hero tran-vien" aria-busy="true"><div className="tc-hero-khung" /></section>
  return banner.length > 0 ? <HeroBanner ds={banner} /> : <Hero />
}

function Hero() {
  return (
    <section className="tc-hero tran-vien">
      <div className="tc-hero-khung">
        <div className="tc-hero-chu">
          <h1>Đánh thức cảm xúc với những mùi hương tinh tế</h1>
          <p>Nước hoa chính hãng, đủ dung tích từ mini đến full size – chọn mùi hương kể câu chuyện của riêng bạn.</p>
          <div className="tc-hero-nut">
            <Link to="/san-pham" className="nut nut-lon">Mua ngay</Link>
            <Link to="/goi-y" className="nut-phu nut-lon">Tìm mùi hương của bạn</Link>
          </div>
        </div>
        <img className="tc-hero-anh anh-lanh" src={anhHero} alt="" width="646" height="1153" fetchPriority="high" />
      </div>
    </section>
  )
}

// Banner (lát 10) dạng hero: ảnh banner làm nền (phía trái tối dần sang navy), tiêu đề banner là chữ lớn, dòng ưu đãi của mã gắn kèm
// (không hiện mã – bước đặt hàng đã tự gợi ý mã), hai nút như hero. 5 giây đổi một banner, dừng khi rê chuột / đang chọn bằng phím.
function HeroBanner({ ds }) {
  const [dangXem, setDangXem] = useState(0)
  const [dung, setDung] = useState(false)

  useEffect(() => {
    if (ds.length < 2 || dung) return undefined
    const t = setInterval(() => setDangXem((i) => (i + 1) % ds.length), 5000)
    return () => clearInterval(t)
  }, [ds.length, dangXem, dung])

  const b = ds[dangXem % ds.length]
  const lienKet = b.lienKet || '/san-pham'
  return (
    <section className="tc-hero tc-hero-banner tran-vien" aria-roledescription="carousel" aria-label="Khuyến mãi nổi bật"
      onMouseEnter={() => setDung(true)} onMouseLeave={() => setDung(false)}
      onFocus={() => setDung(true)} onBlur={() => setDung(false)}>
      {ds.map((x, i) => (
        <div key={x.id} className={`tc-hb-nen${i === dangXem ? ' dang-xem' : ''}`} style={{ '--anh-nen': `url(${x.anh})` }} aria-hidden="true" />
      ))}
      <div className="tc-hero-khung">
        <div key={b.id} className="tc-hero-chu tc-hb-chu" aria-live="polite">
          <h1>{b.tieuDe}</h1>
          {b.moTaMa && (
            <p className="tc-hb-uu-dai">
              <span>{b.moTaMa}</span>
              <small>Mã giảm giá được gợi ý sẵn khi bạn đặt hàng</small>
            </p>
          )}
          <div className="tc-hero-nut">
            {laLienKetNgoai(lienKet)
              ? <a href={lienKet} target="_blank" rel="noopener noreferrer" className="nut nut-lon">Mua ngay</a>
              : <Link to={lienKet} className="nut nut-lon">Mua ngay</Link>}
            <Link to="/goi-y" className="nut-phu nut-lon">Tìm mùi hương của bạn</Link>
          </div>
        </div>
      </div>
      {ds.length > 1 && (
        <div className="cham-banner">
          {ds.map((x, i) => (
            <button key={x.id} type="button" aria-label={`Banner ${i + 1}: ${x.tieuDe}`} aria-current={i === dangXem}
              className={i === dangXem ? 'dang-chon' : ''} onClick={() => setDangXem(i)} />
          ))}
        </div>
      )}
    </section>
  )
}

function ChaoMung() {
  const ref = useHienKhiCuon()
  return (
    <section ref={ref} className="tc-chao-mung tran-vien" style={{ '--anh-nen': `url(${anhChaoMung})` }}>
      <h2 className="tc-tieu-de">Chào mừng đến với HALU Perfume</h2>
      <p>
        HALU Perfume là nơi mỗi chai nước hoa được chọn lựa để bạn tự tin hơn trong từng khoảnh khắc. Từ những mùi
        hương tươi mát cho ngày thường đến những tầng hương ấm áp cho buổi tối, bộ sưu tập của HALU giúp bạn tìm ra
        dấu ấn riêng – thử trước với chai mini, yêu rồi hãy chọn full size.
      </p>
    </section>
  )
}

function GiaTri() {
  const ref = useHienKhiCuon()
  return (
    <section ref={ref} className="tc-gia-tri tran-vien">
      <img className="anh-lanh" src={anhGiaTri} alt="" width="670" height="573" loading="lazy" />
      <div className="tc-gia-tri-chu">
        <h2>Giá trị của chúng tôi</h2>
        <p>
          HALU tin rằng mùi hương là cách mỗi người kể câu chuyện của riêng mình. Vì vậy chúng tôi chỉ bán nước hoa
          chính hãng, ghi rõ nồng độ, nhóm hương và dung tích của từng chai, để bạn chọn đúng mùi mình yêu.
        </p>
        <p>
          Chưa biết bắt đầu từ đâu? Trả lời vài câu hỏi ngắn để HALU gợi ý mùi hợp với bạn, đặt hàng với nhiều cách
          thanh toán, theo dõi đơn từng bước và đổi trả khi sản phẩm có vấn đề.
        </p>
        <Link to="/goi-y" className="nut-phu nut-lon">Gợi ý mùi hương cho tôi</Link>
      </div>
    </section>
  )
}

// Sản phẩm nổi bật: 3 tab, mỗi tab một dải thẻ trượt ngang (4 thẻ / màn hình rộng) có mũi tên hai bên
function SanPhamNoiBat() {
  const [tab, setTab] = useState(NHOM_NOI_BAT[0].ma)
  const [duLieu, setDuLieu] = useState({})
  const refTab = useRef([])
  const ref = useHienKhiCuon()

  useEffect(() => {
    if (duLieu[tab]) return
    axiosClient.get('/san-pham', { params: { sapXep: tab, kichThuoc: 12 } })
      .then(({ data }) => setDuLieu((d) => ({
        ...d,
        // Tab "Đánh giá cao" chỉ lấy sản phẩm đã có đánh giá
        [tab]: tab === 'DANH_GIA' ? data.noiDung.filter((sp) => sp.soDanhGia > 0) : data.noiDung,
      })))
      .catch(() => setDuLieu((d) => ({ ...d, [tab]: [] })))
  }, [tab, duLieu])

  // Phím mũi tên trái / phải chuyển tab (mẫu tablist của WAI-ARIA)
  const phimTab = (e, i) => {
    const buoc = { ArrowRight: 1, ArrowLeft: -1 }[e.key]
    if (!buoc) return
    const j = (i + buoc + NHOM_NOI_BAT.length) % NHOM_NOI_BAT.length
    setTab(NHOM_NOI_BAT[j].ma)
    refTab.current[j]?.focus()
  }

  const ds = duLieu[tab]
  return (
    <section ref={ref} className="tc-muc tc-nen-bac tran-vien" aria-labelledby="tc-noi-bat">
      <h2 id="tc-noi-bat" className="tc-tieu-de">Sản phẩm nổi bật</h2>
      <div className="tc-tab" role="tablist" aria-label="Nhóm sản phẩm">
        {NHOM_NOI_BAT.map((n, i) => (
          <button key={n.ma} type="button" role="tab" id={`tab-${n.ma}`} aria-selected={tab === n.ma}
            aria-controls="tc-bang-noi-bat" tabIndex={tab === n.ma ? 0 : -1}
            ref={(el) => { refTab.current[i] = el }} onKeyDown={(e) => phimTab(e, i)} onClick={() => setTab(n.ma)}>
            {n.ten}
          </button>
        ))}
      </div>
      <div id="tc-bang-noi-bat" role="tabpanel" aria-labelledby={`tab-${tab}`}>
        {!ds && <KhungCho kieu="dai" />}
        {ds?.length === 0 && (
          <p className="tc-trong">
            {tab === 'DANH_GIA' ? 'Chưa có sản phẩm nào được đánh giá.' : 'Cửa hàng chưa có sản phẩm nào.'}
          </p>
        )}
        {ds?.length > 0 && <DaiTruot key={tab}>{ds.map((sp) => <TheSanPham key={sp.id} sanPham={sp} />)}</DaiTruot>}
      </div>
      <Link to={`/san-pham?sapXep=${tab}`} className="nut-phu nut-lon tc-xem-tat-ca">Xem tất cả</Link>
    </section>
  )
}

// Chia danh mục thành các hàng như Figma: 2 ô, 2 ô, 3 ô (độ rộng lệch nhau); phần còn lại ≤ 3 ô dồn vào một hàng
const COT_HANG_HAI = ['46fr 73fr', '56fr 63fr']
function chiaHang(ds) {
  const hang = []
  let soHangHai = 0
  for (let i = 0; i < ds.length;) {
    const conLai = ds.length - i
    const so = conLai <= 3 ? conLai : [2, 2, 3][hang.length % 3]
    const cot = so === 1 ? '1fr' : so === 3 ? '32fr 44fr 39fr' : COT_HANG_HAI[soHangHai++ % 2]
    hang.push({ ds: ds.slice(i, i + so), cot })
    i += so
  }
  return hang
}

// "Our Collections" → danh mục; ảnh = ảnh chính của sản phẩm bán chạy nhất trong danh mục, chưa có thì ảnh minh họa
function BoSuuTap() {
  const [danhMuc, setDanhMuc] = useState([])
  const [anh, setAnh] = useState({})
  const ref = useHienKhiCuon()

  useEffect(() => {
    let huy = false
    axiosClient.get('/danh-muc').then(({ data }) => {
      if (huy) return
      const ds = data.slice(0, SO_BST_TOI_DA)
      setDanhMuc(ds)
      ds.forEach((d) => {
        axiosClient.get('/san-pham', { params: { danhMucId: d.id, sapXep: 'BAN_CHAY', kichThuoc: 1 } })
          .then(({ data: t }) => {
            const a = t.noiDung[0]?.anhChinh
            if (!huy && a) setAnh((cu) => ({ ...cu, [d.id]: a }))
          })
          .catch(() => {})
      })
    }).catch(() => {})
    return () => { huy = true }
  }, [])

  if (danhMuc.length === 0) return null
  let stt = 0
  return (
    <section ref={ref} className="tc-muc" aria-labelledby="tc-bst">
      <h2 id="tc-bst" className="tc-tieu-de">Bộ sưu tập</h2>
      <div className="tc-bst">
        {chiaHang(danhMuc).map((hang) => (
          <div key={hang.ds[0].id} className="tc-bst-hang" style={{ '--cot': hang.cot }}>
            {hang.ds.map((d) => {
              const minhHoa = ANH_BST[stt++ % ANH_BST.length]
              return (
                <Link key={d.id} to={`/san-pham?danhMucId=${d.id}`} className="tc-bst-o">
                  {/* ảnh minh họa Figma làm dịu tông (anh-lanh); ảnh sản phẩm từ CSDL giữ nguyên */}
                  <img className={anh[d.id] ? undefined : 'anh-lanh'} src={anh[d.id] || minhHoa} alt="" loading="lazy" />
                  <span>{d.ten}</span>
                </Link>
              )
            })}
          </div>
        ))}
      </div>
    </section>
  )
}

// Khối "Year-End Sale" của Figma: mời khách làm bài gợi ý mùi hương
function UuDai() {
  const ref = useHienKhiCuon()
  return (
    <section ref={ref} className="tc-muc">
      <div className="tc-uu-dai" style={{ '--anh-nen': `url(${anhUuDai})` }}>
        <div className="tc-uu-dai-chu">
          <h2>Chưa biết chọn mùi nào?<br />Để HALU gợi ý cho bạn</h2>
          <p>Trả lời 4 câu hỏi ngắn về dịp dùng và mùi bạn thích, HALU chọn ra những chai hợp với bạn nhất.</p>
          <Link to="/goi-y" className="nut nut-lon">Bắt đầu ngay</Link>
        </div>
      </div>
    </section>
  )
}

// "Latest Articles" → 3 bài tin tức mới nhất, cùng thẻ với trang Tin tức (UI-4: có ảnh bìa)
function BaiVietMoi() {
  const [ds, setDs] = useState([])
  const ref = useHienKhiCuon()

  useEffect(() => {
    axiosClient.get('/bai-viet', { params: { loai: 'TIN_TUC', kichThuoc: 3 } })
      .then(({ data }) => setDs(data.noiDung)).catch(() => {})
  }, [])

  if (ds.length === 0) return null
  return (
    <section ref={ref} className="tc-muc tc-nen-bac tran-vien" aria-labelledby="tc-bai-viet">
      <h2 id="tc-bai-viet" className="tc-tieu-de">Bài viết mới</h2>
      <ul className="luoi-bai-viet">
        {ds.map((b) => <li key={b.id}><TheBaiViet bai={b} /></li>)}
      </ul>
      <Link to="/tin-tuc" className="nut-phu nut-lon tc-xem-tat-ca">Xem tất cả bài viết</Link>
    </section>
  )
}
