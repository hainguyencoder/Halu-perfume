package com.halu.perfume.service;

import com.halu.perfume.dto.request.DanhGiaRequest;
import com.halu.perfume.dto.response.DanhGiaCuaToiResponse;
import com.halu.perfume.dto.response.DanhGiaQuanTriResponse;
import com.halu.perfume.dto.response.DanhGiaResponse;
import com.halu.perfume.dto.response.DanhGiaSanPhamResponse;
import com.halu.perfume.dto.response.DieuKienDanhGiaResponse;
import com.halu.perfume.dto.response.TrangResponse;
import com.halu.perfume.exception.NghiepVuException;
import com.halu.perfume.model.entity.DanhGia;
import com.halu.perfume.model.entity.NguoiDung;
import com.halu.perfume.model.entity.SanPham;
import com.halu.perfume.model.enums.LyDoAnDanhGia;
import com.halu.perfume.repository.DanhGiaDieuKien;
import com.halu.perfume.repository.DanhGiaRepository;
import com.halu.perfume.repository.MucDonHangRepository;
import com.halu.perfume.repository.NguoiDungRepository;
import com.halu.perfume.repository.SanPhamRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Đánh giá sản phẩm: khách viết (UC07, S11) – hiện ngay; chủ cửa hàng ẩn khi vi phạm (bắt buộc lý do), hiện lại,
 * trả lời công khai (UC15, S14). Không có bước duyệt trước.
 * Điểm trung bình lưu sẵn trên SanPham (tongSoSao, soDanhGia): mỗi lần một đánh giá bắt đầu / thôi được tính
 * thì khóa dòng sản phẩm rồi cộng / trừ, để hai người duyệt cùng lúc không làm sai điểm.
 * Thứ tự khóa luôn là sản phẩm → đánh giá.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DanhGiaService {

    public static final int KICH_THUOC_TOI_DA = 50;

    private final DanhGiaRepository danhGiaRepository;
    private final SanPhamRepository sanPhamRepository;
    private final NguoiDungRepository nguoiDungRepository;
    private final MucDonHangRepository mucDonHangRepository;

    @PersistenceContext
    private EntityManager entityManager;

    // ===== Công khai: khung đánh giá ở trang sản phẩm =====

    @Transactional(readOnly = true)
    public DanhGiaSanPhamResponse cuaSanPham(String slug, Integer soSao, int trang, int kichThuoc) {
        SanPham sp = sanPhamDangBan(sanPhamRepository.findBySlug(slug).orElse(null));
        Map<Integer, Long> theoSao = new LinkedHashMap<>();
        for (int i = 5; i >= 1; i--) {
            theoSao.put(i, 0L);
        }
        danhGiaRepository.demTheoSao(sp.getId())
                .forEach(r -> theoSao.put(((Number) r[0]).intValue(), ((Number) r[1]).longValue()));
        PageRequest phanTrang = PageRequest.of(Math.max(trang, 0), Math.clamp(kichThuoc, 1, KICH_THUOC_TOI_DA),
                Sort.by(Sort.Order.desc("ngayTao"), Sort.Order.desc("id")));
        Integer locSao = soSao != null && soSao >= 1 && soSao <= 5 ? soSao : null;
        return new DanhGiaSanPhamResponse(sp.diemTrungBinh(), sp.getSoDanhGia(), theoSao, danhGiaRepository.demDaAn(sp.getId()),
                TrangResponse.tu(danhGiaRepository.dangHien(sp.getId(), locSao, phanTrang), DanhGiaResponse::tu));
    }

    // ===== Khách =====

    /** Khách đang xem có viết được đánh giá cho sản phẩm này không, kèm đánh giá đã gửi. */
    @Transactional(readOnly = true)
    public DieuKienDanhGiaResponse dieuKien(Long nguoiDungId, Long sanPhamId) {
        SanPham sp = sanPhamDangBan(sanPhamRepository.findById(sanPhamId).orElse(null));
        DanhGiaCuaToiResponse daGui = danhGiaRepository.findByNguoiDungIdAndSanPhamId(nguoiDungId, sp.getId())
                .map(DanhGiaCuaToiResponse::tu).orElse(null);
        String lyDo = lyDoKhongDuoc(nguoiDungId, sp.getId());
        return new DieuKienDanhGiaResponse(lyDo == null, lyDo, daGui);
    }

    /**
     * Gửi đánh giá (S11): chỉ khách đã mua và đã nhận sản phẩm; hiện ngay và tính vào điểm.
     * Đã có đánh giá thì sửa lại (đang bị ẩn thì hiện lại).
     * @return đánh giá sau khi lưu; moi = true khi vừa tạo
     */
    @Transactional
    public KetQuaGui gui(Long nguoiDungId, DanhGiaRequest req) {
        SanPham sp = khoaSanPham(sanPhamDangBan(sanPhamRepository.findById(req.sanPhamId()).orElse(null)).getId());
        String lyDo = lyDoKhongDuoc(nguoiDungId, sp.getId());
        if (lyDo != null) {
            throw NghiepVuException.khongCoQuyen(lyDo);
        }
        String noiDung = req.noiDung().trim();
        if (noiDung.length() < 10) {
            throw NghiepVuException.khongHopLe("noiDung", "Nhận xét từ 10 đến 1000 ký tự");
        }
        DanhGia cu = danhGiaRepository.findByNguoiDungIdAndSanPhamId(nguoiDungId, sp.getId()).orElse(null);
        if (cu == null) {
            NguoiDung nd = nguoiDungRepository.findById(nguoiDungId)
                    .orElseThrow(() -> NghiepVuException.khongTimThay("Không tìm thấy tài khoản"));
            DanhGia moi = danhGiaRepository.save(new DanhGia(nd, sp, req.soSao(), noiDung));
            if (moi.duocTinhDiem()) {
                sp.themDiem(moi.getSoSao());
            }
            log.info("Khách #{} gửi đánh giá #{} ({} sao) cho sản phẩm #{}", nguoiDungId, moi.getId(), req.soSao(), sp.getId());
            return new KetQuaGui(DanhGiaCuaToiResponse.tu(moi), true);
        }
        khoaDanhGia(cu);
        thayDoi(sp, cu, () -> cu.sua(req.soSao(), noiDung));
        log.info("Khách #{} sửa đánh giá #{} ({} sao)", nguoiDungId, cu.getId(), req.soSao());
        return new KetQuaGui(DanhGiaCuaToiResponse.tu(cu), false);
    }

    public record KetQuaGui(DanhGiaCuaToiResponse danhGia, boolean moi) {
    }

    /** Khách xóa đánh giá của mình. */
    @Transactional
    public void xoaCuaToi(Long nguoiDungId, Long id) {
        DanhGia d = danhGiaRepository.findById(id)
                .filter(x -> x.getNguoiDung().getId().equals(nguoiDungId))
                .orElseThrow(() -> NghiepVuException.khongTimThay("Không tìm thấy đánh giá"));
        SanPham sp = khoaSanPham(d.getSanPham().getId());
        khoaDanhGia(d);
        if (d.duocTinhDiem()) {
            sp.boDiem(d.getSoSao());
        }
        danhGiaRepository.delete(d);
        log.info("Khách #{} xóa đánh giá #{}", nguoiDungId, id);
    }

    // ===== Quản trị (S14) =====

    /** canTraLoi = chỉ đánh giá đang hiện, ≤ 3 sao, chưa trả lời (cũ nhất trước để xử lý lần lượt). */
    @Transactional(readOnly = true)
    public TrangResponse<DanhGiaQuanTriResponse> danhSachQuanTri(DanhGia.TinhTrang tinhTrang, boolean canTraLoi, Integer soSao,
                                                                 String tuKhoa, int trang, int kichThuoc) {
        Sort sapXep = canTraLoi
                ? Sort.by(Sort.Order.asc("ngayTao"), Sort.Order.asc("id"))
                : Sort.by(Sort.Order.desc("ngayTao"), Sort.Order.desc("id"));
        PageRequest phanTrang = PageRequest.of(Math.max(trang, 0), Math.clamp(kichThuoc, 1, KICH_THUOC_TOI_DA), sapXep);
        return TrangResponse.tu(danhGiaRepository.findAll(
                        DanhGiaDieuKien.quanTri(tinhTrang, canTraLoi, soSao, tuKhoa), phanTrang),
                DanhGiaQuanTriResponse::tu);
    }

    /** {DANG_HIEN, DA_AN, CAN_TRA_LOI} cho thẻ ở trang quản trị. */
    @Transactional(readOnly = true)
    public Map<String, Long> dem() {
        Map<String, Long> dem = new LinkedHashMap<>();
        dem.put(DanhGia.TinhTrang.DANG_HIEN.name(), danhGiaRepository.countByDangHienTrue());
        dem.put(DanhGia.TinhTrang.DA_AN.name(), danhGiaRepository.countByDangHienFalse());
        dem.put("CAN_TRA_LOI", danhGiaRepository.countByDangHienTrueAndTraLoiIsNullAndSoSaoLessThanEqual(
                DanhGiaRepository.SAO_CAN_TRA_LOI));
        return dem;
    }

    /** Ẩn vì vi phạm quy định nội dung – bắt buộc lý do (không có lý do "đánh giá xấu"). */
    @Transactional
    public DanhGiaQuanTriResponse an(Long id, LyDoAnDanhGia lyDo, Long nguoiXuLyId) {
        if (lyDo == null) {
            throw NghiepVuException.khongHopLe("lyDo", "Vui lòng chọn lý do ẩn");
        }
        String nguoi = tenNguoi(nguoiXuLyId);
        DanhGia d = timDanhGia(id);
        SanPham sp = khoaSanPham(d.getSanPham().getId());
        khoaDanhGia(d);
        if (!d.isDangHien()) {
            throw NghiepVuException.xungDot("Đánh giá này đã bị ẩn");
        }
        thayDoi(sp, d, () -> d.an(lyDo, nguoi));
        log.info("Người dùng #{} ẩn đánh giá #{} ({})", nguoiXuLyId, id, lyDo);
        return DanhGiaQuanTriResponse.tu(d);
    }

    /** Hiện lại đánh giá đã ẩn (ẩn nhầm). */
    @Transactional
    public DanhGiaQuanTriResponse hienLai(Long id, Long nguoiXuLyId) {
        String nguoi = tenNguoi(nguoiXuLyId);
        DanhGia d = timDanhGia(id);
        SanPham sp = khoaSanPham(d.getSanPham().getId());
        khoaDanhGia(d);
        if (d.isDangHien()) {
            throw NghiepVuException.xungDot("Đánh giá này đang hiện");
        }
        thayDoi(sp, d, () -> d.hienLai(nguoi));
        log.info("Người dùng #{} hiện lại đánh giá #{}", nguoiXuLyId, id);
        return DanhGiaQuanTriResponse.tu(d);
    }

    /** Cửa hàng trả lời công khai (gửi lại = sửa câu trả lời). Không ảnh hưởng điểm. */
    @Transactional
    public DanhGiaQuanTriResponse traLoi(Long id, String noiDung, Long nguoiXuLyId) {
        String nguoi = tenNguoi(nguoiXuLyId);
        DanhGia d = timDanhGia(id);
        khoaDanhGia(d);
        d.traLoi(noiDung.trim(), nguoi);
        log.info("Người dùng #{} trả lời đánh giá #{}", nguoiXuLyId, id);
        return DanhGiaQuanTriResponse.tu(d);
    }

    @Transactional
    public DanhGiaQuanTriResponse xoaTraLoi(Long id, Long nguoiXuLyId) {
        DanhGia d = timDanhGia(id);
        khoaDanhGia(d);
        d.xoaTraLoi();
        log.info("Người dùng #{} xóa câu trả lời của đánh giá #{}", nguoiXuLyId, id);
        return DanhGiaQuanTriResponse.tu(d);
    }

    /**
     * Chạy một lần lúc khởi động: các đánh giá "chờ duyệt" của bản cũ (duyệt trước) được hiện lên và cộng điểm.
     * Không còn dòng nào thì không làm gì.
     */
    @Transactional
    public int hienDanhGiaChoDuyetCu() {
        int so = 0;
        for (DanhGia d : danhGiaRepository.findByDangHienFalseAndNgayXuLyIsNull()) {
            SanPham sp = khoaSanPham(d.getSanPham().getId());
            khoaDanhGia(d);
            if (d.isDangHien() || d.getNgayXuLy() != null) {
                continue;
            }
            thayDoi(sp, d, d::hienKhiChuyenDoi);
            so++;
        }
        if (so > 0) {
            log.info("Đã hiện {} đánh giá còn chờ duyệt từ bản cũ (bỏ bước duyệt trước)", so);
        }
        return so;
    }

    /**
     * (Cho lát 11) Gọi trong cùng giao dịch khóa / mở khóa tài khoản, <b>trước</b> khi đổi dangHoatDong:
     * R18 khóa tài khoản thì đánh giá của người đó thôi được tính (và không hiện), mở khóa thì tính lại.
     */
    @Transactional
    public void truocKhiDoiTrangThaiTaiKhoan(Long nguoiDungId, boolean seHoatDong) {
        for (DanhGia d : danhGiaRepository.findByNguoiDungIdAndDangHienTrue(nguoiDungId)) {
            SanPham sp = khoaSanPham(d.getSanPham().getId());
            boolean dangTinh = d.duocTinhDiem();
            if (dangTinh && !seHoatDong) {
                sp.boDiem(d.getSoSao());
            } else if (!dangTinh && seHoatDong) {
                sp.themDiem(d.getSoSao());
            }
        }
    }

    // ===== Dùng chung =====

    /** null = được đánh giá; khác null = lý do không được (S11: chỉ đánh giá sản phẩm đã mua và đã nhận). */
    private String lyDoKhongDuoc(Long nguoiDungId, Long sanPhamId) {
        if (!mucDonHangRepository.daNhanSanPham(nguoiDungId, sanPhamId)) {
            return "Chỉ khách đã mua và đã nhận sản phẩm này mới viết được đánh giá";
        }
        return null;
    }

    /** Đổi một đánh giá rồi cộng / trừ điểm sản phẩm theo việc nó có còn được tính hay không. */
    private static void thayDoi(SanPham spDaKhoa, DanhGia d, Runnable doi) {
        boolean truoc = d.duocTinhDiem();
        int saoTruoc = d.getSoSao();
        doi.run();
        if (truoc) {
            spDaKhoa.boDiem(saoTruoc);
        }
        if (d.duocTinhDiem()) {
            spDaKhoa.themDiem(d.getSoSao());
        }
    }

    private static SanPham sanPhamDangBan(SanPham sp) {
        if (sp == null || !sp.isDangBan() || !sp.coBienTheDangBan()) {
            throw NghiepVuException.khongTimThay("Không tìm thấy sản phẩm hoặc sản phẩm đã ngừng bán");
        }
        return sp;
    }

    private DanhGia timDanhGia(Long id) {
        return danhGiaRepository.findById(id).orElseThrow(() -> NghiepVuException.khongTimThay("Không tìm thấy đánh giá"));
    }

    private String tenNguoi(Long nguoiDungId) {
        return DonHangService.tenNguoi(nguoiDungRepository.findById(nguoiDungId)
                .orElseThrow(() -> NghiepVuException.khongTimThay("Không tìm thấy tài khoản")));
    }

    /** Khóa dòng sản phẩm và đọc lại số mới nhất (bản trong bộ nhớ có thể đã cũ). */
    private SanPham khoaSanPham(Long id) {
        SanPham sp = sanPhamRepository.khoaTheoId(id)
                .orElseThrow(() -> NghiepVuException.khongTimThay("Không tìm thấy sản phẩm"));
        entityManager.refresh(sp, LockModeType.PESSIMISTIC_WRITE);
        return sp;
    }

    private void khoaDanhGia(DanhGia d) {
        entityManager.refresh(d, LockModeType.PESSIMISTIC_WRITE);
    }
}
