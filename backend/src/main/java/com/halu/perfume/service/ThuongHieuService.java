package com.halu.perfume.service;

import com.halu.perfume.dto.request.ThuongHieuRequest;
import com.halu.perfume.dto.response.ThuongHieuResponse;
import com.halu.perfume.dto.response.TrangResponse;
import com.halu.perfume.exception.NghiepVuException;
import com.halu.perfume.integration.storage.LuuTruAnh;
import com.halu.perfume.model.entity.ThuongHieu;
import com.halu.perfume.repository.SanPhamRepository;
import com.halu.perfume.repository.ThuongHieuRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Thương hiệu (UC12). R8: xóa thương hiệu không được làm mất sản phẩm. */
@Slf4j
@Service
@RequiredArgsConstructor
public class ThuongHieuService {

    private static final long KHONG_CO_ID = 0L;
    private static final int KICH_THUOC_TOI_DA = 50;

    private final ThuongHieuRepository thuongHieuRepository;
    private final SanPhamRepository sanPhamRepository;
    private final LuuTruAnh luuTruAnh;

    @Transactional(readOnly = true)
    public List<ThuongHieuResponse> danhSach() {
        return thuongHieuRepository.findAllByOrderByTenAsc().stream().map(ThuongHieuResponse::tu).toList();
    }

    /** Trang quản trị: phân trang, xếp theo tên, lọc theo quốc gia (null = mọi quốc gia), kèm số sản phẩm. */
    @Transactional(readOnly = true)
    public TrangResponse<ThuongHieuResponse> danhSachQuanTri(String quocGia, int trang, int kichThuoc) {
        PageRequest phanTrang = PageRequest.of(Math.max(trang, 0), Math.clamp(kichThuoc, 1, KICH_THUOC_TOI_DA),
                Sort.by(Sort.Order.asc("ten"), Sort.Order.asc("id")));
        String qg = ChuanHoaChu.tenHoacNull(quocGia);
        Page<ThuongHieu> page = qg == null
                ? thuongHieuRepository.findAll(phanTrang)
                : thuongHieuRepository.findByQuocGia(qg, phanTrang);
        Map<Long, Long> dem = new HashMap<>();
        sanPhamRepository.demTheoThuongHieu().forEach(r -> dem.put((Long) r[0], (Long) r[1]));
        return TrangResponse.tu(page, th -> ThuongHieuResponse.tu(th, dem.getOrDefault(th.getId(), 0L)));
    }

    @Transactional(readOnly = true)
    public List<String> danhSachQuocGia() {
        return thuongHieuRepository.danhSachQuocGia();
    }

    @Transactional
    public ThuongHieuResponse tao(ThuongHieuRequest req, Long nguoiSua) {
        String ten = ChuanHoaChu.ten(req.ten());
        String logo = kiemTraLogo(req.logo(), null);
        kiemTraTen(ten, KHONG_CO_ID);
        ThuongHieu th = new ThuongHieu(ten, ChuanHoaChu.tenHoacNull(req.quocGia()));
        th.datLogo(logo);
        thuongHieuRepository.save(th);
        log.info("Người dùng #{} thêm thương hiệu #{} {}", nguoiSua, th.getId(), ten);
        return ThuongHieuResponse.tu(th, 0L);
    }

    @Transactional
    public ThuongHieuResponse sua(Long id, ThuongHieuRequest req, Long nguoiSua) {
        ThuongHieu th = tim(id);
        String ten = ChuanHoaChu.ten(req.ten());
        String logoCu = th.getLogo();
        String logo = kiemTraLogo(req.logo(), logoCu);
        kiemTraTen(ten, id);
        th.capNhat(ten, ChuanHoaChu.tenHoacNull(req.quocGia()));
        th.datLogo(logo);
        // Logo cũ là file đã tải lên máy (trước khi đổi sang link) thì xóa file khi không dùng nữa
        if (logoCu != null && !logoCu.equals(logo)) {
            luuTruAnh.xoaSauKhiLuu(List.of(logoCu));
        }
        log.info("Người dùng #{} sửa thương hiệu #{}", nguoiSua, id);
        return ThuongHieuResponse.tu(th, sanPhamRepository.countByThuongHieuId(id));
    }

    /** Chỉ xóa được thương hiệu chưa có sản phẩm nào. */
    @Transactional
    public void xoa(Long id, Long nguoiSua) {
        ThuongHieu th = tim(id);
        long soSanPham = sanPhamRepository.countByThuongHieuId(id);
        if (soSanPham > 0) {
            throw NghiepVuException.xungDot("Thương hiệu \"" + th.getTen() + "\" còn " + soSanPham
                    + " sản phẩm nên không xóa được. Có thể ẩn các sản phẩm đó thay vì xóa thương hiệu.");
        }
        if (th.getLogo() != null) {
            // Chỉ xóa được logo kiểu cũ (file trong /uploads); link ảnh trên web thì bỏ qua
            luuTruAnh.xoaSauKhiLuu(List.of(th.getLogo()));
        }
        thuongHieuRepository.delete(th);
        log.info("Người dùng #{} xóa thương hiệu #{} {}", nguoiSua, id, th.getTen());
    }

    public ThuongHieu tim(Long id) {
        return thuongHieuRepository.findById(id)
                .orElseThrow(() -> NghiepVuException.khongTimThay("Không tìm thấy thương hiệu"));
    }

    /**
     * Link logo: bỏ trống = không có logo; phải là link http / https đầy đủ (có tên miền).
     * Giữ nguyên logo đang có (kể cả file /uploads/... tải lên từ trước) thì không kiểm tra lại.
     */
    private static String kiemTraLogo(String logo, String logoHienTai) {
        String s = logo == null ? "" : logo.strip();
        if (s.isEmpty()) {
            return null;
        }
        if (s.equals(logoHienTai)) {
            return s;
        }
        if (!LinkAnh.hopLe(s)) {
            throw NghiepVuException.khongHopLe("logo", LinkAnh.LOI);
        }
        return s;
    }

    private void kiemTraTen(String ten, Long id) {
        if (ten.isEmpty()) {
            throw NghiepVuException.khongHopLe("ten", "Vui lòng nhập tên thương hiệu");
        }
        if (thuongHieuRepository.existsByTenAndIdNot(ten, id)) {
            throw NghiepVuException.trung("ten", "Tên thương hiệu đã có");
        }
    }
}
