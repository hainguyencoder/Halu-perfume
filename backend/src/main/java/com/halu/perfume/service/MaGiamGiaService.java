package com.halu.perfume.service;

import com.halu.perfume.dto.request.MaGiamGiaRequest;
import com.halu.perfume.dto.response.GoiYMaResponse;
import com.halu.perfume.dto.response.MaGiamGiaResponse;
import com.halu.perfume.dto.response.TrangResponse;
import com.halu.perfume.exception.NghiepVuException;
import com.halu.perfume.model.entity.MaGiamGia;
import com.halu.perfume.model.enums.LoaiGiam;
import com.halu.perfume.repository.BannerRepository;
import com.halu.perfume.repository.DonHangRepository;
import com.halu.perfume.repository.MaGiamGiaRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Mã giảm giá: chủ cửa hàng quản lý (UC13, sơ đồ S12), khách áp dụng khi đặt hàng (S7).
 * Mã đã gắn với đơn thì không xóa được (đơn cũ tham chiếu R13): muốn ngừng thì sửa ngày hết hạn.
 * Khi đặt hàng, dòng mã được khóa (SELECT … FOR UPDATE) để hai khách không cùng dùng lượt cuối.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MaGiamGiaService {

    private static final int KICH_THUOC_TOI_DA = 100;
    private static final int SO_GOI_Y_TOI_DA = 5;
    private static final DateTimeFormatter NGAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final MaGiamGiaRepository maGiamGiaRepository;
    private final DonHangRepository donHangRepository;
    private final BannerRepository bannerRepository;

    @PersistenceContext
    private EntityManager entityManager;

    // ----- Quản trị -----

    @Transactional(readOnly = true)
    public TrangResponse<MaGiamGiaResponse> danhSach(String tuKhoa, int trang, int kichThuoc) {
        var trangHoi = PageRequest.of(Math.max(0, trang), Math.clamp(kichThuoc, 1, KICH_THUOC_TOI_DA),
                Sort.by(Sort.Order.desc("id")));
        String tk = tuKhoa == null ? "" : chuanHoa(tuKhoa);
        LocalDate homNay = LocalDate.now();
        return TrangResponse.tu(maGiamGiaRepository.findByMaContaining(tk, trangHoi),
                m -> MaGiamGiaResponse.tu(m, homNay));
    }

    @Transactional
    public MaGiamGiaResponse tao(MaGiamGiaRequest req, Long nguoiSua) {
        kiemTra(req, null);
        MaGiamGia m = new MaGiamGia(chuanHoa(req.ma()), req.loai(), req.giaTri(), so(req.giamToiDa()),
                so(req.donToiThieu()), req.ngayBatDau(), req.ngayHetHan(), req.soLuot());
        m.datCongKhai(Boolean.TRUE.equals(req.congKhai()));
        maGiamGiaRepository.save(m);
        log.info("Người dùng #{} thêm mã giảm giá #{} {}", nguoiSua, m.getId(), m.getMa());
        return MaGiamGiaResponse.tu(m, LocalDate.now());
    }

    /** Sửa không ảnh hưởng đơn đã đặt (đơn đã chép số tiền giảm). */
    @Transactional
    public MaGiamGiaResponse sua(Long id, MaGiamGiaRequest req, Long nguoiSua) {
        MaGiamGia m = maGiamGiaRepository.findById(id)
                .orElseThrow(() -> NghiepVuException.khongTimThay("Không tìm thấy mã giảm giá"));
        kiemTra(req, m);
        m.capNhat(chuanHoa(req.ma()), req.loai(), req.giaTri(), so(req.giamToiDa()), so(req.donToiThieu()),
                req.ngayBatDau(), req.ngayHetHan(), req.soLuot());
        m.datCongKhai(Boolean.TRUE.equals(req.congKhai()));
        log.info("Người dùng #{} sửa mã giảm giá #{} {}", nguoiSua, id, m.getMa());
        return MaGiamGiaResponse.tu(m, LocalDate.now());
    }

    @Transactional
    public void xoa(Long id, Long nguoiSua) {
        MaGiamGia m = maGiamGiaRepository.findById(id)
                .orElseThrow(() -> NghiepVuException.khongTimThay("Không tìm thấy mã giảm giá"));
        if (donHangRepository.existsByMaGiamGiaId(id)) {
            throw NghiepVuException.xungDot("Mã " + m.getMa()
                    + " đã được dùng cho đơn hàng nên không xóa được. Muốn ngừng áp dụng, hãy sửa ngày hết hạn về hôm qua.");
        }
        // Banner đang quảng cáo mã này thì bỏ gắn mã, giữ lại banner
        bannerRepository.findByMaGiamGiaId(id).forEach(b -> b.ganMa(null));
        maGiamGiaRepository.delete(m);
        log.info("Người dùng #{} xóa mã giảm giá #{} {}", nguoiSua, id, m.getMa());
    }

    // ----- Quảng bá, gợi ý (lát 5 nâng cấp 2026-11-20) -----

    /** Mã công khai còn dùng được về sau – để chủ cửa hàng chọn gắn lên banner. */
    @Transactional(readOnly = true)
    public List<MaGiamGiaResponse> choBanner() {
        LocalDate homNay = LocalDate.now();
        return maGiamGiaRepository.congKhaiConDung(homNay).stream().map(m -> MaGiamGiaResponse.tu(m, homNay)).toList();
    }

    /**
     * Gợi ý mã công khai đang áp dụng cho một tạm tính: mã đủ điều kiện trước (giảm nhiều trước),
     * rồi mã chưa đạt đơn tối thiểu (thiếu ít trước). Tối đa SO_GOI_Y_TOI_DA mã. Không áp mã nào.
     */
    @Transactional(readOnly = true)
    public List<GoiYMaResponse> goiY(long tamTinh) {
        long tt = Math.max(0, tamTinh);
        List<GoiYMaResponse> du = new ArrayList<>();
        List<GoiYMaResponse> chuaDu = new ArrayList<>();
        for (MaGiamGia m : maGiamGiaRepository.congKhaiDangApDung(LocalDate.now())) {
            long giam = m.tinhGiam(tt);
            if (giam > 0) {
                du.add(new GoiYMaResponse(m.getMa(), MaGiamGiaResponse.moTa(m), true, giam, 0, false));
            } else if (m.getDonToiThieu() > tt) {
                chuaDu.add(new GoiYMaResponse(m.getMa(), MaGiamGiaResponse.moTa(m), false, 0,
                        m.getDonToiThieu() - tt, false));
            }
        }
        du.sort(Comparator.comparingLong(GoiYMaResponse::giamDuKien).reversed().thenComparing(GoiYMaResponse::ma));
        chuaDu.sort(Comparator.comparingLong(GoiYMaResponse::conThieu).thenComparing(GoiYMaResponse::ma));
        List<GoiYMaResponse> kq = new ArrayList<>();
        for (int i = 0; i < du.size(); i++) {
            GoiYMaResponse g = du.get(i);
            kq.add(i == 0 ? new GoiYMaResponse(g.ma(), g.moTa(), true, g.giamDuKien(), 0, true) : g);
        }
        kq.addAll(chuaDu);
        return kq.size() > SO_GOI_Y_TOI_DA ? List.copyOf(kq.subList(0, SO_GOI_Y_TOI_DA)) : kq;
    }

    private void kiemTra(MaGiamGiaRequest req, MaGiamGia hienTai) {
        Map<String, String> loi = new LinkedHashMap<>();
        String ma = chuanHoa(req.ma());
        if (maGiamGiaRepository.existsByMaAndIdNot(ma, hienTai == null ? 0L : hienTai.getId())) {
            loi.put("ma", "Mã " + ma + " đã tồn tại");
        }
        if (req.loai() == LoaiGiam.PHAN_TRAM && req.giaTri() > 100) {
            loi.put("giaTri", "Phần trăm giảm từ 1 đến 100");
        }
        if (req.loai() == LoaiGiam.SO_TIEN && req.giaTri() < 1_000) {
            loi.put("giaTri", "Số tiền giảm ít nhất 1.000 ₫");
        }
        if (req.ngayHetHan().isBefore(req.ngayBatDau())) {
            loi.put("ngayHetHan", "Ngày hết hạn phải từ ngày bắt đầu trở đi");
        } else if (hienTai == null && req.ngayHetHan().isBefore(LocalDate.now())) {
            loi.put("ngayHetHan", "Ngày hết hạn đã qua");
        }
        if (hienTai != null && req.soLuot() < hienTai.getDaDung()) {
            loi.put("soLuot", "Mã đang được dùng cho " + hienTai.getDaDung() + " đơn, số lượt không được nhỏ hơn");
        }
        if (!loi.isEmpty()) {
            throw NghiepVuException.nhieuLoi(loi);
        }
    }

    // ----- Dùng khi khách đặt hàng -----

    /**
     * Tìm mã và kiểm tra dùng được cho tạm tính này (không khóa, dùng cho xem trước). Lỗi gắn vào ô "maGiamGia".
     * Cố ý KHÔNG có @Transactional: người gọi bắt lỗi để hiện cạnh ô mã; nếu lỗi đi qua một @Transactional
     * lồng nhau thì cả giao dịch bị đánh dấu rollback và trả 500.
     */
    public MaGiamGia timDeXem(String ma, long tamTinh) {
        MaGiamGia m = maGiamGiaRepository.findByMa(chuanHoa(ma))
                .orElseThrow(() -> NghiepVuException.khongHopLe("maGiamGia", "Mã giảm giá không tồn tại"));
        kiemDungDuoc(m, tamTinh);
        return m;
    }

    /**
     * Khóa mã, kiểm tra còn dùng được rồi tăng lượt dùng. Gọi trong @Transactional của đặt hàng;
     * đặt hàng lỗi thì lượt dùng tự hoàn lại cùng giao dịch.
     * refresh sau câu khóa đọc lại daDung mới nhất nhờ mức cô lập READ COMMITTED (xem KhoService.khoaBienThe, lỗi L-02).
     */
    public MaGiamGia dungMa(String ma, long tamTinh) {
        MaGiamGia m = maGiamGiaRepository.khoaTheoMa(chuanHoa(ma))
                .orElseThrow(() -> NghiepVuException.khongHopLe("maGiamGia", "Mã giảm giá không tồn tại"));
        entityManager.refresh(m, LockModeType.PESSIMISTIC_WRITE);
        kiemDungDuoc(m, tamTinh);
        m.tangLuotDung();
        return m;
    }

    /** Trả lại lượt dùng khi đơn dùng mã bị hủy. Gọi trong @Transactional của việc hủy đơn. */
    public void traLuot(Long maGiamGiaId) {
        maGiamGiaRepository.khoaTheoId(maGiamGiaId).ifPresent(m -> {
            entityManager.refresh(m, LockModeType.PESSIMISTIC_WRITE);
            m.giamLuotDung();
        });
    }

    private static void kiemDungDuoc(MaGiamGia m, long tamTinh) {
        LocalDate homNay = LocalDate.now();
        String lyDo = null;
        if (m.chuaBatDau(homNay)) {
            lyDo = "Mã " + m.getMa() + " áp dụng từ ngày " + m.getNgayBatDau().format(NGAY);
        } else if (m.daHetHan(homNay)) {
            lyDo = "Mã " + m.getMa() + " đã hết hạn";
        } else if (m.hetLuot()) {
            lyDo = "Mã " + m.getMa() + " đã hết lượt sử dụng";
        } else if (tamTinh < m.getDonToiThieu()) {
            lyDo = "Mã " + m.getMa() + " áp dụng cho đơn từ " + DinhDangTien.tu(m.getDonToiThieu())
                    + " (còn thiếu " + DinhDangTien.tu(m.getDonToiThieu() - tamTinh) + ")";
        } else if (m.tinhGiam(tamTinh) <= 0) {
            lyDo = "Mã " + m.getMa() + " không giảm được cho đơn này";
        }
        if (lyDo != null) {
            throw NghiepVuException.khongHopLe("maGiamGia", lyDo);
        }
    }

    /** Mã lưu chữ in hoa, không khoảng trắng. */
    public static String chuanHoa(String ma) {
        return ma == null ? "" : ma.trim().toUpperCase(Locale.ROOT);
    }

    private static long so(Long giaTri) {
        return giaTri == null ? 0 : giaTri;
    }
}
