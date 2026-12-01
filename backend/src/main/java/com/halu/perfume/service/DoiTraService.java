package com.halu.perfume.service;

import com.halu.perfume.dto.request.HoanTatDoiTraRequest;
import com.halu.perfume.dto.request.KiemTraDoiTraRequest;
import com.halu.perfume.dto.request.MucDatRequest;
import com.halu.perfume.dto.request.YeuCauDoiTraRequest;
import com.halu.perfume.dto.response.DieuKienDoiTraResponse;
import com.halu.perfume.dto.response.TrangResponse;
import com.halu.perfume.dto.response.YeuCauDoiTraQuanTriResponse;
import com.halu.perfume.dto.response.YeuCauDoiTraResponse;
import com.halu.perfume.dto.response.YeuCauDoiTraTomTatResponse;
import com.halu.perfume.exception.NghiepVuException;
import com.halu.perfume.integration.storage.LuuTruAnh;
import com.halu.perfume.model.entity.BienThe;
import com.halu.perfume.model.entity.DonHang;
import com.halu.perfume.model.entity.HinhAnh;
import com.halu.perfume.model.entity.MucDoiTra;
import com.halu.perfume.model.entity.MucDonHang;
import com.halu.perfume.model.entity.NguoiDung;
import com.halu.perfume.model.entity.ThanhToan;
import com.halu.perfume.model.entity.YeuCauDoiTra;
import com.halu.perfume.model.enums.BuocDoiTra;
import com.halu.perfume.model.enums.HinhThucDT;
import com.halu.perfume.model.enums.TrangThaiDT;
import com.halu.perfume.model.enums.TrangThaiDon;
import com.halu.perfume.model.enums.TrangThaiTT;
import com.halu.perfume.model.enums.VaiTro;
import com.halu.perfume.repository.DonHangRepository;
import com.halu.perfume.repository.NguoiDungRepository;
import com.halu.perfume.repository.YeuCauDoiTraDieuKien;
import com.halu.perfume.repository.YeuCauDoiTraRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * Đổi trả, hoàn tiền (lát 9; UC06, UC20; sơ đồ S10, S18, hoạt động 2.3).
 * <ol>
 *   <li>Khách gửi yêu cầu cho đơn đã giao, còn hạn (app.doi-tra.so-ngay kể từ lúc nhận hàng): chọn chai, số lượng,
 *       đổi hàng / hoàn tiền, lý do, ảnh → CHO_DUYET.</li>
 *   <li>NV bán hàng duyệt (hướng dẫn gửi hàng về) → DA_DUYET, hoặc từ chối kèm lý do → TU_CHOI.</li>
 *   <li>NV kho nhận hàng, ghi số chai hỏng từng dòng: chai nguyên vẹn nhập lại kho (NHAP_TRA), chai hỏng ghi HONG.</li>
 *   <li>NV bán hàng hoàn tất: hoàn tiền (ThanhToan → HOAN_TIEN, cộng soTienHoan) hoặc tạo đơn đổi → HOAN_TAT.</li>
 * </ol>
 * Đơn đã giao hết hạn đổi trả và không còn yêu cầu đang xử lý thì tác vụ định kỳ chuyển sang HOAN_TAT.
 * Mỗi thao tác khóa yêu cầu (hoặc đơn) trước khi kiểm tra, giống XuLyDonService.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DoiTraService {

    /** Thao tác nhân viên trên một yêu cầu; danh sách được làm trả về trong YeuCauDoiTraQuanTriResponse.thaoTac. */
    public enum ThaoTac {
        DUYET, TU_CHOI, KIEM_TRA, HOAN_TAT,
        /** (Lát 9 nâng cấp 2026-11-24) NV kho sửa số chai hỏng đã ghi nhầm. */
        SUA_KIEM_TRA
    }

    private static final int KICH_THUOC_TOI_DA = 100;

    private final YeuCauDoiTraRepository yeuCauRepository;
    private final DonHangRepository donHangRepository;
    private final NguoiDungRepository nguoiDungRepository;
    private final DonHangService donHangService;
    private final DatHangService datHangService;
    private final KhoService khoService;
    private final LuuTruAnh luuTruAnh;
    private final ThongBaoEmailService thongBaoEmail;

    @Value("${app.doi-tra.so-ngay:7}")
    private int soNgayDoiTra;

    // ===================== Khách (UC06, S10) =====================

    /** Đơn của khách đổi trả được không, hạn tới khi nào, mỗi dòng còn trả được mấy chai, các yêu cầu đã gửi. */
    @Transactional(readOnly = true)
    public DieuKienDoiTraResponse dieuKien(Long nguoiDungId, String maDon) {
        DonHang d = donCuaKhach(nguoiDungId, maDon);
        Map<Long, Integer> daYeuCau = daYeuCauTheoMuc(d.getId());
        List<DieuKienDoiTraResponse.Dong> dong = d.getDanhSachMuc().stream().map(m -> {
            int da = daYeuCau.getOrDefault(m.getId(), 0);
            return new DieuKienDoiTraResponse.Dong(m.getId(), m.getTenSanPham(), m.getDungTichMl(),
                    m.getBienThe().getSanPham().anhChinh().map(HinhAnh::getUrl).orElse(null), m.getDonGia(),
                    m.getSoLuong(), da, conTraDuoc(m, da), m.isDoiTraDuoc());
        }).toList();
        List<YeuCauDoiTraTomTatResponse> yeuCau = yeuCauRepository.findByDonHangIdOrderByIdDesc(d.getId()).stream()
                .map(YeuCauDoiTraTomTatResponse::tu).toList();
        String lyDo = lyDoKhongYeuCauDuoc(d, dong.stream().mapToInt(DieuKienDoiTraResponse.Dong::conTraDuoc).sum());
        return new DieuKienDoiTraResponse(lyDo == null, lyDo, soNgayDoiTra, d.thoiDiemGiao(), hanDoiTra(d), dong, yeuCau,
                canTaiKhoanHoan(d));
    }

    /** Khách gửi yêu cầu (S10). Kiểm tra trong lúc khóa đơn để hai lần bấm không tạo hai yêu cầu. */
    @Transactional
    public YeuCauDoiTraResponse taoYeuCau(Long nguoiDungId, YeuCauDoiTraRequest req, MultipartFile anh,
                                          MultipartFile anhQr) {
        DonHang tim = donCuaKhach(nguoiDungId, req.maDon());
        DonHang d = donHangRepository.khoaTheoId(tim.getId())
                .orElseThrow(() -> NghiepVuException.khongTimThay("Không tìm thấy đơn hàng"));
        Map<Long, Integer> daYeuCau = daYeuCauTheoMuc(d.getId());
        int conTra = d.getDanhSachMuc().stream()
                .mapToInt(m -> conTraDuoc(m, daYeuCau.getOrDefault(m.getId(), 0))).sum();
        String lyDoKhong = lyDoKhongYeuCauDuoc(d, conTra);
        if (lyDoKhong != null) {
            throw NghiepVuException.xungDot(lyDoKhong);
        }

        Map<Long, MucDonHang> mucTheoId = new HashMap<>();
        d.getDanhSachMuc().forEach(m -> mucTheoId.put(m.getId(), m));
        Map<Long, Integer> chon = new LinkedHashMap<>();
        for (YeuCauDoiTraRequest.MucTraRequest m : req.muc()) {
            if (m.soLuong() == null || m.soLuong() <= 0) {
                continue; // dòng khách không chọn
            }
            if (!mucTheoId.containsKey(m.mucDonHangId())) {
                throw NghiepVuException.khongHopLe("muc", "Sản phẩm không thuộc đơn " + d.getMaDon());
            }
            MucDonHang md = mucTheoId.get(m.mucDonHangId());
            if (!md.isDoiTraDuoc()) {
                throw NghiepVuException.khongHopLe("muc", md.getTenSanPham() + " " + md.getDungTichMl()
                        + "ml là hàng chiết, không áp dụng đổi trả");
            }
            chon.merge(m.mucDonHangId(), m.soLuong(), Integer::sum);
        }
        if (chon.isEmpty()) {
            throw NghiepVuException.khongHopLe("muc", "Vui lòng chọn ít nhất 1 sản phẩm muốn đổi trả");
        }
        List<String> loi = new ArrayList<>();
        chon.forEach((id, sl) -> {
            MucDonHang m = mucTheoId.get(id);
            int con = m.getSoLuong() - daYeuCau.getOrDefault(id, 0);
            if (sl > con) {
                loi.add(m.getTenSanPham() + " " + m.getDungTichMl() + "ml: chỉ còn trả được " + Math.max(0, con) + " chai");
            }
        });
        if (!loi.isEmpty()) {
            throw NghiepVuException.khongHopLe("muc", String.join("; ", loi));
        }
        String lyDo = req.lyDo().trim();
        if (lyDo.length() < 5) {
            throw NghiepVuException.khongHopLe("lyDo", "Vui lòng mô tả rõ hơn lý do đổi trả");
        }
        TaiKhoanNhan tk = kiemTaiKhoanNhan(d, req, anhQr);

        String urlAnh = anh != null && !anh.isEmpty() ? luuTruAnh.luu(anh, "doi-tra", "anh") : null;
        YeuCauDoiTra y = new YeuCauDoiTra(d, req.hinhThuc(), lyDo, urlAnh);
        if (tk != null) {
            String urlQr = tk.coQr() ? luuTruAnh.luu(anhQr, "doi-tra", "qr") : null;
            y.ganTaiKhoanNhan(tk.nganHang(), tk.soTaiKhoan(), tk.chuTaiKhoan(), urlQr);
        }
        chon.forEach((id, sl) -> y.themMuc(mucTheoId.get(id), sl));
        yeuCauRepository.save(y);
        log.info("Khách #{} gửi yêu cầu đổi trả #{} ({}) cho đơn {}: {} chai", nguoiDungId, y.getId(), y.getHinhThuc(),
                d.getMaDon(), y.tongSoLuong());
        return YeuCauDoiTraResponse.tu(y, false);
    }

    @Transactional(readOnly = true)
    public TrangResponse<YeuCauDoiTraTomTatResponse> cuaKhach(Long nguoiDungId, int trang, int kichThuoc) {
        var trangHoi = PageRequest.of(Math.max(0, trang), Math.clamp(kichThuoc, 1, 50),
                Sort.by(Sort.Direction.DESC, "ngayTao", "id"));
        return TrangResponse.tu(yeuCauRepository.cuaKhach(nguoiDungId, trangHoi), YeuCauDoiTraTomTatResponse::tu);
    }

    @Transactional(readOnly = true)
    public YeuCauDoiTraResponse chiTietCuaKhach(Long nguoiDungId, Long id) {
        YeuCauDoiTra y = yeuCauRepository.cuaKhach(id, nguoiDungId)
                .orElseThrow(() -> NghiepVuException.khongTimThay("Không tìm thấy yêu cầu đổi trả"));
        return YeuCauDoiTraResponse.tu(y, false);
    }

    // ===================== Nhân viên (UC20, S18) =====================

    @Transactional(readOnly = true)
    public TrangResponse<YeuCauDoiTraTomTatResponse> danhSach(BuocDoiTra buoc, HinhThucDT hinhThuc, String tuKhoa,
                                                              int trang, int kichThuoc) {
        // Việc đang chờ: cũ nhất trước (xử lý theo lượt); đã xong: mới nhất trước
        boolean dangCho = buoc == BuocDoiTra.CHO_DUYET || buoc == BuocDoiTra.CHO_KIEM_TRA || buoc == BuocDoiTra.CHO_HOAN_TAT;
        Sort.Direction huong = dangCho ? Sort.Direction.ASC : Sort.Direction.DESC;
        var trangHoi = PageRequest.of(Math.max(0, trang), Math.clamp(kichThuoc, 1, KICH_THUOC_TOI_DA),
                Sort.by(huong, "ngayTao", "id"));
        return TrangResponse.tu(yeuCauRepository.findAll(YeuCauDoiTraDieuKien.theo(buoc, hinhThuc, tuKhoa), trangHoi),
                YeuCauDoiTraTomTatResponse::tu);
    }

    /** Số yêu cầu theo từng bước (các thẻ đầu trang, thẻ "Đổi trả cần xử lý" ở Tổng quan). */
    @Transactional(readOnly = true)
    public Map<BuocDoiTra, Long> dem() {
        Map<BuocDoiTra, Long> kq = new EnumMap<>(BuocDoiTra.class);
        kq.put(BuocDoiTra.CHO_DUYET, yeuCauRepository.countByTrangThai(TrangThaiDT.CHO_DUYET));
        kq.put(BuocDoiTra.CHO_KIEM_TRA, yeuCauRepository.countByTrangThaiAndNgayKiemTraIsNull(TrangThaiDT.DA_DUYET));
        kq.put(BuocDoiTra.CHO_HOAN_TAT, yeuCauRepository.countByTrangThaiAndNgayKiemTraIsNotNull(TrangThaiDT.DA_DUYET));
        kq.put(BuocDoiTra.HOAN_TAT, yeuCauRepository.countByTrangThai(TrangThaiDT.HOAN_TAT));
        kq.put(BuocDoiTra.TU_CHOI, yeuCauRepository.countByTrangThai(TrangThaiDT.TU_CHOI));
        return kq;
    }

    @Transactional(readOnly = true)
    public YeuCauDoiTraQuanTriResponse chiTiet(Long id, Long nguoiId) {
        YeuCauDoiTra y = yeuCauRepository.findById(id)
                .orElseThrow(() -> NghiepVuException.khongTimThay("Không tìm thấy yêu cầu đổi trả"));
        return xem(y, nguoi(nguoiId).getVaiTro());
    }

    /** NV bán hàng duyệt, kèm hướng dẫn gửi hàng về (tùy chọn): CHO_DUYET → DA_DUYET, email cho khách. */
    @Transactional
    public YeuCauDoiTraQuanTriResponse duyet(Long id, String huongDan, Long nguoiId) {
        NguoiDung nv = nguoi(nguoiId);
        YeuCauDoiTra y = khoa(id);
        kiem(y, nv, ThaoTac.DUYET);
        y.duyet(DonHangService.tenNguoi(nv), rongThanhNull(huongDan));
        thongBaoEmail.doiTraDuocDuyet(y);
        log.info("{} duyệt yêu cầu đổi trả #{} (đơn {})", DonHangService.tenNguoi(nv), id, y.getDonHang().getMaDon());
        return xem(y, nv.getVaiTro());
    }

    /**
     * Từ chối kèm lý do (bắt buộc): lúc chờ duyệt, hoặc đã duyệt mà khách không gửi hàng / kho chưa kiểm tra.
     * Không gửi email (nâng cấp 2026-11-20): khách xem lý do trên trang yêu cầu đổi trả.
     */
    @Transactional
    public YeuCauDoiTraQuanTriResponse tuChoi(Long id, String lyDo, Long nguoiId) {
        NguoiDung nv = nguoi(nguoiId);
        YeuCauDoiTra y = khoa(id);
        kiem(y, nv, ThaoTac.TU_CHOI);
        String ld = rongThanhNull(lyDo);
        if (ld == null) {
            throw NghiepVuException.khongHopLe("phanHoi", "Vui lòng nhập lý do từ chối (gửi cho khách)");
        }
        y.tuChoi(DonHangService.tenNguoi(nv), ld);
        log.info("{} từ chối yêu cầu đổi trả #{}: {}", DonHangService.tenNguoi(nv), id, ld);
        return xem(y, nv.getVaiTro());
    }

    /**
     * NV kho nhận hàng khách gửi về và kiểm tra (hoạt động 2.3): mỗi dòng ghi số chai hỏng.
     * Chai nguyên vẹn → nhập lại kho (NHAP_TRA, bán tiếp được); chai hỏng → ghi nhận về rồi ghi HONG (kèm ảnh khách gửi).
     */
    @Transactional
    public YeuCauDoiTraQuanTriResponse kiemTra(Long id, KiemTraDoiTraRequest req, Long nguoiId) {
        NguoiDung nv = nguoi(nguoiId);
        String nguoi = DonHangService.tenNguoi(nv);
        YeuCauDoiTra y = khoa(id);
        kiem(y, nv, ThaoTac.KIEM_TRA);
        Map<Long, Integer> soHong = new HashMap<>();
        for (KiemTraDoiTraRequest.DongKiemTra dk : req.muc()) {
            soHong.put(dk.mucDoiTraId(), dk.soHong());
        }
        Map<String, String> loi = new LinkedHashMap<>();
        for (MucDoiTra m : y.getDanhSachMuc()) {
            Integer h = soHong.get(m.getId());
            if (h == null) {
                loi.put("soHong." + m.getId(), "Vui lòng nhập số chai hỏng (0 nếu nguyên vẹn)");
            } else if (h < 0 || h > m.getSoLuong()) {
                loi.put("soHong." + m.getId(), "Số chai hỏng phải từ 0 tới " + m.getSoLuong());
            }
        }
        if (req.phiShipHoanVe() == null) {
            loi.put("phiShipHoanVe", "Vui lòng nhập phí ship cửa hàng đã trả cho kiện hàng về (0 nếu không mất phí)");
        }
        if (!loi.isEmpty()) {
            throw NghiepVuException.nhieuLoi(loi);
        }
        String ghiChuKho = "Hàng trả, yêu cầu đổi trả #" + y.getId() + " đơn " + y.getDonHang().getMaDon();
        // Khóa biến thể theo thứ tự id để hai giao dịch không chờ nhau vòng tròn
        List<MucDoiTra> theoThuTu = y.getDanhSachMuc().stream()
                .sorted(Comparator.comparing(m -> m.getMucDonHang().getBienThe().getId())).toList();
        for (MucDoiTra m : theoThuTu) {
            m.ghiSoHong(soHong.get(m.getId()));
            BienThe bt = khoService.khoaBienThe(m.getMucDonHang().getBienThe().getId());
            if (m.soNguyenVen() > 0) {
                khoService.nhapTra(bt, m.soNguyenVen(), ghiChuKho + " (nguyên vẹn)", nguoi);
            }
            if (m.getSoHong() > 0) {
                khoService.nhapTraHong(bt, m.getSoHong(), ghiChuKho + " (hỏng)", y.getAnh(), nguoi);
            }
        }
        y.ghiKetQuaKiemTra(nguoi, rongThanhNull(req.ghiChu()), req.phiShipHoanVe());
        log.info("{} kiểm tra hàng trả #{}: {}, phí ship hoàn về {}", nguoi, id, y.getKetQuaKiemTra(), req.phiShipHoanVe());
        return xem(y, nv.getVaiTro());
    }

    /**
     * (Lát 9 nâng cấp 2026-11-24) NV kho sửa kết quả kiểm tra ghi nhầm – sau khi đã kiểm tra, kể cả khi yêu cầu đã hoàn tất.
     * Mỗi dòng nhập lại số chai hỏng đúng; lý do sửa bắt buộc (ô ghiChu). Chênh lệch được ghi kho:
     * bớt chai hỏng (báo hỏng nhầm) → nhập lại tồn bán được (NHAP_TRA); thêm chai hỏng → ghi HONG (chỉ trừ được chai chưa
     * bán / chưa giữ cho đơn khác). Không đổi tiền đã hoàn hay đơn đổi hàng.
     */
    @Transactional
    public YeuCauDoiTraQuanTriResponse suaKiemTra(Long id, KiemTraDoiTraRequest req, Long nguoiId) {
        NguoiDung nv = nguoi(nguoiId);
        String nguoi = DonHangService.tenNguoi(nv);
        YeuCauDoiTra y = khoa(id);
        kiem(y, nv, ThaoTac.SUA_KIEM_TRA);
        String lyDo = rongThanhNull(req.ghiChu());
        Map<Long, Integer> soHong = new HashMap<>();
        for (KiemTraDoiTraRequest.DongKiemTra dk : req.muc()) {
            soHong.put(dk.mucDoiTraId(), dk.soHong());
        }
        Map<String, String> loi = new LinkedHashMap<>();
        boolean coDoi = false;
        for (MucDoiTra m : y.getDanhSachMuc()) {
            Integer h = soHong.get(m.getId());
            if (h == null) {
                loi.put("soHong." + m.getId(), "Vui lòng nhập số chai hỏng (0 nếu nguyên vẹn)");
            } else if (h < 0 || h > m.getSoLuong()) {
                loi.put("soHong." + m.getId(), "Số chai hỏng phải từ 0 tới " + m.getSoLuong());
            } else if (h.intValue() != m.getSoHong()) {
                coDoi = true;
            }
        }
        // (Nâng cấp 2026-11-26) Sửa luôn phí ship hoàn về: trống = giữ số cũ
        Long phiCu = y.getPhiShipHoanVe();
        Long phiMoi = req.phiShipHoanVe();
        boolean doiPhi = phiMoi != null && !phiMoi.equals(phiCu);
        if (lyDo == null) {
            loi.put("ghiChu", "Vui lòng nhập lý do sửa (ví dụ: kiểm tra lại thấy chai còn nguyên seal)");
        }
        if (!loi.isEmpty()) {
            throw NghiepVuException.nhieuLoi(loi);
        }
        if (!coDoi && !doiPhi) {
            throw NghiepVuException.khongHopLe("muc", "Số chai hỏng và phí ship hoàn về không thay đổi so với lần kiểm tra trước");
        }

        String ghiChuKho = "Sửa kết quả kiểm tra hàng trả #" + y.getId() + " đơn " + y.getDonHang().getMaDon() + ": " + lyDo;
        List<String> tomTat = new ArrayList<>();
        List<MucDoiTra> theoThuTu = y.getDanhSachMuc().stream()
                .sorted(Comparator.comparing(m -> m.getMucDonHang().getBienThe().getId())).toList();
        for (MucDoiTra m : theoThuTu) {
            int cu = m.getSoHong();
            int moi = soHong.get(m.getId());
            if (moi == cu) {
                continue;
            }
            BienThe bt = khoService.khoaBienThe(m.getMucDonHang().getBienThe().getId());
            String ten = m.getMucDonHang().getTenSanPham() + " " + m.getMucDonHang().getDungTichMl() + "ml";
            if (moi < cu) {
                khoService.nhapTra(bt, cu - moi, ghiChuKho + " (" + (cu - moi) + " chai báo hỏng nhầm, nhập lại bán)", nguoi);
            } else {
                int them = moi - cu;
                if (them > bt.conLai()) {
                    throw NghiepVuException.khongHopLe("soHong." + m.getId(), ten + ": kho chỉ còn " + bt.conLai()
                            + " chai chưa bán / chưa giữ cho đơn, không trừ được " + them + " chai hỏng."
                            + " Nếu chai đã bán đi, xử lý bằng phiếu kiểm kê / hàng hỏng ở trang Tồn kho.");
                }
                khoService.ghiHongHangTra(bt, them, ghiChuKho + " (" + them + " chai báo nguyên vẹn nhầm, thật ra hỏng)",
                        y.getAnh(), nguoi);
            }
            m.ghiSoHong(moi);
            tomTat.add(ten + " hỏng " + cu + " → " + moi);
        }
        if (doiPhi) {
            tomTat.add("phí ship hoàn về " + (phiCu == null ? "chưa nhập" : DinhDangTien.tu(phiCu)) + " → "
                    + DinhDangTien.tu(phiMoi));
        }
        y.suaKetQuaKiemTra("Sửa " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy"))
                + " – " + nguoi + ": " + String.join("; ", tomTat) + ". Lý do: " + lyDo, doiPhi ? phiMoi : null);
        log.info("{} sửa kết quả kiểm tra hàng trả #{}: {}", nguoi, id, tomTat);
        return xem(y, nv.getVaiTro());
    }

    /**
     * NV bán hàng hoàn tất (S18): hoàn tiền (ghi ThanhToan HOAN_TIEN + soTienHoan; nhân viên đã chuyển khoản lại cho
     * khách vào tài khoản khách nhập lúc gửi yêu cầu) hoặc tạo đơn đổi hàng; rồi YeuCauDoiTra = HOAN_TAT.
     * Chỉ hoàn tiền mới gửi email (nâng cấp 2026-11-20); đổi hàng khách xem trên web.
     */
    @Transactional
    public YeuCauDoiTraQuanTriResponse hoanTat(Long id, HoanTatDoiTraRequest req, Long nguoiId) {
        NguoiDung nv = nguoi(nguoiId);
        String nguoi = DonHangService.tenNguoi(nv);
        YeuCauDoiTra y = khoa(id);
        kiem(y, nv, ThaoTac.HOAN_TAT);
        DonHang goc = donHangRepository.khoaTheoId(y.getDonHang().getId())
                .orElseThrow(() -> NghiepVuException.khongTimThay("Không tìm thấy đơn hàng"));
        String ghiChu = rongThanhNull(req.ghiChu());
        if (y.getHinhThuc() == HinhThucDT.HOAN_TIEN) {
            ThanhToan tt = goc.getThanhToan();
            String chuaHoanDuoc = lyDoChuaHoanDuoc(tt);
            if (chuaHoanDuoc != null) {
                throw NghiepVuException.xungDot(chuaHoanDuoc);
            }
            if (req.soTienHoan() == null) {
                throw NghiepVuException.khongHopLe("soTienHoan", "Vui lòng nhập số tiền đã hoàn cho khách");
            }
            long soTien = req.soTienHoan();
            if (soTien <= 0 || soTien > tt.conHoanDuoc()) {
                throw NghiepVuException.khongHopLe("soTienHoan", "Số tiền hoàn phải từ 1 ₫ tới "
                        + DinhDangTien.tu(tt.conHoanDuoc()) + " (đã nhận " + DinhDangTien.tu(tt.getSoTien())
                        + ", đã hoàn " + DinhDangTien.tu(tt.getSoTienHoan()) + ")");
            }
            // Mọi cách thanh toán (cả VNPay) đều hoàn tay; bỏ hoàn qua API VNPay 2026-12-02 vì API của VNPay sandbox luôn lỗi
            String ghiChuHoan = ghiChu;
            tt.hoanTien(soTien, "Đổi trả #" + y.getId() + (ghiChuHoan == null ? "" : ": " + ghiChuHoan));
            y.hoanTat(nguoi, soTien, null, ghiChuHoan);
            log.info("{} hoàn {} cho yêu cầu đổi trả #{} (đơn {})", nguoi, soTien, id, goc.getMaDon());
        } else {
            if (req.muc() == null || req.muc().isEmpty()) {
                throw NghiepVuException.khongHopLe("muc", "Vui lòng chọn sản phẩm giao cho khách");
            }
            Map<Long, Integer> muc = new TreeMap<>();
            for (MucDatRequest m : req.muc()) {
                muc.merge(m.bienTheId(), m.soLuong(), Integer::sum);
            }
            boolean taiQuay = Boolean.TRUE.equals(req.nhanTaiQuay());
            String nguoiNhan = rongThanhNull(req.nguoiNhan()) == null ? goc.getNguoiNhan() : req.nguoiNhan().trim();
            String sdt = rongThanhNull(req.sdtNhan()) == null ? goc.getSdtNhan() : req.sdtNhan().trim();
            String diaChi = rongThanhNull(req.diaChiGiao()) == null ? goc.getDiaChiGiao() : req.diaChiGiao().trim();
            if (!taiQuay && (DatHangService.NHAN_TAI_QUAY.equals(diaChi) || diaChi.length() < 10)) {
                throw NghiepVuException.khongHopLe("diaChiGiao",
                        "Vui lòng nhập địa chỉ giao hàng đổi, hoặc chọn khách nhận tại cửa hàng");
            }
            DonHang doi = datHangService.taoDonDoiHang(goc, muc, y.giaTriHangTra(), nguoiNhan, sdt, diaChi, taiQuay,
                    "Đổi hàng – yêu cầu đổi trả #" + y.getId() + " của đơn " + goc.getMaDon(), nguoi);
            y.hoanTat(nguoi, 0, doi, ghiChu);
            log.info("{} hoàn tất đổi hàng #{}: đơn mới {}", nguoi, id, doi.getMaDon());
        }
        if (y.getHinhThuc() == HinhThucDT.HOAN_TIEN) {
            thongBaoEmail.doiTraDaHoanTien(y);
        }
        return xem(y, nv.getVaiTro());
    }

    // ===================== Hết hạn đổi trả: DA_GIAO → HOAN_TAT =====================

    @Transactional(readOnly = true)
    public List<Long> idDonHetHanDoiTra() {
        return donHangRepository.timIdHetHanDoiTra(LocalDateTime.now().minusDays(soNgayDoiTra));
    }

    /** Một đơn một giao dịch; khóa đơn rồi kiểm lại (khách có thể vừa gửi yêu cầu). Trả true nếu đã chuyển. */
    @Transactional
    public boolean hoanTatDonHetHan(Long donHangId) {
        DonHang d = donHangRepository.khoaTheoId(donHangId).orElse(null);
        if (d == null || d.getTrangThai() != TrangThaiDon.DA_GIAO) {
            return false;
        }
        LocalDateTime han = hanDoiTra(d);
        if (han == null || LocalDateTime.now().isBefore(han)
                || yeuCauRepository.existsByDonHangIdAndTrangThaiIn(d.getId(), EnumSet.of(TrangThaiDT.CHO_DUYET, TrangThaiDT.DA_DUYET))) {
            return false;
        }
        d.doiTrangThai(TrangThaiDon.HOAN_TAT, KhoService.HE_THONG, "Hết hạn đổi trả " + soNgayDoiTra + " ngày, đơn hoàn tất");
        return true;
    }

    // ===================== Quy tắc =====================

    public int getSoNgayDoiTra() {
        return soNgayDoiTra;
    }

    /** Hạn cuối gửi yêu cầu = lúc nhận hàng + số ngày đổi trả; chưa giao = null. */
    public LocalDateTime hanDoiTra(DonHang d) {
        LocalDateTime giao = d.thoiDiemGiao();
        return giao == null ? null : giao.plusDays(soNgayDoiTra);
    }

    /** null = khách gửi được yêu cầu mới cho đơn. */
    /** (Lát 13) Số chai còn trả được của một dòng; hàng chiết (doiTraDuoc = false) luôn 0. */
    private static int conTraDuoc(MucDonHang m, int daYeuCau) {
        return m.isDoiTraDuoc() ? Math.max(0, m.getSoLuong() - daYeuCau) : 0;
    }

    private String lyDoKhongYeuCauDuoc(DonHang d, int soChaiConTraDuoc) {
        if (d.getDanhSachMuc().stream().noneMatch(MucDonHang::isDoiTraDuoc)) {
            return "Hàng chiết không áp dụng đổi trả";
        }
        if (d.getTrangThai() == TrangThaiDon.HOAN_TAT) {
            return "Đơn đã hết hạn đổi trả (" + soNgayDoiTra + " ngày kể từ khi nhận hàng)";
        }
        if (d.getTrangThai() != TrangThaiDon.DA_GIAO) {
            return "Chỉ gửi yêu cầu đổi trả được khi đã nhận hàng";
        }
        LocalDateTime han = hanDoiTra(d);
        if (han != null && LocalDateTime.now().isAfter(han)) {
            return "Đơn đã hết hạn đổi trả (" + soNgayDoiTra + " ngày kể từ khi nhận hàng)";
        }
        if (yeuCauRepository.existsByDonHangIdAndTrangThaiIn(d.getId(), EnumSet.of(TrangThaiDT.CHO_DUYET, TrangThaiDT.DA_DUYET))) {
            return "Đơn đang có yêu cầu đổi trả chờ cửa hàng xử lý";
        }
        if (soChaiConTraDuoc <= 0) {
            return "Các sản phẩm của đơn đều đã được yêu cầu đổi trả";
        }
        return null;
    }

    /** null = tiền của đơn đã về cửa hàng và còn hoàn được. */
    // ----- (Lát 9 nâng cấp 2026-11-20) Tài khoản nhận tiền hoàn -----

    /** Tài khoản đã chuẩn hóa; nganHang / soTaiKhoan / chuTaiKhoan cùng có hoặc cùng trống. coQr = khách gửi kèm ảnh QR. */
    private record TaiKhoanNhan(String nganHang, String soTaiKhoan, String chuTaiKhoan, boolean coQr) {
    }

    /**
     * Nhân viên tự chuyển khoản trả nên cần tài khoản của khách. Từ 2026-12-02 đơn VNPay cũng vậy (bỏ hoàn qua API VNPay
     * vì API của VNPay sandbox luôn lỗi), nên mọi đơn đều cần.
     */
    private static boolean canTaiKhoanHoan(DonHang d) {
        return true;
    }

    /**
     * Yêu cầu hoàn tiền cho đơn COD / chuyển khoản: bắt buộc đủ ngân hàng + số tài khoản + chủ tài khoản, hoặc ảnh mã QR
     * (hoặc cả hai). Đổi hàng: không cần, bỏ qua thông tin gửi kèm (trả null).
     */
    private static TaiKhoanNhan kiemTaiKhoanNhan(DonHang d, YeuCauDoiTraRequest req, MultipartFile anhQr) {
        if (req.hinhThuc() != HinhThucDT.HOAN_TIEN || !canTaiKhoanHoan(d)) {
            return null;
        }
        String nganHang = rongThanhNull(req.nganHang());
        String soTk = rongThanhNull(req.soTaiKhoan()) == null ? null : req.soTaiKhoan().replaceAll("[\\s.-]", "");
        String chuTk = rongThanhNull(req.chuTaiKhoan()) == null ? null
                : req.chuTaiKhoan().trim().replaceAll("\\s+", " ").toUpperCase(Locale.ROOT);
        boolean coQr = anhQr != null && !anhQr.isEmpty();
        boolean coChu = nganHang != null || soTk != null || chuTk != null;
        Map<String, String> loi = new LinkedHashMap<>();
        if (!coChu && !coQr) {
            loi.put("taiKhoanNhan", "Vui lòng nhập tài khoản nhận tiền hoàn (ngân hàng, số tài khoản, chủ tài khoản)"
                    + " hoặc tải ảnh mã QR tài khoản ngân hàng");
        } else if (coChu) {
            if (nganHang == null) {
                loi.put("nganHang", "Vui lòng nhập tên ngân hàng");
            }
            if (soTk == null) {
                loi.put("soTaiKhoan", "Vui lòng nhập số tài khoản");
            } else if (!soTk.matches("[0-9A-Za-z]{6,20}")) {
                loi.put("soTaiKhoan", "Số tài khoản gồm 6–20 chữ số");
            }
            if (chuTk == null) {
                loi.put("chuTaiKhoan", "Vui lòng nhập tên chủ tài khoản");
            }
        }
        if (!loi.isEmpty()) {
            throw NghiepVuException.nhieuLoi(loi);
        }
        return new TaiKhoanNhan(nganHang, soTk == null ? null : soTk.toUpperCase(Locale.ROOT), chuTk, coQr);
    }

    private static String lyDoChuaHoanDuoc(ThanhToan tt) {
        if (tt.getTrangThai() == TrangThaiTT.CHO_THU_HO) {
            return "Tiền COD của đơn chưa đối soát (chưa về cửa hàng): đối soát ở trang Đối soát trước rồi mới hoàn tiền";
        }
        if (tt.conHoanDuoc() <= 0) {
            return tt.getTrangThai() == TrangThaiTT.HOAN_TIEN ? "Đơn đã được hoàn hết số tiền khách trả"
                    : "Cửa hàng chưa nhận được tiền của đơn nên không có gì để hoàn";
        }
        return null;
    }

    private static boolean hopLe(YeuCauDoiTra y, ThaoTac t) {
        return switch (t) {
            case DUYET -> y.getTrangThai() == TrangThaiDT.CHO_DUYET;
            case TU_CHOI -> y.getTrangThai() == TrangThaiDT.CHO_DUYET
                    || (y.getTrangThai() == TrangThaiDT.DA_DUYET && !y.daKiemTra());
            case KIEM_TRA -> y.getTrangThai() == TrangThaiDT.DA_DUYET && !y.daKiemTra();
            case HOAN_TAT -> y.getTrangThai() == TrangThaiDT.DA_DUYET && y.daKiemTra();
            case SUA_KIEM_TRA -> y.daKiemTra() && y.getTrangThai() != TrangThaiDT.TU_CHOI;
        };
    }

    /** NV bán hàng duyệt / từ chối / hoàn tất (việc với khách, với tiền); NV kho kiểm tra hàng. Chủ cửa hàng làm hết. */
    private static boolean coQuyen(VaiTro vaiTro, ThaoTac t) {
        if (vaiTro == VaiTro.CHU_CUA_HANG) {
            return true;
        }
        return t == ThaoTac.KIEM_TRA || t == ThaoTac.SUA_KIEM_TRA ? vaiTro == VaiTro.NV_KHO : vaiTro == VaiTro.NV_BAN_HANG;
    }

    private static void kiem(YeuCauDoiTra y, NguoiDung nv, ThaoTac t) {
        if (!hopLe(y, t)) {
            throw NghiepVuException.xungDot("Yêu cầu đổi trả #" + y.getId() + " đang ở bước " + y.buoc()
                    + ", không làm được thao tác này (có thể người khác vừa xử lý, hãy tải lại)");
        }
        if (!coQuyen(nv.getVaiTro(), t)) {
            throw NghiepVuException.khongCoQuyen("Vai trò của bạn không làm được thao tác này trên yêu cầu đổi trả");
        }
    }

    private YeuCauDoiTraQuanTriResponse xem(YeuCauDoiTra y, VaiTro vaiTro) {
        List<String> thaoTac = new ArrayList<>();
        for (ThaoTac t : ThaoTac.values()) {
            if (hopLe(y, t) && coQuyen(vaiTro, t)) {
                thaoTac.add(t.name());
            }
        }
        DonHang d = y.getDonHang();
        ThanhToan tt = d.getThanhToan();
        List<String> luuY = new ArrayList<>();
        switch (y.buoc()) {
            case CHO_DUYET -> {
                LocalDateTime han = hanDoiTra(d);
                luuY.add("Khách gửi yêu cầu lúc " + y.getNgayTao().toLocalDate() + (han == null ? ""
                        : ", hạn đổi trả của đơn tới " + han.toLocalDate()) + ". Xem lý do, ảnh rồi duyệt hoặc từ chối.");
            }
            case CHO_KIEM_TRA -> luuY.add("Đã duyệt, chờ khách gửi hàng về. Kho nhận được hàng thì kiểm tra từng chai"
                    + " và ghi số chai hỏng. Khách không gửi hàng / gửi sai hàng thì NV bán hàng có thể từ chối.");
            case CHO_HOAN_TAT -> {
                if (y.getHinhThuc() == HinhThucDT.HOAN_TIEN) {
                    String chua = lyDoChuaHoanDuoc(tt);
                    luuY.add(chua != null ? chua
                            : "Kho đã kiểm tra. Chuyển khoản trả khách vào tài khoản khách đã nhập (khung \"Tài khoản"
                            + " nhận tiền hoàn\"; đề xuất " + DinhDangTien.tu(Math.min(y.giaTriHangTra(), tt.conHoanDuoc()))
                            + " = giá trị hàng trả, đã trừ phần giảm giá) rồi ghi số tiền, mã giao dịch và bấm Hoàn tất.");
                } else {
                    luuY.add("Kho đã kiểm tra. Chọn hàng đổi cho khách: giá trị hàng trả "
                            + DinhDangTien.tu(y.giaTriHangTra()) + " được trừ vào đơn mới, khách bù chênh lệch khi nhận;"
                            + " hàng đổi rẻ hơn thì cửa hàng không hoàn phần dư.");
                }
            }
            case HOAN_TAT -> {
                if (thaoTac.contains(ThaoTac.SUA_KIEM_TRA.name())) {
                    luuY.add("Yêu cầu đã hoàn tất. Kho vẫn sửa được kết quả kiểm tra nếu ghi nhầm (chỉ đổi tồn kho,"
                            + " không đổi tiền đã hoàn hay đơn đổi hàng).");
                }
            }
            default -> {
            }
        }
        NguoiDung khach = d.getNguoiDung();
        String taiKhoan = khach == null ? null : khach.getHoTen() + " (" + khach.getEmail() + ")";
        return new YeuCauDoiTraQuanTriResponse(YeuCauDoiTraResponse.tu(y, true), donHangService.choNhanVien(d), taiKhoan,
                tt.conHoanDuoc(), soNgayDoiTra, thaoTac, luuY);
    }

    // ===================== Phụ trợ =====================

    private DonHang donCuaKhach(Long nguoiDungId, String maDon) {
        return donHangRepository.findByMaDonAndNguoiDungId(maDon.trim().toUpperCase(Locale.ROOT), nguoiDungId)
                .orElseThrow(() -> NghiepVuException.khongTimThay("Không tìm thấy đơn hàng"));
    }

    private Map<Long, Integer> daYeuCauTheoMuc(Long donHangId) {
        Map<Long, Integer> kq = new HashMap<>();
        for (Object[] dong : yeuCauRepository.daYeuCauTheoMuc(donHangId)) {
            kq.put((Long) dong[0], ((Number) dong[1]).intValue());
        }
        return kq;
    }

    private YeuCauDoiTra khoa(Long id) {
        return yeuCauRepository.khoaTheoId(id)
                .orElseThrow(() -> NghiepVuException.khongTimThay("Không tìm thấy yêu cầu đổi trả"));
    }

    private NguoiDung nguoi(Long id) {
        return nguoiDungRepository.findById(id)
                .orElseThrow(() -> NghiepVuException.khongTimThay("Không tìm thấy tài khoản"));
    }

    private static String rongThanhNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
