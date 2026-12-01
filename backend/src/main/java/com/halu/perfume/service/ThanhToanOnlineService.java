package com.halu.perfume.service;

import com.halu.perfume.dto.response.ThanhToanOnlineResponse;
import com.halu.perfume.exception.NghiepVuException;
import com.halu.perfume.integration.payment.KetQuaCong;
import com.halu.perfume.integration.payment.VnPayClient;
import com.halu.perfume.model.entity.DonHang;
import com.halu.perfume.model.entity.ThanhToan;
import com.halu.perfume.model.enums.PhuongThuc;
import com.halu.perfume.model.enums.TrangThaiDon;
import com.halu.perfume.model.enums.TrangThaiTT;
import com.halu.perfume.repository.DonHangRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Lát 12 – thanh toán online VNPay (UC11, sơ đồ S8; MoMo đã bỏ 2026-12-01).
 * <ul>
 *   <li>taoLink: khách bấm thanh toán (ngay sau khi đặt, hoặc "Thanh toán lại" khi lần trước không thành công);</li>
 *   <li>ipnVnPay: cổng gọi về báo kết quả – kênh chính thức để ghi nhận tiền;</li>
 * </ul>
 * (Bỏ 2026-12-02: tra cứu giao dịch (querydr) và hoàn tiền qua API VNPay – API merchant_webapi của môi trường
 * SANDBOX luôn lỗi (querydr trả 99 "Unexpected error" với mọi yêu cầu, refund trả HTTP 500), không thử được trên máy
 * cá nhân. Đơn VNPay hoàn tiền tay như chuyển khoản.)
 * Thiếu IPN (quên bật ngrok) thì đơn không tự cập nhật; quá hạn đơn tự hủy như chuyển khoản, IPN tới muộn vẫn được ghi.
 * Return URL của cổng chỉ để đưa khách về, không dùng tham số trên đó để ghi nhận tiền.
 * Trả thành công khi đơn còn chờ: ThanhToan = DA_THANH_TOAN, đơn tự xác nhận (như chuyển khoản đã đối soát), email khách.
 * Trả muộn khi đơn đã tự hủy: vẫn ghi đã nhận tiền để nhân viên thấy, chuyển khoản trả khách rồi bấm Hoàn tiền.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ThanhToanOnlineService {

    /** Giới hạn số tiền một giao dịch VNPay (VNĐ). */
    private static final long VNPAY_TOI_THIEU = 5_000;
    private static final long VNPAY_TOI_DA = 999_999_999;

    private final DonHangRepository donHangRepository;
    private final DonHangService donHangService;
    private final ThongBaoEmailService thongBaoEmail;
    private final VnPayClient vnPay;

    // ----- Cổng nào đang dùng được -----

    /** Các cổng đã cấu hình khóa (trang đặt hàng chỉ mở những cổng này). */
    public List<PhuongThuc> dangBat() {
        return vnPay.daCauHinh() ? List.of(PhuongThuc.VNPAY) : List.of();
    }

    /** null = đặt đơn VNPay với số tiền này được; còn lại là lý do (hiện ở ô phuongThuc). */
    public String lyDoKhongDung(PhuongThuc pt, long soTien) {
        if (!dangBat().contains(pt)) {
            return "Cửa hàng chưa bật thanh toán " + pt.ten() + ", vui lòng chọn cách khác";
        }
        if (soTien < VNPAY_TOI_THIEU || soTien > VNPAY_TOI_DA) {
            return pt.ten() + " chỉ nhận đơn từ " + DinhDangTien.tu(VNPAY_TOI_THIEU) + " tới " + DinhDangTien.tu(VNPAY_TOI_DA)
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
        String link = vnPay.taoLink(maThamChieu, tt.getSoTien(), moTa, ipKhach, bayGio, tt.getHanThanhToan());
        tt.batDauThanhToanOnline(maThamChieu);
        log.info("Khách #{} mở thanh toán {} cho đơn {} ({})", nguoiDungId, tt.getPhuongThuc(), d.getMaDon(), maThamChieu);
        return new ThanhToanOnlineResponse(d.getMaDon(), tt.getPhuongThuc(), link);
    }

    /** null = còn thanh toán online được. */
    static String lyDoKhongTraDuoc(DonHang d) {
        ThanhToan tt = d.getThanhToan();
        if (!tt.getPhuongThuc().online()) {
            return "Đơn " + d.getMaDon() + " không chọn thanh toán VNPay";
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

    // ----- Phụ trợ -----

    private static Map<String, String> phanHoi(String ma, String thongBao) {
        return Map.of("RspCode", ma, "Message", thongBao);
    }

    private static String chuan(String maDon) {
        return maDon == null ? "" : maDon.trim().toUpperCase(Locale.ROOT);
    }
}
