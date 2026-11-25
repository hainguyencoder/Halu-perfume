package com.halu.perfume.service;

import com.halu.perfume.dto.response.DonHangResponse;
import com.halu.perfume.dto.response.ThanhToanOnlineResponse;
import com.halu.perfume.exception.NghiepVuException;
import com.halu.perfume.integration.payment.KetQuaCong;
import com.halu.perfume.integration.payment.MoMoClient;
import com.halu.perfume.integration.payment.VnPayClient;
import com.halu.perfume.model.entity.DonHang;
import com.halu.perfume.model.entity.ThanhToan;
import com.halu.perfume.model.enums.PhuongThuc;
import com.halu.perfume.model.enums.TrangThaiDon;
import com.halu.perfume.model.enums.TrangThaiTT;
import com.halu.perfume.repository.DonHangRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Lát 12 – thanh toán online VNPay, MoMo (UC11, sơ đồ S8) và hoàn tiền qua cổng (S18).
 * <ul>
 *   <li>taoLink: khách bấm thanh toán (ngay sau khi đặt, hoặc "Thanh toán lại" khi lần trước không thành công);</li>
 *   <li>ipnVnPay / ipnMoMo: cổng gọi về báo kết quả – kênh chính thức để ghi nhận tiền;</li>
 *   <li>kiemTraLai / kiemTraTheoId: hỏi thẳng cổng (API tra cứu) khi khách quay về trang kết quả, hoặc trước khi tự hủy
 *       đơn quá hạn – phòng khi IPN không tới (chạy localhost không có ngrok, mạng chập chờn);</li>
 *   <li>hoanQuaCong: gọi API hoàn tiền của cổng trước khi ghi ThanhToan.hoanTien (đơn hủy đã trả / đổi trả hoàn tiền).</li>
 * </ul>
 * Return URL của cổng chỉ để đưa khách về, không dùng tham số trên đó để ghi nhận tiền.
 * Trả thành công khi đơn còn chờ: ThanhToan = DA_THANH_TOAN, đơn tự xác nhận (như chuyển khoản đã đối soát), email khách.
 * Trả muộn khi đơn đã tự hủy: vẫn ghi đã nhận tiền để nhân viên thấy và hoàn lại (nút Hoàn tiền của đơn hủy).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ThanhToanOnlineService {

    /** Giới hạn số tiền một giao dịch của từng cổng (VNĐ). */
    private static final long VNPAY_TOI_THIEU = 5_000;
    private static final long VNPAY_TOI_DA = 999_999_999;
    private static final long MOMO_TOI_THIEU = 1_000;
    private static final long MOMO_TOI_DA = 50_000_000;

    private final DonHangRepository donHangRepository;
    private final DonHangService donHangService;
    private final ThongBaoEmailService thongBaoEmail;
    private final VnPayClient vnPay;
    private final MoMoClient moMo;

    @Value("${app.public-base-url:}")
    private String publicBaseUrl;

    @Value("${server.port:8080}")
    private int cong;

    // ----- Cổng nào đang dùng được -----

    /** Các cổng đã cấu hình khóa (trang đặt hàng chỉ mở những cổng này). */
    public List<PhuongThuc> dangBat() {
        List<PhuongThuc> ds = new ArrayList<>();
        if (vnPay.daCauHinh()) {
            ds.add(PhuongThuc.VNPAY);
        }
        if (moMo.daCauHinh()) {
            ds.add(PhuongThuc.MOMO);
        }
        return ds;
    }

    /** null = đặt đơn VNPay / MoMo với số tiền này được; còn lại là lý do (hiện ở ô phuongThuc). */
    public String lyDoKhongDung(PhuongThuc pt, long soTien) {
        if (!dangBat().contains(pt)) {
            return "Cửa hàng chưa bật thanh toán " + pt.ten() + ", vui lòng chọn cách khác";
        }
        long toiThieu = pt == PhuongThuc.VNPAY ? VNPAY_TOI_THIEU : MOMO_TOI_THIEU;
        long toiDa = pt == PhuongThuc.VNPAY ? VNPAY_TOI_DA : MOMO_TOI_DA;
        if (soTien < toiThieu || soTien > toiDa) {
            return pt.ten() + " chỉ nhận đơn từ " + DinhDangTien.tu(toiThieu) + " tới " + DinhDangTien.tu(toiDa)
                    + ", vui lòng chọn cách thanh toán khác";
        }
        return null;
    }

    // ----- Khách thanh toán -----

    /** Tạo link thanh toán cho đơn của khách (mỗi lần một mã tham chiếu mới). */
    @Transactional
    public ThanhToanOnlineResponse taoLink(Long nguoiDungId, String maDon, String ipKhach) {
        DonHang d = donHangRepository.khoaTheoMaDonCuaKhach(chuan(maDon), nguoiDungId)
                .orElseThrow(() -> NghiepVuException.khongTimThay("Không tìm thấy đơn hàng"));
        ThanhToan tt = d.getThanhToan();
        String lyDo = lyDoKhongTraDuoc(d);
        if (lyDo != null) {
            throw NghiepVuException.xungDot(lyDo);
        }
        LocalDateTime bayGio = LocalDateTime.now();
        String maThamChieu = d.getMaDon() + "-" + bayGio.format(VnPayClient.NGAY_GIO);
        String moTa = "Thanh toan don hang " + d.getMaDon();
        String link = switch (tt.getPhuongThuc()) {
            case VNPAY -> vnPay.taoLink(maThamChieu, tt.getSoTien(), moTa, ipKhach, bayGio, tt.getHanThanhToan());
            case MOMO -> moMo.taoLink(maThamChieu, tt.getSoTien(), moTa, diaChiIpnMoMo(),
                    Duration.between(bayGio, tt.getHanThanhToan()).toMinutes());
            default -> throw new IllegalStateException();
        };
        tt.batDauThanhToanOnline(maThamChieu);
        log.info("Khách #{} mở thanh toán {} cho đơn {} ({})", nguoiDungId, tt.getPhuongThuc(), d.getMaDon(), maThamChieu);
        return new ThanhToanOnlineResponse(d.getMaDon(), tt.getPhuongThuc(), link);
    }

    /** null = còn thanh toán online được. */
    static String lyDoKhongTraDuoc(DonHang d) {
        ThanhToan tt = d.getThanhToan();
        if (!tt.getPhuongThuc().online()) {
            return "Đơn " + d.getMaDon() + " không chọn thanh toán VNPay / MoMo";
        }
        if (tt.getTrangThai() != TrangThaiTT.CHUA_THANH_TOAN) {
            return "Đơn " + d.getMaDon() + " đã được thanh toán";
        }
        if (d.getTrangThai() == TrangThaiDon.DA_HUY) {
            return "Đơn " + d.getMaDon() + " đã bị hủy";
        }
        if (d.getTrangThai() != TrangThaiDon.CHO_XAC_NHAN) {
            return "Đơn " + d.getMaDon() + " không còn chờ thanh toán";
        }
        if (tt.quaHan(LocalDateTime.now().plusMinutes(1))) {
            return "Đơn " + d.getMaDon() + " đã hết hạn thanh toán và sẽ tự hủy";
        }
        return null;
    }

    /**
     * Khách quay về từ cổng (trang kết quả) hoặc bấm "Kiểm tra lại": chưa thấy IPN thì hỏi cổng; trả đơn mới nhất.
     * Lỗi khi hỏi cổng không chặn khách xem đơn.
     */
    @Transactional
    public DonHangResponse kiemTraLai(Long nguoiDungId, String maDon) {
        DonHang d = donHangRepository.khoaTheoMaDonCuaKhach(chuan(maDon), nguoiDungId)
                .orElseThrow(() -> NghiepVuException.khongTimThay("Không tìm thấy đơn hàng"));
        hoiCong(d, "khách kiểm tra");
        return donHangService.choKhach(d);
    }

    /** Tác vụ tự hủy gọi trước khi hủy đơn quá hạn: biết đâu khách đã trả mà IPN chưa tới. */
    @Transactional
    public void kiemTraTheoId(Long donHangId) {
        donHangRepository.khoaTheoId(donHangId).ifPresent(d -> hoiCong(d, "trước khi tự hủy"));
    }

    private void hoiCong(DonHang d, String nguon) {
        ThanhToan tt = d.getThanhToan();
        String maTC = tt.getMaThamChieu();
        if (!tt.getPhuongThuc().online() || tt.getTrangThai() != TrangThaiTT.CHUA_THANH_TOAN || maTC == null) {
            return;
        }
        try {
            KetQuaCong kq = tt.getPhuongThuc() == PhuongThuc.VNPAY
                    ? vnPay.truyVan(maTC, thoiDiemTao(maTC))
                    : moMo.truyVan(maTC);
            if (kq != null) {
                apDung(d, maTC, kq, "tra cứu " + tt.getPhuongThuc().ten() + " (" + nguon + ")");
            }
        } catch (NghiepVuException | IllegalArgumentException e) {
            log.warn("Không tra cứu được giao dịch {} của đơn {}: {}", maTC, d.getMaDon(), e.getMessage());
        }
    }

    // ----- IPN -----

    /**
     * IPN VNPay (GET, tham số trên URL). Trả RspCode theo quy ước VNPay: 00 đã ghi nhận, 01 không có đơn,
     * 02 đơn đã ghi nhận trước đó, 04 sai số tiền, 97 sai chữ ký. Thanh toán thất bại vẫn trả 00 (đã nhận thông báo).
     */
    @Transactional
    public Map<String, String> ipnVnPay(Map<String, String> p) {
        if (!vnPay.chuKyHopLe(p)) {
            log.warn("IPN VNPay sai chữ ký: {}", p.get("vnp_TxnRef"));
            return phanHoi("97", "Invalid signature");
        }
        String maTC = p.getOrDefault("vnp_TxnRef", "");
        DonHang d = timTheoThamChieu(maTC, PhuongThuc.VNPAY);
        if (d == null) {
            return phanHoi("01", "Order not found");
        }
        KetQuaCong kq = vnPay.docKetQua(p);
        if (kq.soTien() != d.getThanhToan().getSoTien()) {
            log.warn("IPN VNPay đơn {}: số tiền {} khác {}", d.getMaDon(), kq.soTien(), d.getThanhToan().getSoTien());
            return phanHoi("04", "Invalid amount");
        }
        if (d.getThanhToan().getTrangThai() != TrangThaiTT.CHUA_THANH_TOAN) {
            return phanHoi("02", "Order already confirmed");
        }
        apDung(d, maTC, kq, "IPN VNPay");
        return phanHoi("00", "Confirm Success");
    }

    /** IPN MoMo (POST JSON). MoMo chỉ cần HTTP 204; thông báo sai / không khớp thì bỏ qua, ghi log. */
    @Transactional
    public void ipnMoMo(Map<String, Object> body) {
        if (!moMo.chuKyIpnHopLe(body)) {
            log.warn("IPN MoMo sai chữ ký: {}", body.get("orderId"));
            return;
        }
        String maTC = String.valueOf(body.get("orderId"));
        DonHang d = timTheoThamChieu(maTC, PhuongThuc.MOMO);
        if (d == null) {
            log.warn("IPN MoMo: không có đơn cho {}", maTC);
            return;
        }
        KetQuaCong kq = moMo.docKetQua(body);
        if (kq.soTien() != d.getThanhToan().getSoTien()) {
            log.warn("IPN MoMo đơn {}: số tiền {} khác {}", d.getMaDon(), kq.soTien(), d.getThanhToan().getSoTien());
            return;
        }
        if (d.getThanhToan().getTrangThai() != TrangThaiTT.CHUA_THANH_TOAN) {
            return;
        }
        apDung(d, maTC, kq, "IPN MoMo");
    }

    /** Mã tham chiếu "maDon-thờiĐiểm" → đơn (đã khóa) của đúng cổng; không có thì null. */
    private DonHang timTheoThamChieu(String maTC, PhuongThuc pt) {
        int gach = maTC.indexOf('-');
        if (gach <= 0) {
            return null;
        }
        return donHangRepository.khoaTheoMaDon(maTC.substring(0, gach))
                .filter(d -> d.getThanhToan().getPhuongThuc() == pt)
                .orElse(null);
    }

    /** Ghi kết quả cổng báo vào đơn đã khóa (ThanhToan đang CHUA_THANH_TOAN). */
    private void apDung(DonHang d, String maTC, KetQuaCong kq, String nguon) {
        ThanhToan tt = d.getThanhToan();
        String cong = tt.getPhuongThuc().ten();
        switch (kq.tinhTrang()) {
            case THANH_CONG -> {
                if (kq.soTien() != tt.getSoTien()) {
                    log.warn("{} đơn {}: số tiền {} khác {}, không ghi nhận", nguon, d.getMaDon(), kq.soTien(), tt.getSoTien());
                    return;
                }
                tt.xacNhanOnline(maTC, kq.maGiaoDich(), kq.luc());
                if (d.getTrangThai() == TrangThaiDon.CHO_XAC_NHAN) {
                    d.xacNhan(KhoService.HE_THONG, "Đã nhận thanh toán " + cong + " " + DinhDangTien.tu(tt.getSoTien())
                            + (kq.maGiaoDich() == null ? "" : " (mã GD " + kq.maGiaoDich() + ")") + ", đơn được xác nhận");
                    thongBaoEmail.baoDon(d, null);
                } else {
                    // Đơn đã tự hủy (quá hạn) / khách đã hủy mà tiền vẫn về: nhân viên hoàn lại ở trang đơn
                    thongBaoEmail.thanhToanSauKhiHuy(d);
                    log.warn("Đơn {} ({}) nhận thanh toán {} sau khi đã hủy – cần hoàn tiền", d.getMaDon(),
                            d.getTrangThai(), cong);
                }
                log.info("{}: đơn {} đã thanh toán {} ({})", nguon, d.getMaDon(), DinhDangTien.tu(tt.getSoTien()), maTC);
            }
            case THAT_BAI -> {
                // Chỉ ghi lý do của lần trả mới nhất (link cũ khách bỏ dở không làm rối thông báo)
                if (maTC.equals(tt.getMaThamChieu())) {
                    tt.ghiKetQuaCong(kq.thongBao());
                }
                log.info("{}: đơn {} thanh toán không thành công ({}): {}", nguon, d.getMaDon(), maTC, kq.thongBao());
            }
            case CHUA_XONG -> {
            }
        }
    }

    // ----- Hoàn tiền qua cổng (S18) -----

    /**
     * Đơn VNPay / MoMo: gọi API hoàn tiền của cổng (gọi trong giao dịch, trước ThanhToan.hoanTien). Cổng từ chối thì
     * ném 409, không ghi gì. Trả ghi chú "Hoàn qua VNPay, mã GD …" để nối vào ghi chú hoàn tiền.
     * Đơn COD / chuyển khoản trả null (nhân viên tự chuyển khoản lại như lát 9).
     */
    public String hoanQuaCong(DonHang d, long soTien, String nguoiLam) {
        ThanhToan tt = d.getThanhToan();
        if (!tt.getPhuongThuc().online()) {
            return null;
        }
        if (tt.getMaThamChieu() == null || tt.getMaGiaoDich() == null) {
            throw NghiepVuException.xungDot("Đơn không có mã giao dịch " + tt.getPhuongThuc().ten()
                    + " nên không hoàn tự động được");
        }
        String moTa = "Hoan tien don hang " + d.getMaDon();
        String maHoan = switch (tt.getPhuongThuc()) {
            case VNPAY -> vnPay.hoanTien(tt.getMaThamChieu(), tt.getMaGiaoDich(), thoiDiemTao(tt.getMaThamChieu()),
                    soTien, tt.getSoTienHoan() == 0 && soTien == tt.getSoTien(), moTa, khongDau(nguoiLam));
            case MOMO -> moMo.hoanTien(d.getMaDon() + "-H" + LocalDateTime.now().format(VnPayClient.NGAY_GIO),
                    tt.getMaGiaoDich(), soTien, moTa);
            default -> throw new IllegalStateException();
        };
        log.info("{} hoàn {} qua {} cho đơn {} (mã GD hoàn {})", nguoiLam, DinhDangTien.tu(soTien),
                tt.getPhuongThuc().ten(), d.getMaDon(), maHoan);
        return "Hoàn qua " + tt.getPhuongThuc().ten() + ", mã GD " + maHoan;
    }

    // ----- Phụ trợ -----

    private String diaChiIpnMoMo() {
        String goc = publicBaseUrl == null || publicBaseUrl.isBlank() ? "http://localhost:" + cong : publicBaseUrl.trim();
        if (goc.endsWith("/")) {
            goc = goc.substring(0, goc.length() - 1);
        }
        return goc + "/api/thanh-toan/momo/ipn";
    }

    /** Thời điểm tạo giao dịch nằm sau dấu gạch của mã tham chiếu (VNPay cần khi tra cứu / hoàn tiền). */
    private static LocalDateTime thoiDiemTao(String maTC) {
        try {
            return LocalDateTime.parse(maTC.substring(maTC.lastIndexOf('-') + 1), VnPayClient.NGAY_GIO);
        } catch (DateTimeParseException | StringIndexOutOfBoundsException e) {
            throw new IllegalArgumentException("Mã tham chiếu không hợp lệ: " + maTC);
        }
    }

    private static Map<String, String> phanHoi(String ma, String thongBao) {
        return Map.of("RspCode", ma, "Message", thongBao);
    }

    private static String chuan(String maDon) {
        return maDon == null ? "" : maDon.trim().toUpperCase(Locale.ROOT);
    }

    private static String khongDau(String s) {
        String kq = TaoSlug.tu(s == null ? "" : s, 100).replace('-', ' ').trim();
        return kq.isBlank() ? "HALU" : kq;
    }
}
