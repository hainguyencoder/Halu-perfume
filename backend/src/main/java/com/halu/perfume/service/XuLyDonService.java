package com.halu.perfume.service;

import com.halu.perfume.dto.request.KetQuaGiaoRequest;
import com.halu.perfume.dto.request.KhachDaNhanRequest;
import com.halu.perfume.dto.request.NhanTienRequest;
import com.halu.perfume.dto.request.TaoDonTaiQuayRequest;
import com.halu.perfume.dto.request.VanDonRequest;
import com.halu.perfume.dto.response.BienTheBanResponse;
import com.halu.perfume.dto.response.DiaChiResponse;
import com.halu.perfume.dto.response.DonHangQuanTriResponse;
import com.halu.perfume.dto.response.DonHangTomTatResponse;
import com.halu.perfume.dto.response.KhachHangResponse;
import com.halu.perfume.dto.response.TrangResponse;
import com.halu.perfume.dto.response.YeuCauDoiTraTomTatResponse;
import com.halu.perfume.exception.NghiepVuException;
import com.halu.perfume.model.entity.BienThe;
import com.halu.perfume.model.entity.DonHang;
import com.halu.perfume.model.entity.MucDonHang;
import com.halu.perfume.model.entity.NguoiDung;
import com.halu.perfume.model.entity.ThanhToan;
import com.halu.perfume.model.entity.VanDon;
import com.halu.perfume.model.enums.KenhBan;
import com.halu.perfume.model.enums.PhuongThuc;
import com.halu.perfume.model.enums.TrangThaiDon;
import com.halu.perfume.model.enums.TrangThaiTT;
import com.halu.perfume.model.enums.TrangThaiVD;
import com.halu.perfume.model.enums.VaiTro;
import com.halu.perfume.repository.BienTheDieuKien;
import com.halu.perfume.repository.BienTheRepository;
import com.halu.perfume.repository.DiaChiRepository;
import com.halu.perfume.repository.DonHangDieuKien;
import com.halu.perfume.repository.DonHangRepository;
import com.halu.perfume.repository.NguoiDungRepository;
import com.halu.perfume.repository.VanDonRepository;
import com.halu.perfume.repository.YeuCauDoiTraRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Nhân viên xử lý đơn (UC17, sơ đồ S16) và kho đóng gói, giao vận (UC22, sơ đồ S20); tạo đơn tại quầy (UC18).
 * Mỗi thao tác: khóa đơn → kiểm vai trò + trạng thái (sai vai trò 403, sai trạng thái 409) → đổi trạng thái
 * theo đúng sơ đồ (DonHang.doiTrangThai ghi lịch sử) → kho (KhoService) nếu cần.
 * Phân công: NV bán hàng xác nhận / hủy / tạo đơn; NV kho đóng gói, vận đơn, bàn giao, kết quả giao, nhận hàng hoàn,
 * hủy khi đang đóng gói (hết hàng / chai hỏng). Chủ cửa hàng làm được tất cả.
 * Vận đơn do NV kho nhập tay (đơn vị, mã, phí); kết quả giao do NV kho tự chọn.
 * Lát 8: email báo khách khi đơn được xác nhận, bàn giao vận chuyển, đã giao, bị hủy / hoàn về (S16).
 * Lát 7: thao tác DOI_SOAT (NV bán hàng) ghi nhận tiền chuyển khoản / COD cho một đơn, dùng chung DoiSoatService.apDung.
 * Lát 9: thao tác HOAN_TIEN (NV bán hàng) – đơn đã hủy mà cửa hàng đã nhận tiền: ghi nhận đã chuyển trả khách.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class XuLyDonService {

    /** Các thao tác trên đơn; danh sách thao tác được làm trả về trong DonHangQuanTriResponse.thaoTac. */
    public enum ThaoTac {
        XAC_NHAN, HUY, DONG_GOI, LUU_VAN_DON, BAN_GIAO, KHACH_DA_NHAN, HOAN_VE, NHAN_HANG_HOAN,
        /** Lát 7: ghi nhận tiền chuyển khoản đã vào (rồi xác nhận đơn) / đối soát tiền COD. */
        DOI_SOAT,
        /** Lát 9: đơn đã hủy nhưng đã nhận tiền – nhân viên đã chuyển trả khách. */
        HOAN_TIEN
    }

    /** Nhóm việc: bán hàng (NV_BAN_HANG) hay kho (NV_KHO); chủ cửa hàng làm được cả hai. */
    private enum Nhom { BAN_HANG, KHO }

    private static final int KICH_THUOC_TOI_DA = 100;

    private final DonHangRepository donHangRepository;
    private final NguoiDungRepository nguoiDungRepository;
    private final VanDonRepository vanDonRepository;
    private final BienTheRepository bienTheRepository;
    private final DiaChiRepository diaChiRepository;
    private final DonHangService donHangService;
    private final DatHangService datHangService;
    private final KhoService khoService;
    private final MaGiamGiaService maGiamGiaService;
    private final DoiSoatService doiSoatService;
    private final ThongBaoEmailService thongBaoEmail;
    private final YeuCauDoiTraRepository yeuCauDoiTraRepository;
    private final ThanhToanOnlineService thanhToanOnline;

    @org.springframework.beans.factory.annotation.Value("${app.order.tu-xac-nhan-nhan-ngay:5}")
    private int soNgayTuXacNhan;

    // ----- Xem -----

    public enum SapXep { MOI_NHAT, CU_NHAT }

    @Transactional(readOnly = true)
    public TrangResponse<DonHangTomTatResponse> danhSach(TrangThaiDon trangThai, KenhBan kenh, PhuongThuc phuongThuc,
                                                         String tuKhoa, LocalDate tuNgay, LocalDate denNgay,
                                                         SapXep sapXep, int trang, int kichThuoc) {
        if (tuNgay != null && denNgay != null && tuNgay.isAfter(denNgay)) {
            throw NghiepVuException.khongHopLe("denNgay", "Ngày kết thúc phải từ ngày bắt đầu trở đi");
        }
        Sort.Direction huong = sapXep == SapXep.CU_NHAT ? Sort.Direction.ASC : Sort.Direction.DESC;
        var trangHoi = PageRequest.of(Math.max(0, trang), Math.clamp(kichThuoc, 1, KICH_THUOC_TOI_DA),
                Sort.by(huong, "ngayDat", "id"));
        var ketQua = donHangRepository.findAll(
                DonHangDieuKien.theo(trangThai, kenh, phuongThuc, tuKhoa, tuNgay, denNgay), trangHoi);
        return TrangResponse.tu(ketQua, DonHangTomTatResponse::tu);
    }

    /** Số đơn theo từng trạng thái (đủ mọi trạng thái, chưa có đơn = 0). */
    @Transactional(readOnly = true)
    public Map<TrangThaiDon, Long> demTheoTrangThai() {
        Map<TrangThaiDon, Long> kq = new EnumMap<>(TrangThaiDon.class);
        for (TrangThaiDon t : TrangThaiDon.values()) {
            kq.put(t, 0L);
        }
        for (Object[] dong : donHangRepository.demTheoTrangThai()) {
            kq.put((TrangThaiDon) dong[0], (Long) dong[1]);
        }
        return kq;
    }

    @Transactional(readOnly = true)
    public DonHangQuanTriResponse chiTiet(Long id, Long nguoiId) {
        DonHang d = donHangRepository.findById(id)
                .orElseThrow(() -> NghiepVuException.khongTimThay("Không tìm thấy đơn hàng"));
        return xem(d, nguoi(nguoiId).getVaiTro(), null);
    }

    // ----- UC17: xác nhận, hủy (S16) -----

    @Transactional
    public DonHangQuanTriResponse xacNhan(Long id, Long nguoiId) {
        NguoiDung nv = nguoi(nguoiId);
        DonHang d = khoaDon(id);
        kiem(d, nv, ThaoTac.XAC_NHAN);
        d.xacNhan(DonHangService.tenNguoi(nv), null);
        thongBaoEmail.baoDon(d, null);
        log.info("{} xác nhận đơn {}", DonHangService.tenNguoi(nv), d.getMaDon());
        return xem(d, nv.getVaiTro(), null);
    }

    /** Hủy đơn đang giữ hàng: nhả hàng, trả lượt mã giảm giá. Đơn đã nhận tiền: ghi lưu ý hoàn tiền (lát 9). */
    @Transactional
    public DonHangQuanTriResponse huy(Long id, String lyDo, Long nguoiId) {
        NguoiDung nv = nguoi(nguoiId);
        DonHang d = khoaDon(id);
        kiem(d, nv, ThaoTac.HUY);
        boolean daNhanTien = d.getThanhToan().getTrangThai().daNhanTien();
        String ghiChu = lyDo.trim() + (daNhanTien ? " (đơn đã thanh toán – cần hoàn tiền cho khách)" : "");
        donHangService.huyDangGiuHang(d, ghiChu, DonHangService.tenNguoi(nv));
        thongBaoEmail.baoDon(d, lyDo.trim());
        log.info("{} hủy đơn {}: {}", DonHangService.tenNguoi(nv), d.getMaDon(), ghiChu);
        return xem(d, nv.getVaiTro(), daNhanTien
                ? "Đơn đã nhận " + DinhDangTien.tu(d.getThanhToan().getSoTien()) + ": nhớ hoàn tiền cho khách" : null);
    }

    // ----- UC22: đóng gói, giao vận (S20) -----

    @Transactional
    public DonHangQuanTriResponse dongGoi(Long id, Long nguoiId) {
        NguoiDung nv = nguoi(nguoiId);
        DonHang d = khoaDon(id);
        kiem(d, nv, ThaoTac.DONG_GOI);
        d.doiTrangThai(TrangThaiDon.DANG_DONG_GOI, DonHangService.tenNguoi(nv), "Kho bắt đầu đóng gói");
        return xem(d, nv.getVaiTro(), null);
    }

    /** Tạo vận đơn (lần đầu) hoặc sửa khi nhập nhầm (shipper chưa lấy hàng). */
    @Transactional
    public DonHangQuanTriResponse luuVanDon(Long id, VanDonRequest req, Long nguoiId) {
        NguoiDung nv = nguoi(nguoiId);
        DonHang d = khoaDon(id);
        kiem(d, nv, ThaoTac.LUU_VAN_DON);
        String ma = req.maVanDon().trim().toUpperCase(Locale.ROOT);
        String donVi = req.donVi().trim();
        vanDonRepository.findByMaVanDon(ma)
                .filter(vd -> !vd.getDonHang().getId().equals(d.getId()))
                .ifPresent(vd -> {
                    throw NghiepVuException.trung("maVanDon", "Mã vận đơn " + ma + " đã dùng cho đơn "
                            + vd.getDonHang().getMaDon());
                });
        VanDon vd = d.getVanDon();
        if (vd == null) {
            d.taoVanDon(donVi, ma, req.phiShip());
            log.info("{} tạo vận đơn {} ({}) cho đơn {}", DonHangService.tenNguoi(nv), ma, donVi, d.getMaDon());
        } else {
            vd.capNhatThongTin(donVi, ma, req.phiShip());
        }
        return xem(d, nv.getVaiTro(), null);
    }

    /** Bàn giao shipper: trừ kho phần đang giữ, DonHang = DANG_GIAO, VanDon = DANG_GIAO. */
    @Transactional
    public DonHangQuanTriResponse banGiao(Long id, Long nguoiId) {
        NguoiDung nv = nguoi(nguoiId);
        String nguoi = DonHangService.tenNguoi(nv);
        DonHang d = khoaDon(id);
        kiem(d, nv, ThaoTac.BAN_GIAO);
        VanDon vd = d.getVanDon();
        for (MucDonHang m : theoThuTuBienThe(d)) {
            BienThe bt = khoService.khoaBienThe(m.getBienThe().getId());
            khoService.xuatKho(bt, m.getSoLuong(), "Bàn giao " + vd.getDonVi() + " đơn " + d.getMaDon()
                    + " (vận đơn " + vd.getMaVanDon() + ")", nguoi);
        }
        vd.capNhatTrangThai(TrangThaiVD.DANG_GIAO, null);
        d.doiTrangThai(TrangThaiDon.DANG_GIAO, nguoi, "Bàn giao " + vd.getDonVi() + ", mã vận đơn " + vd.getMaVanDon());
        thongBaoEmail.baoDon(d, null);
        log.info("{} bàn giao đơn {} cho {} ({})", nguoi, d.getMaDon(), vd.getDonVi(), vd.getMaVanDon());
        return xem(d, nv.getVaiTro(), null);
    }

    /**
     * Kết quả giao do nhân viên kho ghi: chỉ còn HOAN_VE → vận đơn HOAN_VE (bắt buộc lý do); đơn vẫn DANG_GIAO cho tới khi
     * kho nhận lại hàng. (2026-11-20) "Đã giao" không còn do nhân viên ghi: khách bấm "Đã nhận được hàng", hoặc hệ thống
     * tự xác nhận sau app.order.tu-xac-nhan-nhan-ngay ngày kể từ lúc bàn giao (DonHangService).
     */
    @Transactional
    public DonHangQuanTriResponse ketQuaGiao(Long id, KetQuaGiaoRequest req, Long nguoiId) {
        NguoiDung nv = nguoi(nguoiId);
        String nguoi = DonHangService.tenNguoi(nv);
        DonHang d = khoaDon(id);
        String ghiChu = req.ghiChu() == null || req.ghiChu().isBlank() ? null : req.ghiChu().trim();
        VanDon vd = d.getVanDon();
        switch (req.ketQua()) {
            case HOAN_VE -> {
                kiem(d, nv, ThaoTac.HOAN_VE);
                if (ghiChu == null) {
                    throw NghiepVuException.khongHopLe("ghiChu", "Vui lòng nhập lý do giao thất bại");
                }
                vd.capNhatTrangThai(TrangThaiVD.HOAN_VE, ghiChu);
            }
            default -> throw NghiepVuException.khongHopLe("ketQua", "Nhân viên chỉ ghi được Hoàn về. Đơn chuyển sang Đã giao khi"
                    + " khách bấm \"Đã nhận được hàng\" hoặc hệ thống tự xác nhận sau " + soNgayTuXacNhan + " ngày");
        }
        log.info("{} ghi kết quả giao đơn {}: {}", nguoi, d.getMaDon(), req.ketQua());
        return xem(d, nv.getVaiTro(), null);
    }

    /**
     * (2026-11-20) NV bán hàng ghi thay khách lẻ (đơn không gắn tài khoản) rằng khách đã nhận hàng: khách nhắn Zalo / Facebook,
     * gọi điện, hoặc trang đơn vị vận chuyển báo đã giao. Kết quả như khách tự bấm (DonHangService.ghiDaGiao); lịch sử ghi nguồn
     * và nhân viên ghi. Đơn khách có tài khoản không dùng được (khách tự bấm).
     */
    @Transactional
    public DonHangQuanTriResponse khachDaNhan(Long id, KhachDaNhanRequest req, Long nguoiId) {
        NguoiDung nv = nguoi(nguoiId);
        String nguoi = DonHangService.tenNguoi(nv);
        DonHang d = khoaDon(id);
        kiem(d, nv, ThaoTac.KHACH_DA_NHAN);
        String nguon = switch (req.nguon()) {
            case "ZALO" -> "Khách báo đã nhận hàng qua Zalo";
            case "FACEBOOK" -> "Khách báo đã nhận hàng qua Facebook";
            case "DIEN_THOAI" -> "Khách báo đã nhận hàng qua điện thoại";
            default -> "Trang đơn vị vận chuyển báo đã giao " + d.getVanDon().getMaVanDon();
        };
        String ghiChu = req.ghiChu() == null || req.ghiChu().isBlank() ? "" : ": " + req.ghiChu().trim();
        donHangService.ghiDaGiao(d, nguoi, nguon + " (nhân viên ghi)" + ghiChu);
        log.info("{} ghi khách lẻ đã nhận đơn {} ({})", nguoi, d.getMaDon(), req.nguon());
        return xem(d, nv.getVaiTro(), null);
    }

    /**
     * Kho nhận lại hàng hoàn: nhập lại kho từng dòng (NHAP_TRA), DonHang = DA_HUY, trả lượt mã giảm giá.
     * Chai bị vỡ khi hoàn thì NV kho lập thêm phiếu hàng hỏng ở trang Tồn kho.
     */
    @Transactional
    public DonHangQuanTriResponse nhanHangHoan(Long id, String ghiChu, Long nguoiId) {
        NguoiDung nv = nguoi(nguoiId);
        String nguoi = DonHangService.tenNguoi(nv);
        DonHang d = khoaDon(id);
        kiem(d, nv, ThaoTac.NHAN_HANG_HOAN);
        for (MucDonHang m : theoThuTuBienThe(d)) {
            BienThe bt = khoService.khoaBienThe(m.getBienThe().getId());
            khoService.nhapTra(bt, m.getSoLuong(), "Nhận lại hàng hoàn, đơn " + d.getMaDon(), nguoi);
        }
        String lyDoHoan = d.getVanDon().getGhiChu();
        boolean daNhanTien = d.getThanhToan().getTrangThai().daNhanTien();
        String ghi = "Giao thất bại, hàng đã về kho" + (lyDoHoan == null ? "" : ": " + lyDoHoan)
                + (ghiChu == null || ghiChu.isBlank() ? "" : ". " + ghiChu.trim())
                + (daNhanTien ? " (đơn đã thanh toán – cần hoàn tiền cho khách)" : "");
        d.huy(ghi, nguoi);
        if (d.getMaGiamGia() != null) {
            maGiamGiaService.traLuot(d.getMaGiamGia().getId());
        }
        thongBaoEmail.baoDon(d, "Giao hàng không thành công" + (lyDoHoan == null ? "" : ": " + lyDoHoan)
                + ". Hàng đã về lại cửa hàng.");
        log.info("{} nhận lại hàng hoàn đơn {}", nguoi, d.getMaDon());
        return xem(d, nv.getVaiTro(), daNhanTien
                ? "Đơn đã nhận " + DinhDangTien.tu(d.getThanhToan().getSoTien()) + ": nhớ hoàn tiền cho khách" : null);
    }

    // ----- UC19 (lát 7): đối soát ngay trên chi tiết đơn -----

    /** Nhập số tiền đã nhận cho một đơn; lệch thì báo lỗi ở ô soTienNhan, không đổi gì. */
    @Transactional
    public DonHangQuanTriResponse doiSoat(Long id, NhanTienRequest req, Long nguoiId) {
        NguoiDung nv = nguoi(nguoiId);
        DonHang d = khoaDon(id);
        kiem(d, nv, ThaoTac.DOI_SOAT);
        var kq = doiSoatService.apDung(d, req.soTienNhan(), req.maGiaoDich(), DonHangService.tenNguoi(nv));
        if (!kq.khop()) {
            throw NghiepVuException.khongHopLe("soTienNhan", kq.lyDo());
        }
        return xem(d, nv.getVaiTro(), null);
    }

    // ----- Lát 9: hoàn tiền đơn đã hủy (S18, nhánh "hủy đơn" của sơ đồ trạng thái Thanh toán) -----

    /**
     * Nhân viên đã chuyển khoản trả lại toàn bộ số tiền còn lại cho khách: DA_THANH_TOAN / DA_DOI_SOAT → HOAN_TIEN,
     * email cho khách. ghiChu: mã giao dịch chuyển trả (khách xem được).
     * Lát 12: đơn VNPay / MoMo thì hệ thống gọi API hoàn tiền của cổng trước; cổng từ chối thì không ghi gì (409).
     */
    @Transactional
    public DonHangQuanTriResponse hoanTienDonHuy(Long id, String ghiChu, Long nguoiId) {
        NguoiDung nv = nguoi(nguoiId);
        DonHang d = khoaDon(id);
        kiem(d, nv, ThaoTac.HOAN_TIEN);
        ThanhToan tt = d.getThanhToan();
        long soTien = tt.conHoanDuoc();
        String gc = ghiChu == null || ghiChu.isBlank() ? null : ghiChu.trim();
        String quaCong = thanhToanOnline.hoanQuaCong(d, soTien, DonHangService.tenNguoi(nv));
        if (quaCong != null) {
            gc = gc == null ? quaCong : quaCong + " · " + gc;
        }
        tt.hoanTien(soTien, gc == null ? "Hoàn tiền đơn hủy" : "Hoàn tiền đơn hủy: " + gc);
        thongBaoEmail.daHoanTienDonHuy(d, soTien, gc);
        log.info("{} hoàn {} cho đơn đã hủy {}", DonHangService.tenNguoi(nv), soTien, d.getMaDon());
        return xem(d, nv.getVaiTro(), null);
    }

    // ----- UC18: tạo đơn tại quầy, Zalo, Facebook -----

    @Transactional
    public DonHangQuanTriResponse taoDonTaiQuay(TaoDonTaiQuayRequest req, Long nguoiId) {
        DonHang d = datHangService.taoDonTaiQuay(req, nguoiId);
        return xem(d, nguoi(nguoiId).getVaiTro(), null);
    }

    /** Tìm tài khoản khách theo email / số điện thoại / họ tên (ít nhất 2 ký tự), tối đa 10 người. */
    @Transactional(readOnly = true)
    public List<KhachHangResponse> timKhach(String tuKhoa) {
        String tk = tuKhoa == null ? "" : tuKhoa.trim();
        if (tk.length() < 2) {
            return List.of();
        }
        String mau = "%" + tk.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
        return nguoiDungRepository.timKhach(mau, PageRequest.of(0, 10)).stream()
                .map(nd -> KhachHangResponse.tu(nd, diaChiRepository.findByNguoiDungIdOrderByMacDinhDescIdAsc(nd.getId())
                        .stream().map(DiaChiResponse::tu).toList()))
                .toList();
    }

    /** Biến thể đang bán (kèm giá, số bán được) để chọn vào đơn tại quầy; tối đa 20 dòng. */
    @Transactional(readOnly = true)
    public List<BienTheBanResponse> timBienThe(String tuKhoa) {
        return bienTheRepository.findAll(
                        BienTheDieuKien.theo(tuKhoa, BienTheDieuKien.TinhTrang.DANG_BAN, 0, BienTheDieuKien.SapXep.TEN),
                        PageRequest.of(0, 20))
                .map(BienTheBanResponse::tu).getContent();
    }

    // ----- Quy tắc thao tác -----

    /** Thao tác đúng trạng thái hiện tại của đơn (chưa xét vai trò). */
    private boolean hopLe(DonHang d, ThaoTac t) {
        TrangThaiDon tt = d.getTrangThai();
        VanDon vd = d.getVanDon();
        TrangThaiVD ttvd = vd == null ? null : vd.getTrangThai();
        return switch (t) {
            case XAC_NHAN -> tt == TrangThaiDon.CHO_XAC_NHAN && duocXacNhan(d.getThanhToan());
            case HUY -> tt.dangGiuHang();
            case DONG_GOI -> tt == TrangThaiDon.DA_XAC_NHAN;
            case LUU_VAN_DON -> tt == TrangThaiDon.DANG_DONG_GOI && (vd == null || ttvd == TrangThaiVD.CHO_LAY);
            case BAN_GIAO -> tt == TrangThaiDon.DANG_DONG_GOI && ttvd == TrangThaiVD.CHO_LAY;
            case HOAN_VE -> tt == TrangThaiDon.DANG_GIAO && ttvd == TrangThaiVD.DANG_GIAO;
            // Chỉ đơn khách lẻ (không tài khoản): khách có tài khoản tự bấm "Đã nhận được hàng"
            case KHACH_DA_NHAN -> tt == TrangThaiDon.DANG_GIAO && ttvd == TrangThaiVD.DANG_GIAO && d.getNguoiDung() == null;
            case NHAN_HANG_HOAN -> tt == TrangThaiDon.DANG_GIAO && ttvd == TrangThaiVD.HOAN_VE;
            case DOI_SOAT -> DoiSoatService.lyDoKhongDoiSoatDuoc(d) == null;
            case HOAN_TIEN -> tt == TrangThaiDon.DA_HUY && d.getThanhToan().conHoanDuoc() > 0;
        };
    }

    /** COD xác nhận ngay; trả trước (chuyển khoản, VNPay, MoMo) phải nhận được tiền rồi mới xác nhận. */
    private static boolean duocXacNhan(ThanhToan tt) {
        return tt.getPhuongThuc() == PhuongThuc.COD || tt.getTrangThai().daNhanTien();
    }

    private static boolean coQuyen(VaiTro vaiTro, ThaoTac t, DonHang d) {
        if (vaiTro == VaiTro.CHU_CUA_HANG) {
            return true;
        }
        if (t == ThaoTac.KHACH_DA_NHAN) {
            // Khách lẻ báo đã nhận: NV bán hàng (khách nhắn Zalo / Facebook) hoặc NV kho (tra vận đơn) đều ghi được
            return vaiTro == VaiTro.NV_BAN_HANG || vaiTro == VaiTro.NV_KHO;
        }
        Nhom nhom = switch (t) {
            case XAC_NHAN, DOI_SOAT, HOAN_TIEN -> Nhom.BAN_HANG;
            // NV kho hủy được khi đang đóng gói (hết hàng / chai hỏng), NV bán hàng hủy được mọi lúc còn giữ hàng
            case HUY -> vaiTro == VaiTro.NV_KHO && d.getTrangThai() == TrangThaiDon.DANG_DONG_GOI
                    ? Nhom.KHO : Nhom.BAN_HANG;
            default -> Nhom.KHO;
        };
        return nhom == Nhom.BAN_HANG ? vaiTro == VaiTro.NV_BAN_HANG : vaiTro == VaiTro.NV_KHO;
    }

    private void kiem(DonHang d, NguoiDung nv, ThaoTac t) {
        if (!hopLe(d, t)) {
            throw NghiepVuException.xungDot(lyDoKhongDuoc(d, t));
        }
        if (!coQuyen(nv.getVaiTro(), t, d)) {
            throw NghiepVuException.khongCoQuyen("Vai trò của bạn không làm được thao tác này trên đơn " + d.getMaDon());
        }
    }

    private String lyDoKhongDuoc(DonHang d, ThaoTac t) {
        if (t == ThaoTac.XAC_NHAN && d.getTrangThai() == TrangThaiDon.CHO_XAC_NHAN) {
            return "Đơn " + d.getMaDon() + " trả trước nhưng chưa nhận được tiền, chưa xác nhận được";
        }
        if ((t == ThaoTac.BAN_GIAO) && d.getTrangThai() == TrangThaiDon.DANG_DONG_GOI && d.getVanDon() == null) {
            return "Vui lòng nhập vận đơn trước khi bàn giao";
        }
        return "Đơn " + d.getMaDon() + " đang ở trạng thái " + d.getTrangThai() + ", không làm được thao tác này"
                + " (có thể người khác vừa xử lý, hãy tải lại)";
    }

    private DonHangQuanTriResponse xem(DonHang d, VaiTro vaiTro, String luuYThem) {
        List<String> thaoTac = new ArrayList<>();
        for (ThaoTac t : ThaoTac.values()) {
            if (hopLe(d, t) && coQuyen(vaiTro, t, d)) {
                thaoTac.add(t.name());
            }
        }
        List<String> luuY = new ArrayList<>();
        if (luuYThem != null) {
            luuY.add(luuYThem);
        }
        ThanhToan tt = d.getThanhToan();
        if (d.getTrangThai() == TrangThaiDon.CHO_XAC_NHAN && !duocXacNhan(tt) && tt.getPhuongThuc().online()) {
            luuY.add("Đang chờ khách thanh toán " + tt.getPhuongThuc().ten() + " " + DinhDangTien.tu(tt.getSoTien())
                    + ". Cổng báo đã nhận tiền thì đơn tự được xác nhận; quá hạn chưa thanh toán thì đơn tự hủy."
                    + (tt.getKetQuaCong() == null ? "" : " Lần trả gần nhất: " + tt.getKetQuaCong() + "."));
        } else if (d.getTrangThai() == TrangThaiDon.CHO_XAC_NHAN && !duocXacNhan(tt)) {
            luuY.add("Đang chờ khách chuyển khoản " + DinhDangTien.tu(tt.getSoTien()) + " (nội dung " + tt.getNoiDungCK()
                    + "). Thấy tiền vào tài khoản thì bấm \"Đã nhận chuyển khoản\" (hoặc làm ở trang Đối soát),"
                    + " đơn sẽ tự được xác nhận; quá hạn chưa có tiền thì đơn tự hủy.");
        }
        if (tt.getTrangThai() == TrangThaiTT.CHO_THU_HO) {
            luuY.add((d.getVanDon() == null ? "Tiền mặt thu tại quầy " : "Shipper đã thu hộ ")
                    + DinhDangTien.tu(tt.getSoTien()) + ", chờ đối soát khi tiền về tới cửa hàng.");
        }
        if (d.getVanDon() != null && d.getVanDon().getTrangThai() == TrangThaiVD.DANG_GIAO
                && d.getTrangThai() == TrangThaiDon.DANG_GIAO) {
            luuY.add((d.getNguoiDung() == null
                    ? "Khách lẻ không có tài khoản nên không tự bấm \"Đã nhận được hàng\" được: khách báo đã nhận (Zalo, Facebook,"
                    + " điện thoại) hoặc trang vận chuyển báo đã giao thì bấm \"Khách báo đã nhận\""
                    : "Đang chờ khách bấm \"Đã nhận được hàng\"")
                    + (d.getThanhToan().getPhuongThuc() == PhuongThuc.COD ? "; tiền COD về thì NV bán hàng đối soát luôn cũng được." : ".")
                    + " Quá " + soNgayTuXacNhan + " ngày kể từ lúc bàn giao, hệ thống tự xác nhận đã nhận."
                    + " Shipper báo giao thất bại thì bấm \"Giao thất bại / hoàn về\".");
        }
        if (d.getVanDon() != null && d.getVanDon().getTrangThai() == TrangThaiVD.HOAN_VE
                && d.getTrangThai() == TrangThaiDon.DANG_GIAO) {
            luuY.add("Giao thất bại, hàng đang hoàn về. Kho nhận được hàng thì bấm \"Đã nhận lại hàng\".");
        }
        if (d.getTrangThai() == TrangThaiDon.DA_HUY && tt.conHoanDuoc() > 0) {
            luuY.add("Đơn đã hủy nhưng cửa hàng đã nhận " + DinhDangTien.tu(tt.conHoanDuoc()) + (tt.getPhuongThuc().online()
                    ? ": bấm \"Đã hoàn tiền\", hệ thống sẽ hoàn qua " + tt.getPhuongThuc().ten() + " cho khách."
                    : ": chuyển khoản trả lại khách rồi bấm \"Đã hoàn tiền\"."));
        }
        if (tt.getSoTienHoan() > 0) {
            luuY.add("Đã hoàn cho khách " + DinhDangTien.tu(tt.getSoTienHoan())
                    + (tt.getGhiChuHoan() == null ? "" : " (" + tt.getGhiChuHoan() + ")") + ".");
        }
        List<YeuCauDoiTraTomTatResponse> doiTra = yeuCauDoiTraRepository.findByDonHangIdOrderByIdDesc(d.getId()).stream()
                .map(YeuCauDoiTraTomTatResponse::tu).toList();
        NguoiDung khach = d.getNguoiDung();
        String taiKhoan = khach == null ? null : khach.getHoTen() + " (" + khach.getEmail() + ")";
        return new DonHangQuanTriResponse(donHangService.choNhanVien(d), taiKhoan, thaoTac, luuY, doiTra);
    }

    private DonHang khoaDon(Long id) {
        return donHangRepository.khoaTheoId(id)
                .orElseThrow(() -> NghiepVuException.khongTimThay("Không tìm thấy đơn hàng"));
    }

    private NguoiDung nguoi(Long id) {
        return nguoiDungRepository.findById(id)
                .orElseThrow(() -> NghiepVuException.khongTimThay("Không tìm thấy tài khoản"));
    }

    /** Khóa biến thể theo thứ tự id để hai giao dịch không chờ nhau vòng tròn. */
    private static List<MucDonHang> theoThuTuBienThe(DonHang d) {
        return d.getDanhSachMuc().stream().sorted(Comparator.comparing(m -> m.getBienThe().getId())).toList();
    }
}
