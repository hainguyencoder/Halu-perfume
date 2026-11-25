package com.halu.perfume.service;

import com.halu.perfume.dto.request.TaoNhanVienRequest;
import com.halu.perfume.dto.response.ChiTietNguoiDungResponse;
import com.halu.perfume.dto.response.DonHangTomTatResponse;
import com.halu.perfume.dto.response.NguoiDungQuanTriResponse;
import com.halu.perfume.dto.response.TrangResponse;
import com.halu.perfume.exception.NghiepVuException;
import com.halu.perfume.model.entity.NguoiDung;
import com.halu.perfume.model.enums.VaiTro;
import com.halu.perfume.repository.DanhGiaRepository;
import com.halu.perfume.repository.DiaChiRepository;
import com.halu.perfume.repository.DonHangRepository;
import com.halu.perfume.repository.NguoiDungDieuKien;
import com.halu.perfume.repository.NguoiDungRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Lát 11 – quản lý người dùng, phân quyền (UC14, sơ đồ trình tự S13). Chỉ chủ cửa hàng gọi (controller chặn).
 * <ul>
 *   <li>Tạo tài khoản nhân viên (email không trùng), gửi email báo tài khoản (không kèm mật khẩu).</li>
 *   <li>Đổi vai trò, khóa / mở khóa: không làm được trên tài khoản của chính mình (luôn còn ít nhất 1 chủ cửa hàng hoạt động).
 *       Đổi vai trò, khóa có hiệu lực ngay ở yêu cầu kế tiếp (NguoiDungJwtConverter đọc lại tài khoản mỗi lần).</li>
 *   <li>Khóa / mở khóa gọi DanhGiaService trước khi đổi dangHoatDong (R18: đánh giá của tài khoản bị khóa không hiện, không tính điểm).
 *       Đơn hàng, lịch sử cũ giữ nguyên (R10).</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class QuanLyNguoiDungService {

    private static final int KICH_THUOC_TOI_DA = 100;

    /** Nút trên trang chi tiết người dùng. */
    public enum ThaoTac {
        DOI_VAI_TRO,
        KHOA,
        MO_KHOA
    }

    private final NguoiDungRepository nguoiDungRepository;
    private final DonHangRepository donHangRepository;
    private final DiaChiRepository diaChiRepository;
    private final DanhGiaRepository danhGiaRepository;
    private final DanhGiaService danhGiaService;
    private final ThongBaoEmailService thongBaoEmail;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public TrangResponse<NguoiDungQuanTriResponse> danhSach(NguoiDungDieuKien.Nhom nhom, VaiTro vaiTro, String tuKhoa,
                                                           int trang, int kichThuoc, Long nguoiXemId) {
        var trangHoi = PageRequest.of(Math.max(0, trang), Math.clamp(kichThuoc, 1, KICH_THUOC_TOI_DA),
                Sort.by(Sort.Order.desc("ngayTao"), Sort.Order.desc("id")));
        Page<NguoiDung> ketQua = nguoiDungRepository.findAll(NguoiDungDieuKien.theo(nhom, vaiTro, tuKhoa), trangHoi);
        Map<Long, Long> soDon = new HashMap<>();
        if (!ketQua.isEmpty()) {
            for (Object[] dong : donHangRepository.demTheoNguoiDung(ketQua.map(NguoiDung::getId).getContent())) {
                soDon.put((Long) dong[0], ((Number) dong[1]).longValue());
            }
        }
        return TrangResponse.tu(ketQua, nd -> NguoiDungQuanTriResponse.tu(nd, soDon.getOrDefault(nd.getId(), 0L), nguoiXemId));
    }

    /** Số tài khoản cho các thẻ: KHACH_HANG, NHAN_VIEN (mọi vai trò khác khách), BI_KHOA, và từng vai trò. */
    @Transactional(readOnly = true)
    public Map<String, Long> dem() {
        Map<VaiTro, Long> theoVaiTro = new HashMap<>();
        for (Object[] dong : nguoiDungRepository.demTheoVaiTro()) {
            theoVaiTro.put((VaiTro) dong[0], ((Number) dong[1]).longValue());
        }
        Map<String, Long> kq = new LinkedHashMap<>();
        long khach = theoVaiTro.getOrDefault(VaiTro.KHACH_HANG, 0L);
        long tong = theoVaiTro.values().stream().mapToLong(Long::longValue).sum();
        kq.put(NguoiDungDieuKien.Nhom.KHACH_HANG.name(), khach);
        kq.put(NguoiDungDieuKien.Nhom.NHAN_VIEN.name(), tong - khach);
        kq.put(NguoiDungDieuKien.Nhom.BI_KHOA.name(), nguoiDungRepository.countByDangHoatDongFalse());
        for (VaiTro vt : VaiTro.values()) {
            if (vt != VaiTro.KHACH_HANG) {
                kq.put(vt.name(), theoVaiTro.getOrDefault(vt, 0L));
            }
        }
        return kq;
    }

    @Transactional(readOnly = true)
    public ChiTietNguoiDungResponse chiTiet(Long id, Long nguoiXemId) {
        return chiTiet(tim(id), nguoiXemId);
    }

    @Transactional
    public ChiTietNguoiDungResponse taoNhanVien(TaoNhanVienRequest req, Long chuId) {
        if (!req.vaiTro().laNhanVien()) {
            throw NghiepVuException.khongHopLe("vaiTro", "Tài khoản khách hàng do khách tự đăng ký; ở đây chỉ tạo tài khoản nhân viên");
        }
        String email = TaiKhoanService.chuanHoaEmail(req.email());
        if (nguoiDungRepository.existsByEmail(email)) {
            throw NghiepVuException.trung("email",
                    "Email này đã có tài khoản – tìm tài khoản đó trong danh sách rồi đổi vai trò nếu muốn cho làm nhân viên");
        }
        String sdt = req.soDienThoai() == null || req.soDienThoai().isBlank() ? null : req.soDienThoai().trim();
        NguoiDung moi = nguoiDungRepository.save(new NguoiDung(req.hoTen().trim(), email, sdt,
                passwordEncoder.encode(req.matKhau()), req.vaiTro()));
        NguoiDung chu = tim(chuId);
        thongBaoEmail.taiKhoanNhanVienMoi(moi, chu.getHoTen());
        log.info("Chủ cửa hàng #{} tạo tài khoản {} #{} {}", chuId, req.vaiTro(), moi.getId(), email);
        return chiTiet(moi, chuId);
    }

    @Transactional
    public ChiTietNguoiDungResponse doiVaiTro(Long id, VaiTro vaiTro, Long chuId) {
        NguoiDung nd = khoaDeSua(id, chuId, ThaoTac.DOI_VAI_TRO);
        VaiTro cu = nd.getVaiTro();
        if (cu == vaiTro) {
            throw NghiepVuException.xungDot("Tài khoản đã là " + vaiTro.ten());
        }
        nd.doiVaiTro(vaiTro);
        if (nd.isDangHoatDong()) {
            thongBaoEmail.vaiTroDaDoi(nd, cu);
        }
        log.info("Chủ cửa hàng #{} đổi vai trò tài khoản #{}: {} → {}", chuId, id, cu, vaiTro);
        return chiTiet(nd, chuId);
    }

    @Transactional
    public ChiTietNguoiDungResponse khoa(Long id, Long chuId) {
        NguoiDung nd = khoaDeSua(id, chuId, ThaoTac.KHOA);
        // R18: trừ điểm các đánh giá đang hiện của người này trước khi tài khoản thành "bị khóa"
        danhGiaService.truocKhiDoiTrangThaiTaiKhoan(id, false);
        nd.khoaTaiKhoan();
        log.info("Chủ cửa hàng #{} khóa tài khoản #{} {}", chuId, id, nd.getEmail());
        return chiTiet(nd, chuId);
    }

    @Transactional
    public ChiTietNguoiDungResponse moKhoa(Long id, Long chuId) {
        NguoiDung nd = khoaDeSua(id, chuId, ThaoTac.MO_KHOA);
        danhGiaService.truocKhiDoiTrangThaiTaiKhoan(id, true);
        nd.moKhoaTaiKhoan();
        log.info("Chủ cửa hàng #{} mở khóa tài khoản #{} {}", chuId, id, nd.getEmail());
        return chiTiet(nd, chuId);
    }

    // ----- Dùng chung -----

    /** Khóa dòng tài khoản rồi kiểm thao tác có làm được không (tài khoản của mình → 403, sai trạng thái → 409). */
    private NguoiDung khoaDeSua(Long id, Long chuId, ThaoTac t) {
        NguoiDung nd = nguoiDungRepository.khoaTheoId(id)
                .orElseThrow(() -> NghiepVuException.khongTimThay("Không tìm thấy tài khoản"));
        if (nd.getId().equals(chuId)) {
            throw NghiepVuException.khongCoQuyen("Không tự khóa hay đổi vai trò tài khoản của chính mình");
        }
        if (!thaoTac(nd, chuId).contains(t)) {
            throw NghiepVuException.xungDot(t == ThaoTac.KHOA ? "Tài khoản đã bị khóa" : "Tài khoản đang hoạt động");
        }
        return nd;
    }

    private static List<ThaoTac> thaoTac(NguoiDung nd, Long nguoiXemId) {
        if (nd.getId().equals(nguoiXemId)) {
            return List.of();
        }
        return List.of(ThaoTac.DOI_VAI_TRO, nd.isDangHoatDong() ? ThaoTac.KHOA : ThaoTac.MO_KHOA);
    }

    private ChiTietNguoiDungResponse chiTiet(NguoiDung nd, Long nguoiXemId) {
        Object[] tk = donHangRepository.thongKeCuaKhach(nd.getId()).getFirst();
        long soDon = so(tk[0]);
        long dangXuLy = so(tk[3]);
        var thongKe = new ChiTietNguoiDungResponse.ThongKe(soDon, so(tk[1]), so(tk[2]), dangXuLy, (LocalDateTime) tk[4],
                donHangRepository.tongDaTraCuaKhach(nd.getId()), diaChiRepository.countByNguoiDungId(nd.getId()),
                danhGiaRepository.countByNguoiDungId(nd.getId()));
        List<DonHangTomTatResponse> donGanDay = donHangRepository.findTop5ByNguoiDungIdOrderByNgayDatDescIdDesc(nd.getId())
                .stream().map(DonHangTomTatResponse::tu).toList();

        List<String> luuY = new ArrayList<>();
        if (nd.getId().equals(nguoiXemId)) {
            luuY.add("Đây là tài khoản của bạn: không tự khóa hay đổi vai trò (để cửa hàng luôn còn chủ cửa hàng quản lý).");
        } else if (nd.isDangHoatDong()) {
            luuY.add("Khóa tài khoản: người này bị đăng xuất ngay, không đăng nhập lại được; đơn hàng, lịch sử cũ vẫn giữ,"
                    + " đánh giá của họ tạm ẩn khỏi trang sản phẩm.");
            if (dangXuLy > 0) {
                luuY.add("Tài khoản đang có " + dangXuLy + " đơn chưa giao xong – khóa không hủy các đơn này, nhân viên vẫn xử lý bình thường.");
            }
        } else {
            luuY.add("Tài khoản đang bị khóa. Mở khóa thì người này đăng nhập lại được bằng mật khẩu cũ, đánh giá đã duyệt hiện lại.");
        }
        return new ChiTietNguoiDungResponse(NguoiDungQuanTriResponse.tu(nd, soDon, nguoiXemId), thongKe, donGanDay,
                thaoTac(nd, nguoiXemId).stream().map(Enum::name).toList(), luuY);
    }

    private NguoiDung tim(Long id) {
        return nguoiDungRepository.findById(id)
                .orElseThrow(() -> NghiepVuException.khongTimThay("Không tìm thấy tài khoản"));
    }

    private static long so(Object o) {
        return o == null ? 0 : ((Number) o).longValue();
    }
}
