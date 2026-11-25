package com.halu.perfume.service;

import com.halu.perfume.dto.request.DanhMucRequest;
import com.halu.perfume.dto.response.DanhMucResponse;
import com.halu.perfume.exception.NghiepVuException;
import com.halu.perfume.model.entity.DanhMuc;
import com.halu.perfume.repository.DanhMucRepository;
import com.halu.perfume.repository.SanPhamRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Danh mục sản phẩm (UC12). R7: xóa danh mục không được làm mất sản phẩm. */
@Slf4j
@Service
@RequiredArgsConstructor
public class DanhMucService {

    private static final long KHONG_CO_ID = 0L;

    private final DanhMucRepository danhMucRepository;
    private final SanPhamRepository sanPhamRepository;

    @Transactional(readOnly = true)
    public List<DanhMucResponse> danhSach() {
        return danhMucRepository.findAllByOrderByThuTuAscTenAsc().stream().map(DanhMucResponse::tu).toList();
    }

    /** Trang quản trị: kèm số sản phẩm (cả sản phẩm đang ẩn). */
    @Transactional(readOnly = true)
    public List<DanhMucResponse> danhSachQuanTri() {
        Map<Long, Long> dem = new HashMap<>();
        sanPhamRepository.demTheoDanhMuc().forEach(r -> dem.put((Long) r[0], (Long) r[1]));
        return danhMucRepository.findAllByOrderByThuTuAscTenAsc().stream()
                .map(dm -> DanhMucResponse.tu(dm, dem.getOrDefault(dm.getId(), 0L)))
                .toList();
    }

    @Transactional
    public DanhMucResponse tao(DanhMucRequest req, Long nguoiSua) {
        String ten = ChuanHoaChu.ten(req.ten());
        String slug = kiemTra(req, ten, KHONG_CO_ID);
        DanhMuc dm = danhMucRepository.save(new DanhMuc(ten, slug, thuTu(req), choPhepDoiTra(req)));
        log.info("Người dùng #{} thêm danh mục #{} {}", nguoiSua, dm.getId(), ten);
        return DanhMucResponse.tu(dm, 0L);
    }

    @Transactional
    public DanhMucResponse sua(Long id, DanhMucRequest req, Long nguoiSua) {
        DanhMuc dm = tim(id);
        String ten = ChuanHoaChu.ten(req.ten());
        String slug = kiemTra(req, ten, id);
        dm.capNhat(ten, slug, thuTu(req), choPhepDoiTra(req));
        log.info("Người dùng #{} sửa danh mục #{}", nguoiSua, id);
        return DanhMucResponse.tu(dm, sanPhamRepository.countByDanhMucId(id));
    }

    /** Chỉ xóa được danh mục rỗng; còn sản phẩm thì phải chuyển sản phẩm sang danh mục khác trước. */
    @Transactional
    public void xoa(Long id, Long nguoiSua) {
        DanhMuc dm = tim(id);
        long soSanPham = sanPhamRepository.countByDanhMucId(id);
        if (soSanPham > 0) {
            throw NghiepVuException.xungDot("Danh mục \"" + dm.getTen() + "\" còn " + soSanPham
                    + " sản phẩm. Hãy chuyển các sản phẩm sang danh mục khác trước khi xóa.");
        }
        danhMucRepository.delete(dm);
        log.info("Người dùng #{} xóa danh mục #{} {}", nguoiSua, id, dm.getTen());
    }

    public DanhMuc tim(Long id) {
        return danhMucRepository.findById(id)
                .orElseThrow(() -> NghiepVuException.khongTimThay("Không tìm thấy danh mục"));
    }

    /** Kiểm tra tên, slug không trùng; trả về slug sẽ lưu. */
    private String kiemTra(DanhMucRequest req, String ten, Long id) {
        Map<String, String> loi = new LinkedHashMap<>();
        if (ten.isEmpty()) {
            throw NghiepVuException.khongHopLe("ten", "Vui lòng nhập tên danh mục");
        }
        if (danhMucRepository.existsByTenAndIdNot(ten, id)) {
            loi.put("ten", "Tên danh mục đã có");
        }
        boolean tuTao = req.slug() == null || req.slug().isBlank();
        String slug = TaoSlug.tu(tuTao ? ten : req.slug(), 120);
        if (slug.isEmpty()) {
            loi.put(tuTao ? "ten" : "slug", "Slug phải có ít nhất 1 chữ cái hoặc chữ số không dấu");
        } else if (tuTao) {
            slug = TaoSlug.khongTrung(slug, s -> danhMucRepository.existsBySlugAndIdNot(s, id));
        } else if (danhMucRepository.existsBySlugAndIdNot(slug, id)) {
            loi.put("slug", "Slug đã được dùng cho danh mục khác");
        }
        if (!loi.isEmpty()) {
            throw NghiepVuException.nhieuLoi(loi);
        }
        return slug;
    }

    private static int thuTu(DanhMucRequest req) {
        return req.thuTu() == null ? 0 : req.thuTu();
    }

    /** (Lát 13) Bỏ trống = cho phép đổi trả. */
    private static boolean choPhepDoiTra(DanhMucRequest req) {
        return req.choPhepDoiTra() == null || req.choPhepDoiTra();
    }
}
