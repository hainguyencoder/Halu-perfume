package com.halu.perfume.service;

import com.halu.perfume.dto.request.BaiVietRequest;
import com.halu.perfume.dto.request.BannerRequest;
import com.halu.perfume.dto.response.BaiVietResponse;
import com.halu.perfume.dto.response.BaiVietTomTatResponse;
import com.halu.perfume.dto.response.BannerResponse;
import com.halu.perfume.dto.response.TrangResponse;
import com.halu.perfume.exception.NghiepVuException;
import com.halu.perfume.integration.storage.LuuTruAnh;
import com.halu.perfume.model.entity.BaiViet;
import com.halu.perfume.model.entity.Banner;
import com.halu.perfume.model.entity.MaGiamGia;
import com.halu.perfume.model.enums.LoaiBaiViet;
import com.halu.perfume.repository.BaiVietRepository;
import com.halu.perfume.repository.BannerRepository;
import com.halu.perfume.repository.MaGiamGiaRepository;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/** Quản lý nội dung (UC15, S14): banner trang chủ và bài viết / trang chính sách / hỏi đáp. */
@Slf4j
@Service
@RequiredArgsConstructor
public class NoiDungService {

    public static final int KICH_THUOC_TOI_DA = 50;
    public static final int SO_BANNER_TOI_DA = 10;
    /** Slug dành cho API (/api/bai-viet/hoi-dap, /api/bai-viet/lien-ket), bài viết không được dùng. */
    private static final Set<String> SLUG_DANH_RIENG = Set.of("hoi-dap", "lien-ket", "moi", "tin-tuc");
    private static final Pattern SLUG_HOP_LE = Pattern.compile("^[a-z0-9]+(-[a-z0-9]+)*$");
    private static final Pattern LIEN_KET_HOP_LE = Pattern.compile("^(/(?!/)\\S*|https?://\\S+)$");

    private final BannerRepository bannerRepository;
    private final MaGiamGiaRepository maGiamGiaRepository;
    private final BaiVietRepository baiVietRepository;
    private final LuuTruAnh luuTruAnh;

    // ===== Banner =====

    @Transactional(readOnly = true)
    public List<BannerResponse> bannerDangHien() {
        LocalDate homNay = LocalDate.now();
        // Banner gắn mã đã hết hiệu lực thì tự ẩn (lát 10 nâng cấp)
        return bannerRepository.findByHienThiTrueOrderByThuTuAscIdAsc().stream()
                .filter(b -> b.lyDoAn(homNay) == null)
                .map(b -> BannerResponse.tu(b, homNay)).toList();
    }

    @Transactional(readOnly = true)
    public List<BannerResponse> danhSachBanner() {
        LocalDate homNay = LocalDate.now();
        return bannerRepository.findAllByOrderByThuTuAscIdAsc().stream().map(b -> BannerResponse.tu(b, homNay)).toList();
    }

    @Transactional
    public BannerResponse taoBanner(BannerRequest req, MultipartFile anh, Long nguoiSua) {
        if (bannerRepository.count() >= SO_BANNER_TOI_DA) {
            throw NghiepVuException.xungDot("Tối đa " + SO_BANNER_TOI_DA + " banner. Hãy xóa bớt banner cũ.");
        }
        String lienKet = lienKet(req.lienKet());
        MaGiamGia ma = maGanBanner(req.maGiamGiaId(), null);
        String url = luuTruAnh.luu(anh, "banner", "anh");
        Banner b = bannerRepository.save(new Banner(req.tieuDe().trim(), url, lienKet,
                req.thuTu() == null ? 0 : req.thuTu(), !Boolean.FALSE.equals(req.hienThi())));
        b.ganMa(ma);
        log.info("Người dùng #{} thêm banner #{}", nguoiSua, b.getId());
        return BannerResponse.tu(b, LocalDate.now());
    }

    /** anh = null thì giữ ảnh cũ. */
    @Transactional
    public BannerResponse suaBanner(Long id, BannerRequest req, MultipartFile anh, Long nguoiSua) {
        Banner b = timBanner(id);
        String lienKet = lienKet(req.lienKet());
        MaGiamGia ma = maGanBanner(req.maGiamGiaId(), b.getMaGiamGia());
        if (anh != null && !anh.isEmpty()) {
            String cu = b.getAnh();
            b.doiAnh(luuTruAnh.luu(anh, "banner", "anh"));
            luuTruAnh.xoaSauKhiLuu(List.of(cu));
        }
        b.capNhat(req.tieuDe().trim(), lienKet, req.thuTu() == null ? b.getThuTu() : req.thuTu(),
                !Boolean.FALSE.equals(req.hienThi()));
        b.ganMa(ma);
        log.info("Người dùng #{} sửa banner #{}", nguoiSua, id);
        return BannerResponse.tu(b, LocalDate.now());
    }

    @Transactional
    public void xoaBanner(Long id, Long nguoiSua) {
        Banner b = timBanner(id);
        luuTruAnh.xoaSauKhiLuu(List.of(b.getAnh()));
        bannerRepository.delete(b);
        log.info("Người dùng #{} xóa banner #{}", nguoiSua, id);
    }

    private Banner timBanner(Long id) {
        return bannerRepository.findById(id).orElseThrow(() -> NghiepVuException.khongTimThay("Không tìm thấy banner"));
    }

    /**
     * (Lát 10 nâng cấp) Mã gắn lên banner: phải là mã công khai. Giữ nguyên mã đang gắn thì không kiểm lại
     * (banner chỉ tự ẩn khi mã hết hiệu lực / thôi công khai).
     */
    private MaGiamGia maGanBanner(Long maId, MaGiamGia dangGan) {
        if (maId == null) {
            return null;
        }
        if (dangGan != null && dangGan.getId().equals(maId)) {
            return dangGan;
        }
        MaGiamGia m = maGiamGiaRepository.findById(maId)
                .orElseThrow(() -> NghiepVuException.khongHopLe("maGiamGiaId", "Mã giảm giá không tồn tại"));
        if (!m.isCongKhai()) {
            throw NghiepVuException.khongHopLe("maGiamGiaId",
                    "Chỉ gắn được mã công khai. Hãy bật \"Gợi ý cho khách\" cho mã " + m.getMa() + " trước.");
        }
        return m;
    }

    /** Chỉ nhận đường dẫn trong web (/…) hoặc http(s)://… – không cho javascript: hay đường dẫn lạ. */
    private static String lienKet(String s) {
        if (s == null || s.isBlank()) {
            return null;
        }
        String lk = s.trim();
        if (!LIEN_KET_HOP_LE.matcher(lk).matches()) {
            throw NghiepVuException.khongHopLe("lienKet",
                    "Liên kết phải bắt đầu bằng / (trang trong web, ví dụ /san-pham?danhMucId=1) hoặc https://");
        }
        return lk;
    }

    // ===== Bài viết: công khai =====

    /**
     * loai null = tin tức, chính sách, giới thiệu (không gồm hỏi đáp). tuKhoa tìm trong tiêu đề và nội dung (UI-4).
     * cuTruoc = true: cũ trước, mặc định mới đăng trước.
     */
    @Transactional(readOnly = true)
    public TrangResponse<BaiVietTomTatResponse> baiVietDangHien(LoaiBaiViet loai, String tuKhoa, boolean cuTruoc,
                                                               int trang, int kichThuoc) {
        Specification<BaiViet> dk = (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            p.add(cb.isTrue(root.get("hienThi")));
            p.add(loai == null ? cb.notEqual(root.get("loai"), LoaiBaiViet.FAQ) : cb.equal(root.get("loai"), loai));
            String mau = mauTim(tuKhoa);
            if (mau != null) {
                p.add(cb.or(cb.like(root.get("tieuDe"), mau, '\\'), cb.like(root.get("noiDung"), mau, '\\')));
            }
            return cb.and(p.toArray(Predicate[]::new));
        };
        Sort.Direction huong = cuTruoc ? Sort.Direction.ASC : Sort.Direction.DESC;
        PageRequest phanTrang = PageRequest.of(Math.max(trang, 0), Math.clamp(kichThuoc, 1, KICH_THUOC_TOI_DA),
                Sort.by(new Sort.Order(huong, "ngayDang"), new Sort.Order(huong, "id")));
        return TrangResponse.tu(baiVietRepository.findAll(dk, phanTrang), BaiVietTomTatResponse::tu);
    }

    /** "%từ khóa%" cho LIKE (thoát \, %, _), null khi trống. */
    private static String mauTim(String tuKhoa) {
        String tk = tuKhoa == null ? "" : tuKhoa.trim();
        if (tk.isEmpty()) {
            return null;
        }
        return "%" + tk.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
    }

    /** Các câu hỏi thường gặp, đủ câu trả lời (trang Hỏi đáp). */
    @Transactional(readOnly = true)
    public List<BaiVietResponse> hoiDap() {
        return baiVietRepository.findByHienThiTrueAndLoaiOrderByNgayDangAscIdAsc(LoaiBaiViet.FAQ).stream()
                .map(BaiVietResponse::tu).toList();
    }

    /** Liên kết ở chân trang: các trang chính sách và giới thiệu đang hiện. */
    @Transactional(readOnly = true)
    public List<BaiVietTomTatResponse> lienKetChanTrang() {
        return baiVietRepository.findByHienThiTrueAndLoaiInOrderByLoaiAscTieuDeAsc(
                        List.of(LoaiBaiViet.GIOI_THIEU, LoaiBaiViet.CHINH_SACH)).stream()
                .map(BaiVietTomTatResponse::tu).toList();
    }

    /** Tin tức kèm bài ngay trước / ngay sau (theo ngày đăng) để chuyển bài ở cuối trang (UI-4). */
    @Transactional(readOnly = true)
    public BaiVietResponse docBaiViet(String slug) {
        BaiViet b = baiVietRepository.findBySlug(slug).filter(BaiViet::isHienThi)
                .orElseThrow(() -> NghiepVuException.khongTimThay("Không tìm thấy bài viết"));
        if (b.getLoai() != LoaiBaiViet.TIN_TUC || b.getNgayDang() == null) {
            return BaiVietResponse.tu(b);
        }
        PageRequest mot = PageRequest.of(0, 1);
        BaiViet truoc = baiVietRepository.dangTruoc(b.getLoai(), b.getNgayDang(), b.getId(), mot).stream()
                .findFirst().orElse(null);
        BaiViet sau = baiVietRepository.dangSau(b.getLoai(), b.getNgayDang(), b.getId(), mot).stream()
                .findFirst().orElse(null);
        return BaiVietResponse.tu(b, truoc, sau);
    }

    // ===== Bài viết: quản trị =====

    @Transactional(readOnly = true)
    public TrangResponse<BaiVietTomTatResponse> danhSachBaiViet(LoaiBaiViet loai, Boolean hienThi, String tuKhoa,
                                                               int trang, int kichThuoc) {
        Specification<BaiViet> dk = (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (loai != null) {
                p.add(cb.equal(root.get("loai"), loai));
            }
            if (hienThi != null) {
                p.add(cb.equal(root.get("hienThi"), hienThi));
            }
            String mau = mauTim(tuKhoa);
            if (mau != null) {
                p.add(cb.or(cb.like(root.get("tieuDe"), mau, '\\'), cb.like(root.get("slug"), mau, '\\')));
            }
            return cb.and(p.toArray(Predicate[]::new));
        };
        PageRequest phanTrang = PageRequest.of(Math.max(trang, 0), Math.clamp(kichThuoc, 1, KICH_THUOC_TOI_DA),
                Sort.by(Sort.Order.desc("ngayCapNhat"), Sort.Order.desc("id")));
        return TrangResponse.tu(baiVietRepository.findAll(dk, phanTrang), BaiVietTomTatResponse::tu);
    }

    @Transactional(readOnly = true)
    public BaiVietResponse chiTietQuanTri(Long id) {
        return BaiVietResponse.tu(timBaiViet(id));
    }

    @Transactional
    public BaiVietResponse taoBaiViet(BaiVietRequest req, Long nguoiSua) {
        String tieuDe = req.tieuDe().trim();
        String slug = slug(req.slug(), tieuDe, null);
        BaiViet b = baiVietRepository.save(new BaiViet(tieuDe, slug, chuanHoaNoiDung(req.noiDung()), req.loai(),
                Boolean.TRUE.equals(req.hienThi())));
        log.info("Người dùng #{} thêm bài viết #{} {}", nguoiSua, b.getId(), slug);
        return BaiVietResponse.tu(b);
    }

    @Transactional
    public BaiVietResponse suaBaiViet(Long id, BaiVietRequest req, Long nguoiSua) {
        BaiViet b = timBaiViet(id);
        String tieuDe = req.tieuDe().trim();
        String slug = slug(req.slug(), tieuDe, id);
        b.capNhat(tieuDe, slug, chuanHoaNoiDung(req.noiDung()), req.loai(), Boolean.TRUE.equals(req.hienThi()));
        log.info("Người dùng #{} sửa bài viết #{}", nguoiSua, id);
        return BaiVietResponse.tu(b);
    }

    /** Đặt / thay ảnh bìa (UI-4): ảnh cũ bị xóa sau khi lưu. */
    @Transactional
    public BaiVietResponse doiAnhBia(Long id, MultipartFile anh, Long nguoiSua) {
        BaiViet b = timBaiViet(id);
        String cu = b.getAnhBia();
        b.doiAnhBia(luuTruAnh.luu(anh, "bai-viet", "anh"));
        if (cu != null) {
            luuTruAnh.xoaSauKhiLuu(List.of(cu));
        }
        log.info("Người dùng #{} đổi ảnh bìa bài viết #{}", nguoiSua, id);
        return BaiVietResponse.tu(b);
    }

    @Transactional
    public BaiVietResponse xoaAnhBia(Long id, Long nguoiSua) {
        BaiViet b = timBaiViet(id);
        if (b.getAnhBia() != null) {
            luuTruAnh.xoaSauKhiLuu(List.of(b.getAnhBia()));
            b.doiAnhBia(null);
            log.info("Người dùng #{} xóa ảnh bìa bài viết #{}", nguoiSua, id);
        }
        return BaiVietResponse.tu(b);
    }

    @Transactional
    public void xoaBaiViet(Long id, Long nguoiSua) {
        BaiViet b = timBaiViet(id);
        if (b.getAnhBia() != null) {
            luuTruAnh.xoaSauKhiLuu(List.of(b.getAnhBia()));
        }
        baiVietRepository.delete(b);
        log.info("Người dùng #{} xóa bài viết #{} {}", nguoiSua, id, b.getSlug());
    }

    private BaiViet timBaiViet(Long id) {
        return baiVietRepository.findById(id).orElseThrow(() -> NghiepVuException.khongTimThay("Không tìm thấy bài viết"));
    }

    /** Slug nhập tay: phải đúng dạng, không trùng; bỏ trống: tạo từ tiêu đề, trùng thì thêm -2, -3. */
    private String slug(String nhap, String tieuDe, Long id) {
        if (nhap != null && !nhap.isBlank()) {
            String s = nhap.trim().toLowerCase();
            if (!SLUG_HOP_LE.matcher(s).matches()) {
                throw NghiepVuException.khongHopLe("slug", "Slug chỉ gồm chữ thường không dấu, số và dấu gạch ngang");
            }
            if (SLUG_DANH_RIENG.contains(s)) {
                throw NghiepVuException.khongHopLe("slug", "Slug \"" + s + "\" đã được dành riêng, hãy chọn slug khác");
            }
            boolean trung = id == null ? baiVietRepository.existsBySlug(s) : baiVietRepository.existsBySlugAndIdNot(s, id);
            if (trung) {
                throw NghiepVuException.trung("slug", "Slug đã được bài viết khác dùng");
            }
            return s;
        }
        String goc = TaoSlug.tu(tieuDe, 200);
        if (goc.isEmpty() || SLUG_DANH_RIENG.contains(goc)) {
            goc = goc.isEmpty() ? "bai-viet" : goc + "-bai-viet";
        }
        return TaoSlug.khongTrung(goc, s -> id == null ? baiVietRepository.existsBySlug(s)
                : baiVietRepository.existsBySlugAndIdNot(s, id));
    }

    /** Thống nhất xuống dòng (Windows gửi \r\n), bỏ khoảng trắng thừa cuối bài. */
    private static String chuanHoaNoiDung(String s) {
        return s.replace("\r\n", "\n").replace('\r', '\n').strip();
    }
}
