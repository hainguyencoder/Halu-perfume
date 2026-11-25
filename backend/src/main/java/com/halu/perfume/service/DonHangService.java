package com.halu.perfume.service;

import com.halu.perfume.dto.response.ChuyenKhoanResponse;
import com.halu.perfume.dto.response.DonHangCuaToiResponse;
import com.halu.perfume.dto.response.DonHangResponse;
import com.halu.perfume.dto.response.TrangResponse;
import com.halu.perfume.exception.NghiepVuException;
import com.halu.perfume.integration.payment.VietQR;
import com.halu.perfume.model.entity.BienThe;
import com.halu.perfume.model.entity.DonHang;
import com.halu.perfume.model.entity.MucDonHang;
import com.halu.perfume.model.entity.NguoiDung;
import com.halu.perfume.model.entity.ThanhToan;
import com.halu.perfume.model.enums.PhuongThuc;
import com.halu.perfume.model.enums.TrangThaiVD;
import com.halu.perfume.model.enums.TrangThaiDon;
import com.halu.perfume.model.enums.TrangThaiTT;
import com.halu.perfume.repository.DonHangDieuKien;
import com.halu.perfume.repository.DonHangRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Các việc chung trên một đơn đã có: xem chi tiết, hủy đơn đang giữ hàng (nhả hàng, trả lượt mã giảm giá),
 * tự hủy đơn quá hạn thanh toán (gọi từ HuyDonQuaHanScheduler).
 * Lát 6 (xử lý đơn), lát 7 (khách hủy) dùng lại huyDangGiuHang.
 * Lát 7: "Đơn hàng của tôi" (danh sách theo nhóm trạng thái), khách tự hủy đơn còn chờ xác nhận (UC05, S9).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DonHangService {

    private final DonHangRepository donHangRepository;
    private final KhoService khoService;
    private final MaGiamGiaService maGiamGiaService;
    private final VietQR vietQR;
    private final ThongBaoEmailService thongBaoEmail;

    @Value("${app.order.hold-minutes:30}")
    private int soPhutGiuHang;

    @Value("${app.order.tu-xac-nhan-nhan-ngay:5}")
    private int soNgayTuXacNhan;

    /** Khách xem đơn của chính mình theo mã đơn; đơn của người khác coi như không có. */
    @Transactional(readOnly = true)
    public DonHangResponse cuaKhach(Long nguoiDungId, String maDon) {
        DonHang d = donHangRepository.findByMaDonAndNguoiDungId(maDon.trim().toUpperCase(Locale.ROOT), nguoiDungId)
                .orElseThrow(() -> NghiepVuException.khongTimThay("Không tìm thấy đơn hàng"));
        return choKhach(d);
    }

    // ----- Lát 7: "Đơn hàng của tôi", khách tự hủy (UC05, S9) -----

    /** Nhóm trạng thái cho các thẻ ở trang "Đơn hàng của tôi" (khách không cần phân biệt đã xác nhận / đóng gói). */
    public enum NhomDonKhach {
        CHO_XAC_NHAN(TrangThaiDon.CHO_XAC_NHAN),
        DANG_XU_LY(TrangThaiDon.DA_XAC_NHAN, TrangThaiDon.DANG_DONG_GOI),
        DANG_GIAO(TrangThaiDon.DANG_GIAO),
        DA_GIAO(TrangThaiDon.DA_GIAO, TrangThaiDon.HOAN_TAT),
        DA_HUY(TrangThaiDon.DA_HUY);

        private final Set<TrangThaiDon> trangThai;

        NhomDonKhach(TrangThaiDon dau, TrangThaiDon... con) {
            this.trangThai = EnumSet.of(dau, con);
        }

        static NhomDonKhach cua(TrangThaiDon t) {
            for (NhomDonKhach n : values()) {
                if (n.trangThai.contains(t)) {
                    return n;
                }
            }
            throw new IllegalStateException("Trạng thái chưa thuộc nhóm nào: " + t);
        }
    }

    private static final int KICH_THUOC_TOI_DA = 50;

    /** Đơn của khách, mới đặt trước; nhom = null là tất cả. */
    @Transactional(readOnly = true)
    public TrangResponse<DonHangCuaToiResponse> danhSachCuaKhach(Long nguoiDungId, NhomDonKhach nhom,
                                                                 int trang, int kichThuoc) {
        var trangHoi = PageRequest.of(Math.max(0, trang), Math.clamp(kichThuoc, 1, KICH_THUOC_TOI_DA),
                Sort.by(Sort.Direction.DESC, "ngayDat", "id"));
        var ketQua = donHangRepository.findAll(
                DonHangDieuKien.cuaKhach(nguoiDungId, nhom == null ? null : nhom.trangThai), trangHoi);
        return TrangResponse.tu(ketQua, DonHangCuaToiResponse::tu);
    }

    /** Số đơn của khách theo từng nhóm (đủ mọi nhóm, chưa có = 0). */
    @Transactional(readOnly = true)
    public Map<NhomDonKhach, Long> demCuaKhach(Long nguoiDungId) {
        Map<NhomDonKhach, Long> kq = new EnumMap<>(NhomDonKhach.class);
        for (NhomDonKhach n : NhomDonKhach.values()) {
            kq.put(n, 0L);
        }
        for (Object[] dong : donHangRepository.demCuaKhach(nguoiDungId)) {
            kq.merge(NhomDonKhach.cua((TrangThaiDon) dong[0]), (Long) dong[1], Long::sum);
        }
        return kq;
    }

    /**
     * Khách tự hủy đơn của mình (S9): chỉ khi đơn còn chờ xác nhận. Đã xác nhận thì không hủy theo ý khách nữa (409):
     * khách nhận hàng rồi gửi yêu cầu đổi trả (lát 9). Nhân viên vẫn hủy được vì lý do phía cửa hàng (hết hàng, chai hỏng…).
     * Nhả hàng đang giữ, trả lượt mã giảm giá (huyDangGiuHang). Đơn đã nhận tiền: ghi chú cần hoàn tiền (lát 9).
     */
    @Transactional
    public DonHangResponse khachHuy(Long nguoiDungId, String maDon, String lyDo) {
        DonHang tim = donHangRepository.findByMaDonAndNguoiDungId(maDon.trim().toUpperCase(Locale.ROOT), nguoiDungId)
                .orElseThrow(() -> NghiepVuException.khongTimThay("Không tìm thấy đơn hàng"));
        // Khóa đơn rồi kiểm lại: nhân viên có thể vừa xác nhận, tác vụ có thể vừa tự hủy
        DonHang d = donHangRepository.khoaTheoId(tim.getId())
                .orElseThrow(() -> NghiepVuException.khongTimThay("Không tìm thấy đơn hàng"));
        if (d.getTrangThai() == TrangThaiDon.DA_HUY) {
            throw NghiepVuException.xungDot("Đơn " + d.getMaDon() + " đã bị hủy trước đó");
        }
        if (!d.coTheHuy()) {
            throw NghiepVuException.xungDot("Đơn " + d.getMaDon() + " đã được cửa hàng xác nhận nên không tự hủy được."
                    + " Sau khi nhận hàng, bạn có thể gửi yêu cầu đổi trả ngay trên trang đơn hàng.");
        }
        boolean daNhanTien = d.getThanhToan().getTrangThai().daNhanTien();
        String ghiChu = "Khách hủy: " + lyDo.trim()
                + (daNhanTien ? " (đơn đã thanh toán – cần hoàn tiền cho khách)" : "");
        huyDangGiuHang(d, ghiChu, tenNguoi(d.getNguoiDung()));
        thongBaoEmail.baoDon(d, "Bạn đã hủy đơn: " + lyDo.trim());
        log.info("Khách #{} hủy đơn {}: {}", nguoiDungId, d.getMaDon(), lyDo.trim());
        return choKhach(d);
    }

    /**
     * Khách bấm "Đã nhận được hàng" (đơn đang giao): giống nhân viên kho chọn "Đã giao" – vận đơn và đơn DA_GIAO,
     * COD chưa trả → CHO_THU_HO (shipper đã thu, chờ đối soát); lịch sử ghi khách xác nhận để quản trị thấy.
     * Bắt đầu tính hạn đổi trả. Không gửi email (khách vừa tự bấm).
     */
    @Transactional
    public DonHangResponse khachXacNhanNhan(Long nguoiDungId, String maDon) {
        DonHang tim = donHangRepository.findByMaDonAndNguoiDungId(maDon.trim().toUpperCase(Locale.ROOT), nguoiDungId)
                .orElseThrow(() -> NghiepVuException.khongTimThay("Không tìm thấy đơn hàng"));
        // Khóa đơn rồi kiểm lại: nhân viên kho có thể vừa ghi kết quả giao
        DonHang d = donHangRepository.khoaTheoId(tim.getId())
                .orElseThrow(() -> NghiepVuException.khongTimThay("Không tìm thấy đơn hàng"));
        if (d.getTrangThai() == TrangThaiDon.DA_GIAO || d.getTrangThai() == TrangThaiDon.HOAN_TAT) {
            throw NghiepVuException.xungDot("Đơn " + d.getMaDon() + " đã được ghi nhận giao thành công");
        }
        if (!d.coTheXacNhanNhan()) {
            throw NghiepVuException.xungDot("Đơn " + d.getMaDon() + " chưa ở trạng thái đang giao nên chưa xác nhận nhận hàng được");
        }
        ghiDaGiao(d, tenNguoi(d.getNguoiDung()), "Khách xác nhận đã nhận hàng trên website");
        log.info("Khách #{} xác nhận đã nhận đơn {}", nguoiDungId, d.getMaDon());
        return choKhach(d);
    }

    /** Đơn đang giao đã bàn giao shipper quá app.order.tu-xac-nhan-nhan-ngay ngày mà khách chưa bấm "Đã nhận được hàng". */
    @Transactional(readOnly = true)
    public List<Long> idDonChoTuXacNhanNhan() {
        return donHangRepository.timIdChoTuXacNhanNhan(LocalDateTime.now().minusDays(soNgayTuXacNhan));
    }

    /**
     * Hệ thống tự xác nhận đã nhận hàng (như Shopee): đơn khách quên bấm, đơn khách lẻ Zalo / Facebook không có tài khoản.
     * Khóa đơn rồi kiểm lại (khách / kho có thể vừa đổi). Email khách (đơn có tài khoản). Trả true nếu đã chuyển.
     */
    @Transactional
    public boolean tuXacNhanNhan(Long donHangId) {
        DonHang d = donHangRepository.khoaTheoId(donHangId).orElse(null);
        if (d == null || !d.coTheXacNhanNhan()) {
            return false;
        }
        ghiDaGiao(d, KhoService.HE_THONG, "Hệ thống tự xác nhận đã nhận hàng (khách chưa bấm sau " + soNgayTuXacNhan
                + " ngày kể từ lúc giao cho shipper)");
        thongBaoEmail.baoDon(d, null);
        return true;
    }

    /** Vận đơn và đơn DA_GIAO; COD chưa trả thì ThanhToan = CHO_THU_HO. Dùng chung cho khách xác nhận và NV kho chọn "Đã giao". */
    void ghiDaGiao(DonHang d, String nguoi, String ghiChu) {
        d.getVanDon().capNhatTrangThai(TrangThaiVD.DA_GIAO, ghiChu);
        d.doiTrangThai(TrangThaiDon.DA_GIAO, nguoi, ghiChu == null ? "Khách đã nhận hàng" : ghiChu);
        ThanhToan tt = d.getThanhToan();
        if (tt.getPhuongThuc() == PhuongThuc.COD && tt.getTrangThai() == TrangThaiTT.CHUA_THANH_TOAN) {
            tt.ghiDaThuHo();
        }
    }

    DonHangResponse choKhach(DonHang d) {
        return DonHangResponse.tu(d, false, chuyenKhoan(d));
    }

    /** Bản cho nhân viên: có người đổi trạng thái, phí ship thật; QR chuyển khoản để gửi cho khách (đơn Zalo / FB). */
    DonHangResponse choNhanVien(DonHang d) {
        return DonHangResponse.tu(d, true, chuyenKhoan(d));
    }

    /** Thông tin chuyển khoản / QR: chỉ khi đơn chọn chuyển khoản, chưa nhận tiền, chưa hủy. */
    private ChuyenKhoanResponse chuyenKhoan(DonHang d) {
        ThanhToan tt = d.getThanhToan();
        if (tt.getPhuongThuc() != PhuongThuc.CHUYEN_KHOAN || tt.getTrangThai() != TrangThaiTT.CHUA_THANH_TOAN
                || d.getTrangThai() == TrangThaiDon.DA_HUY) {
            return null;
        }
        return vietQR.taoThongTin(tt);
    }

    // ----- Hủy -----

    /**
     * Hủy đơn mà hàng còn đang giữ trong kho (chờ xác nhận / đã xác nhận / đang đóng gói):
     * DonHang = DA_HUY (ghi lịch sử kèm lý do), nhả hàng đang giữ, trả lượt mã giảm giá.
     * Gọi trong @Transactional; đơn nên được khóa trước (DonHangRepository.khoaTheoId).
     * Đơn đã bàn giao shipper (hàng hoàn về) xử lý ở lát 6. Hoàn tiền đơn đã trả trước xử lý ở lát 7 / 9.
     */
    public void huyDangGiuHang(DonHang d, String lyDo, String nguoi) {
        if (!d.getTrangThai().dangGiuHang()) {
            throw NghiepVuException.xungDot("Đơn " + d.getMaDon() + " không còn ở trạng thái giữ hàng, không hủy theo cách này");
        }
        d.huy(lyDo, nguoi);
        // Khóa biến thể theo thứ tự id để hai giao dịch không chờ nhau vòng tròn
        List<MucDonHang> muc = d.getDanhSachMuc().stream()
                .sorted(Comparator.comparing(m -> m.getBienThe().getId())).toList();
        for (MucDonHang m : muc) {
            BienThe bt = khoService.khoaBienThe(m.getBienThe().getId());
            khoService.nhaHang(bt, m.getSoLuong(), "Nhả hàng giữ cho đơn " + d.getMaDon() + " (đơn bị hủy)", nguoi);
        }
        if (d.getMaGiamGia() != null) {
            maGiamGiaService.traLuot(d.getMaGiamGia().getId());
        }
    }

    /** Id các đơn trả trước đã quá hạn thanh toán (tác vụ định kỳ gọi rồi hủy từng đơn). */
    @Transactional(readOnly = true)
    public List<Long> idDonQuaHan() {
        return donHangRepository.timIdQuaHanThanhToan(LocalDateTime.now());
    }

    /**
     * Hủy một đơn quá hạn thanh toán (mỗi đơn một giao dịch). Kiểm tra lại sau khi khóa đơn:
     * nếu nhân viên vừa xác nhận đã nhận tiền thì bỏ qua. Trả về true nếu đã hủy.
     */
    @Transactional
    public boolean huyQuaHan(Long donHangId) {
        DonHang d = donHangRepository.khoaTheoId(donHangId).orElse(null);
        if (d == null || d.getTrangThai() != TrangThaiDon.CHO_XAC_NHAN
                || !d.getThanhToan().quaHan(LocalDateTime.now())) {
            return false;
        }
        huyDangGiuHang(d, "Quá hạn thanh toán " + soPhutGiuHang + " phút, hệ thống tự hủy và nhả hàng",
                KhoService.HE_THONG);
        thongBaoEmail.baoDon(d, "Quá hạn thanh toán " + soPhutGiuHang + " phút mà cửa hàng chưa nhận được tiền."
                + " Nếu bạn đã chuyển khoản, vui lòng liên hệ cửa hàng để được hoàn tiền.");
        log.info("Tự hủy đơn {} quá hạn thanh toán ({})", d.getMaDon(), d.getThanhToan().getPhuongThuc());
        return true;
    }

    /** "Họ tên (email)" ghi vào lịch sử đơn / lịch sử kho. */
    public static String tenNguoi(NguoiDung nd) {
        return nd.getHoTen() + " (" + nd.getEmail() + ")";
    }
}
