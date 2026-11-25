package com.halu.perfume.service;

import com.halu.perfume.dto.request.DatHangRequest;
import com.halu.perfume.dto.request.MucDatRequest;
import com.halu.perfume.dto.request.TaoDonTaiQuayRequest;
import com.halu.perfume.dto.request.XemTruocTaiQuayRequest;
import com.halu.perfume.dto.response.DonHangResponse;
import com.halu.perfume.dto.response.GioHangResponse;
import com.halu.perfume.dto.response.MaGiamGiaResponse;
import com.halu.perfume.dto.response.XemTruocDonResponse;
import com.halu.perfume.dto.response.XemTruocTaiQuayResponse;
import com.halu.perfume.exception.NghiepVuException;
import com.halu.perfume.model.entity.BienThe;
import com.halu.perfume.model.entity.DiaChi;
import com.halu.perfume.model.entity.DonHang;
import com.halu.perfume.model.entity.GioHang;
import com.halu.perfume.model.entity.MaGiamGia;
import com.halu.perfume.model.entity.MucDonHang;
import com.halu.perfume.model.entity.MucGioHang;
import com.halu.perfume.model.entity.NguoiDung;
import com.halu.perfume.model.enums.KenhBan;
import com.halu.perfume.model.enums.PhuongThuc;
import com.halu.perfume.model.enums.TrangThaiDon;
import com.halu.perfume.repository.BienTheRepository;
import com.halu.perfume.repository.DiaChiRepository;
import com.halu.perfume.repository.DonHangRepository;
import com.halu.perfume.repository.GioHangRepository;
import com.halu.perfume.repository.NguoiDungRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Đặt hàng từ giỏ (UC10, sơ đồ S7; R21 giỏ tạo ra đơn).
 * Các bước trong MỘT giao dịch – lỗi ở bất kỳ bước nào thì không có gì được lưu, hàng không bị giữ:
 * 1. kiểm tra địa chỉ, cách thanh toán, giỏ không rỗng;
 * 2. khóa từng biến thể (theo thứ tự id), kiểm tra còn bán, đủ hàng, rồi giữ hàng (KhoService.giuHang);
 * 3. chép dòng giỏ thành MucDonHang (giá hiện tại), áp mã giảm giá (khóa mã, tăng lượt), tính phí giao, tổng tiền;
 * 4. tạo ThanhToan (CHUA_THANH_TOAN; chuyển khoản có hạn trả tiền app.order.hold-minutes), ghi lịch sử, làm trống giỏ.
 * COD giữ hàng tới khi nhân viên xử lý (lát 6); chuyển khoản quá hạn chưa nhận tiền thì tự hủy (HuyDonQuaHanScheduler).
 * Lát 12: VNPay / MoMo giữ hàng và có hạn như chuyển khoản; đặt xong frontend xin link thanh toán (ThanhToanOnlineService). Lát 8: lưu xong gửi email xác nhận đơn (chuyển khoản kèm QR + hạn).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DatHangService {

    private static final String KY_TU_MA = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final DateTimeFormatter NGAY_MA = DateTimeFormatter.ofPattern("yyMMdd");
    /** Địa chỉ ghi cho đơn khách lấy hàng tại quầy (không có vận đơn). */
    public static final String NHAN_TAI_QUAY = "Nhận tại cửa hàng";

    private final GioHangRepository gioHangRepository;
    private final GioHangService gioHangService;
    private final DiaChiRepository diaChiRepository;
    private final DonHangRepository donHangRepository;
    private final NguoiDungRepository nguoiDungRepository;
    private final KhoService khoService;
    private final MaGiamGiaService maGiamGiaService;
    private final DonHangService donHangService;
    private final BienTheRepository bienTheRepository;
    private final ThongBaoEmailService thongBaoEmail;
    private final ThanhToanOnlineService thanhToanOnline;
    private final SecureRandom ngauNhien = new SecureRandom();

    @Value("${app.order.hold-minutes:30}")
    private int soPhutGiuHang;

    @Value("${app.order.phi-ship:30000}")
    private long phiShipChuan;

    @Value("${app.order.mien-phi-ship-tu:0}")
    private long mienPhiShipTu;

    @Value("${app.gio-hang.so-luong-toi-da:10}")
    private int soLuongToiDa;

    /** Số tiền dự kiến nếu đặt ngay (trang đặt hàng). Mã không dùng được thì trả loiMaGiamGia, không báo lỗi. */
    @Transactional(readOnly = true)
    public XemTruocDonResponse xemTruoc(Long nguoiDungId, String ma) {
        GioHangResponse gio = gioHangService.xem(nguoiDungId);
        long tamTinh = gio.tamTinh();
        long phiShip = tinhPhiShip(tamTinh);
        long giam = 0;
        String maApDung = null;
        String moTa = null;
        String loiMa = null;
        if (ma != null && !ma.isBlank()) {
            try {
                MaGiamGia m = maGiamGiaService.timDeXem(ma, tamTinh);
                giam = m.tinhGiam(tamTinh);
                maApDung = m.getMa();
                moTa = MaGiamGiaResponse.moTa(m);
            } catch (NghiepVuException e) {
                loiMa = e.getMessage();
            }
        }
        return new XemTruocDonResponse(gio, tamTinh, phiShip, giam, Math.max(0, tamTinh + phiShip - giam),
                maApDung, moTa, loiMa, phiShipChuan, mienPhiShipTu, soPhutGiuHang, thanhToanOnline.dangBat());
    }

    @Transactional
    public DonHangResponse datHang(Long nguoiDungId, DatHangRequest req) {
        PhuongThuc pt = req.phuongThuc();
        if (pt.online() && !thanhToanOnline.dangBat().contains(pt)) {
            throw NghiepVuException.khongHopLe("phuongThuc", thanhToanOnline.lyDoKhongDung(pt, 0));
        }
        NguoiDung nd = nguoiDungRepository.findById(nguoiDungId)
                .orElseThrow(() -> NghiepVuException.khongTimThay("Không tìm thấy tài khoản"));
        DiaChi dc = diaChiRepository.findByIdAndNguoiDungId(req.diaChiId(), nguoiDungId)
                .orElseThrow(() -> NghiepVuException.khongHopLe("diaChiId", "Địa chỉ giao hàng không còn, vui lòng chọn lại"));
        GioHang gio = gioHangRepository.findByNguoiDungId(nguoiDungId)
                .filter(g -> !g.getDanhSachMuc().isEmpty())
                .orElseThrow(() -> NghiepVuException.xungDot("Giỏ hàng đang trống"));

        String nguoi = DonHangService.tenNguoi(nd);
        String maDon = taoMaDon();
        String ghiChu = req.ghiChu() == null || req.ghiChu().isBlank() ? null : req.ghiChu().trim();
        DonHang don = new DonHang(maDon, KenhBan.WEBSITE, nd, dc.getNguoiNhan(), dc.getSoDienThoai(),
                dc.chuoiDayDu(), ghiChu);

        // Bước 2: khóa + giữ hàng. Lấy id biến thể từ khóa của dòng giỏ.
        Map<Long, Integer> dong = new TreeMap<>();
        for (MucGioHang m : gio.getDanhSachMuc()) {
            dong.merge(m.getId().getBienTheId(), m.getSoLuong(), Integer::sum);
        }
        giuHangVaThemMuc(don, dong, nguoi, "Một số sản phẩm không còn đủ hàng, vui lòng cập nhật giỏ hàng: ");

        // Bước 3: tiền
        long tamTinh = don.getDanhSachMuc().stream().mapToLong(m -> m.thanhTien()).sum();
        long giam = 0;
        if (req.maGiamGia() != null && !req.maGiamGia().isBlank()) {
            MaGiamGia ma = maGiamGiaService.dungMa(req.maGiamGia(), tamTinh);
            giam = ma.tinhGiam(tamTinh);
            don.apDungMa(ma);
        }
        don.chotTien(tinhPhiShip(tamTinh), giam);
        if (req.tongTienDuKien() != null && req.tongTienDuKien() != don.getTongTien()) {
            throw NghiepVuException.xungDot("Tổng tiền vừa thay đổi thành " + DinhDangTien.tu(don.getTongTien())
                    + " (giá sản phẩm hoặc mã giảm giá vừa được cập nhật). Vui lòng kiểm tra lại đơn rồi đặt lại.");
        }
        if (pt.online()) {
            String khongDung = thanhToanOnline.lyDoKhongDung(pt, don.getTongTien());
            if (khongDung != null) {
                throw NghiepVuException.khongHopLe("phuongThuc", khongDung);
            }
        }

        // Bước 4
        don.taoThanhToan(pt, LocalDateTime.now().plusMinutes(soPhutGiuHang));
        don.batDau(nguoi, "Khách đặt hàng trên website (" + pt.ten() + ")");
        donHangRepository.save(don);
        gio.lamTrong();
        thongBaoEmail.baoDon(don, null);

        log.info("Khách #{} đặt đơn {}: {} dòng, tổng {} ({})", nguoiDungId, maDon, don.getDanhSachMuc().size(),
                don.getTongTien(), pt);
        return donHangService.choKhach(don);
    }

    // ----- Đơn do nhân viên tạo: tại quầy, Zalo, Facebook (UC18) -----

    /** Tính trước tiền của đơn tại quầy (giá hiện tại, phí ship, mã giảm giá). Không giữ hàng. */
    @Transactional(readOnly = true)
    public XemTruocTaiQuayResponse xemTruocTaiQuay(XemTruocTaiQuayRequest req) {
        long tamTinh = 0;
        if (req.muc() != null) {
            for (MucDatRequest m : req.muc()) {
                if (m == null || m.bienTheId() == null || m.soLuong() == null || m.soLuong() <= 0) {
                    continue;
                }
                BienThe bt = bienTheRepository.findById(m.bienTheId()).orElse(null);
                if (bt != null && bt.isDangBan() && bt.getSanPham().isDangBan()) {
                    tamTinh += bt.giaHienTai() * m.soLuong();
                }
            }
        }
        long phiShip = phiShipTaiQuay(Boolean.TRUE.equals(req.nhanTaiQuay()), req.phiShip(), tamTinh);
        long giam = 0;
        String maApDung = null;
        String moTa = null;
        String loiMa = null;
        if (req.maGiamGia() != null && !req.maGiamGia().isBlank()) {
            try {
                MaGiamGia m = maGiamGiaService.timDeXem(req.maGiamGia(), tamTinh);
                giam = m.tinhGiam(tamTinh);
                maApDung = m.getMa();
                moTa = MaGiamGiaResponse.moTa(m);
            } catch (NghiepVuException e) {
                loiMa = e.getMessage();
            }
        }
        return new XemTruocTaiQuayResponse(tamTinh, phiShip, giam, Math.max(0, tamTinh + phiShip - giam),
                maApDung, moTa, loiMa);
    }

    /**
     * Nhân viên tạo đơn thay khách (UC18, "đi như luồng Đặt hàng" của S7). Một giao dịch:
     * kiểm tra → giữ hàng → tiền (mã giảm giá, phí ship) → ThanhToan → lịch sử. Sau đó:
     * - COD, hoặc chuyển khoản nhân viên đã thấy tiền: đơn được xác nhận luôn (nhân viên vừa chốt với khách);
     * - chuyển khoản chưa nhận tiền: đơn chờ chuyển khoản như đơn web (có hạn, quá hạn tự hủy);
     * - nhận tại quầy: khách lấy hàng ngay, đơn đi hết các bước tới DA_GIAO, trừ kho, ghi đã thu tiền.
     * Trả về đơn vừa tạo (người gọi dựng response trong cùng giao dịch).
     */
    @Transactional
    public DonHang taoDonTaiQuay(TaoDonTaiQuayRequest req, Long nhanVienId) {
        NguoiDung nv = nguoiDungRepository.findById(nhanVienId)
                .orElseThrow(() -> NghiepVuException.khongTimThay("Không tìm thấy tài khoản"));
        PhuongThuc pt = req.phuongThuc();
        boolean nhanTaiQuay = Boolean.TRUE.equals(req.nhanTaiQuay());
        boolean daNhanTien = Boolean.TRUE.equals(req.daNhanTien());
        String diaChi = req.diaChiGiao() == null ? "" : req.diaChiGiao().trim();

        Map<String, String> loiO = new LinkedHashMap<>();
        if (req.kenh() == KenhBan.WEBSITE) {
            loiO.put("kenh", "Đơn website do khách tự đặt; chọn Tại cửa hàng, Zalo hoặc Facebook");
        }
        if (pt != PhuongThuc.COD && pt != PhuongThuc.CHUYEN_KHOAN) {
            loiO.put("phuongThuc", "Đơn tại quầy chỉ nhận tiền mặt / COD hoặc chuyển khoản");
        }
        if (nhanTaiQuay && req.kenh() != KenhBan.CUA_HANG) {
            loiO.put("nhanTaiQuay", "Chỉ đơn tại cửa hàng mới nhận hàng tại quầy");
        }
        if (nhanTaiQuay && pt == PhuongThuc.CHUYEN_KHOAN && !daNhanTien) {
            loiO.put("daNhanTien", "Khách lấy hàng tại quầy phải trả tiền ngay: kiểm tra tiền đã vào tài khoản rồi tick");
        }
        if (!nhanTaiQuay && diaChi.length() < 10) {
            loiO.put("diaChiGiao", "Vui lòng nhập địa chỉ giao hàng đầy đủ");
        }
        Map<Long, Integer> dong = new TreeMap<>();
        for (MucDatRequest m : req.muc()) {
            dong.merge(m.bienTheId(), m.soLuong(), Integer::sum);
        }
        if (!loiO.isEmpty()) {
            throw NghiepVuException.nhieuLoi(loiO);
        }

        NguoiDung khach = null;
        if (req.khachHangId() != null) {
            khach = nguoiDungRepository.findById(req.khachHangId())
                    .orElseThrow(() -> NghiepVuException.khongHopLe("khachHangId", "Không tìm thấy tài khoản khách"));
        }

        String nguoi = DonHangService.tenNguoi(nv);
        String maDon = taoMaDon();
        String ghiChu = req.ghiChu() == null || req.ghiChu().isBlank() ? null : req.ghiChu().trim();
        DonHang don = new DonHang(maDon, req.kenh(), khach, req.nguoiNhan().trim(), req.sdtNhan(),
                nhanTaiQuay ? NHAN_TAI_QUAY : diaChi, ghiChu);
        giuHangVaThemMuc(don, dong, nguoi, "Không đủ hàng: ");

        long tamTinh = don.getDanhSachMuc().stream().mapToLong(m -> m.thanhTien()).sum();
        long giam = 0;
        if (req.maGiamGia() != null && !req.maGiamGia().isBlank()) {
            MaGiamGia ma = maGiamGiaService.dungMa(req.maGiamGia(), tamTinh);
            giam = ma.tinhGiam(tamTinh);
            don.apDungMa(ma);
        }
        don.chotTien(phiShipTaiQuay(nhanTaiQuay, req.phiShip(), tamTinh), giam);
        if (req.tongTienDuKien() != null && req.tongTienDuKien() != don.getTongTien()) {
            throw NghiepVuException.xungDot("Tổng tiền vừa thay đổi thành " + DinhDangTien.tu(don.getTongTien())
                    + " (giá sản phẩm hoặc mã giảm giá vừa được cập nhật). Vui lòng kiểm tra lại rồi tạo đơn.");
        }

        don.taoThanhToan(pt, LocalDateTime.now().plusMinutes(soPhutGiuHang));
        String tenKenh = switch (req.kenh()) {
            case CUA_HANG -> "tại cửa hàng";
            case ZALO -> "qua Zalo";
            case FACEBOOK -> "qua Facebook";
            case WEBSITE -> "trên website";
        };
        don.batDau(nguoi, "Nhân viên tạo đơn " + tenKenh + " ("
                + (pt == PhuongThuc.COD ? (nhanTaiQuay ? "tiền mặt" : "COD") : "chuyển khoản") + ")");

        if (pt == PhuongThuc.CHUYEN_KHOAN && daNhanTien) {
            don.getThanhToan().xacNhanChuyenKhoan(req.maGiaoDich());
        }
        if (pt == PhuongThuc.COD || daNhanTien) {
            don.xacNhan(nguoi, pt == PhuongThuc.COD ? "Nhân viên đã chốt đơn với khách"
                    : "Nhân viên đã chốt đơn và thấy tiền chuyển khoản");
        }
        if (nhanTaiQuay) {
            giaoTaiQuay(don, nguoi);
        }
        donHangRepository.save(don);
        // Khách có tài khoản: email xác nhận đơn / hóa đơn mua tại quầy; khách lẻ không có email
        thongBaoEmail.baoDon(don, null);
        log.info("{} tạo đơn {} ({}, {}): {} dòng, tổng {}", nguoi, maDon, req.kenh(), pt,
                don.getDanhSachMuc().size(), don.getTongTien());
        return don;
    }

    /**
     * Lát 9 – đơn đổi hàng (S18 "tạo đơn mới cho biến thể đổi", hoạt động 2.3): giữ hàng như đơn thường, kho đóng gói,
     * giao, trừ kho theo luồng S20. Không thu phí giao hàng; giá trị hàng trả (khauTru) được trừ vào như tiền giảm,
     * khách bù phần chênh lệch bằng COD khi nhận (đơn 0 ₫ tự đối soát khi giao). Đơn được xác nhận luôn (nhân viên đã
     * chốt với khách); nhận tại quầy thì đi hết tới DA_GIAO ngay. Gọi trong giao dịch của DoiTraService; không gửi email
     * (email hoàn tất đổi trả đã báo mã đơn mới).
     */
    @Transactional
    public DonHang taoDonDoiHang(DonHang goc, Map<Long, Integer> muc, long khauTru, String nguoiNhan, String sdtNhan,
                                 String diaChiGiao, boolean nhanTaiQuay, String ghiChu, String nguoi) {
        KenhBan kenh = nhanTaiQuay ? KenhBan.CUA_HANG : goc.getKenh();
        DonHang don = new DonHang(taoMaDon(), kenh, goc.getNguoiDung(), nguoiNhan, sdtNhan,
                nhanTaiQuay ? NHAN_TAI_QUAY : diaChiGiao, ghiChu);
        giuHangVaThemMuc(don, muc, nguoi, "Không đủ hàng để đổi: ");
        don.chotTien(0, khauTru);
        don.taoThanhToan(PhuongThuc.COD, null);
        don.batDau(nguoi, "Đơn đổi hàng cho đơn " + goc.getMaDon() + " (trừ " + DinhDangTien.tu(don.getGiamGia())
                + " giá trị hàng trả)");
        don.xacNhan(nguoi, don.getTongTien() > 0
                ? "Khách bù chênh lệch " + DinhDangTien.tu(don.getTongTien()) + " khi nhận hàng"
                : "Khách không phải trả thêm");
        if (nhanTaiQuay) {
            giaoTaiQuay(don, nguoi);
        }
        donHangRepository.save(don);
        log.info("{} tạo đơn đổi hàng {} cho đơn {}: {} dòng, khách bù {}", nguoi, don.getMaDon(), goc.getMaDon(),
                don.getDanhSachMuc().size(), don.getTongTien());
        return don;
    }

    /** Khách lấy hàng ngay tại quầy: đóng gói → giao → đã giao trong một lần, trừ kho, ghi đã thu tiền mặt. */
    private void giaoTaiQuay(DonHang don, String nguoi) {
        don.doiTrangThai(TrangThaiDon.DANG_DONG_GOI, nguoi, "Lấy hàng tại quầy");
        for (MucDonHang m : don.getDanhSachMuc()) {
            // Biến thể đã được khóa ở bước giữ hàng trong cùng giao dịch
            khoService.xuatKho(m.getBienThe(), m.getSoLuong(), "Bán tại quầy, đơn " + don.getMaDon(), nguoi);
        }
        don.doiTrangThai(TrangThaiDon.DANG_GIAO, nguoi, "Giao hàng tại quầy");
        don.doiTrangThai(TrangThaiDon.DA_GIAO, nguoi, "Khách đã nhận hàng tại quầy");
        if (don.getThanhToan().getPhuongThuc() == PhuongThuc.COD) {
            don.getThanhToan().ghiDaThuHo();
        }
    }

    /** Nhận tại quầy: 0; nhân viên nhập số: dùng số đó; để trống: như web (miễn phí từ mức cấu hình, còn lại phí cố định). */
    private long phiShipTaiQuay(boolean nhanTaiQuay, Long phiShipNhap, long tamTinh) {
        if (nhanTaiQuay) {
            return 0;
        }
        return phiShipNhap != null ? phiShipNhap : tinhPhiShip(tamTinh);
    }

    /** Phí giao hàng cố định app.order.phi-ship; miễn phí khi tạm tính ≥ app.order.mien-phi-ship-tu (0 = không miễn phí). */
    private long tinhPhiShip(long tamTinh) {
        if (tamTinh <= 0) {
            return 0;
        }
        return mienPhiShipTu > 0 && tamTinh >= mienPhiShipTu ? 0 : phiShipChuan;
    }

    // ----- Dùng chung -----

    /**
     * Khóa từng biến thể theo thứ tự id tăng dần (hai giao dịch không chờ nhau vòng tròn), kiểm tra còn bán,
     * giới hạn số lượng, đủ hàng; giữ hàng và chép thành dòng đơn. Có dòng lỗi thì gom lại ném 1 lỗi 409
     * → cả giao dịch hủy, các biến thể đã giữ ở vòng trên cũng được nhả.
     */
    private void giuHangVaThemMuc(DonHang don, Map<Long, Integer> soLuongTheoBienThe, String nguoi, String dauLoi) {
        List<String> loi = new ArrayList<>();
        for (Map.Entry<Long, Integer> e : new TreeMap<>(soLuongTheoBienThe).entrySet()) {
            BienThe bt = khoService.khoaBienThe(e.getKey());
            int sl = e.getValue();
            String ten = bt.getSanPham().getTen() + " " + bt.getDungTichMl() + "ml";
            if (!bt.isDangBan() || !bt.getSanPham().isDangBan()) {
                loi.add(ten + ": đã ngừng bán");
            } else if (sl > soLuongToiDa) {
                loi.add(ten + ": mỗi sản phẩm mua tối đa " + soLuongToiDa);
            } else if (bt.conLai() == 0) {
                loi.add(ten + ": tạm hết hàng");
            } else if (!khoService.giuHang(bt, sl, "Giữ cho đơn " + don.getMaDon(), nguoi)) {
                loi.add(ten + ": chỉ còn " + bt.conLai() + " sản phẩm");
            } else {
                don.themMuc(bt, sl);
            }
        }
        if (!loi.isEmpty()) {
            throw NghiepVuException.xungDot(dauLoi + String.join("; ", loi));
        }
    }

    /** HL + yyMMdd + 4 ký tự (bỏ chữ dễ nhầm O/0, I/1), ví dụ HL261108K7QD. Cũng là nội dung chuyển khoản. */
    private String taoMaDon() {
        String ngay = LocalDate.now().format(NGAY_MA);
        for (int lan = 0; lan < 10; lan++) {
            StringBuilder ma = new StringBuilder("HL").append(ngay);
            for (int i = 0; i < 4; i++) {
                ma.append(KY_TU_MA.charAt(ngauNhien.nextInt(KY_TU_MA.length())));
            }
            if (!donHangRepository.existsByMaDon(ma.toString())) {
                return ma.toString();
            }
        }
        throw new IllegalStateException("Không tạo được mã đơn không trùng");
    }
}
