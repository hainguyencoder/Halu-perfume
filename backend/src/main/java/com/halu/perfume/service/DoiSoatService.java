package com.halu.perfume.service;

import com.halu.perfume.dto.request.DoiSoatRequest;
import com.halu.perfume.dto.request.DongDoiSoatRequest;
import com.halu.perfume.dto.response.DoiSoatResponse;
import com.halu.perfume.dto.response.KetQuaDoiSoatResponse;
import com.halu.perfume.dto.response.TongQuanDoiSoatResponse;
import com.halu.perfume.dto.response.TrangResponse;
import com.halu.perfume.exception.NghiepVuException;
import com.halu.perfume.model.entity.DonHang;
import com.halu.perfume.model.entity.NguoiDung;
import com.halu.perfume.model.entity.ThanhToan;
import com.halu.perfume.model.enums.PhuongThuc;
import com.halu.perfume.model.enums.TrangThaiDon;
import com.halu.perfume.model.enums.TrangThaiTT;
import com.halu.perfume.model.enums.TrangThaiVD;
import com.halu.perfume.repository.DonHangDieuKien;
import com.halu.perfume.repository.DonHangRepository;
import com.halu.perfume.repository.NguoiDungRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.List;

/**
 * Đối soát thanh toán (UC19, sơ đồ S17) – NV bán hàng đối chiếu sao kê ngân hàng / bảng kê COD:
 * <ul>
 *   <li>Chuyển khoản: số tiền nhận khớp số phải trả → ThanhToan = DA_THANH_TOAN, đơn tự xác nhận (CHO_XAC_NHAN → DA_XAC_NHAN).</li>
 *   <li>COD: tiền shipper / tiền két tại quầy khớp → ThanhToan CHO_THU_HO → DA_DOI_SOAT. (2026-11-20) Đơn COD còn đang giao
 *   (khách chưa bấm đã nhận) mà tiền thu hộ đã về: đối soát được luôn – có tiền nghĩa là shipper đã giao, đơn chuyển DA_GIAO trước.</li>
 * </ul>
 * Khớp là bằng đúng số tiền. Lệch / chưa thấy tiền / đơn không còn chờ đối soát thì giữ nguyên, trả về danh sách lệch.
 * Đối soát cả lượt: mỗi đơn một giao dịch riêng (khóa đơn, kiểm lại), dòng lỗi không làm hỏng dòng khớp.
 * VNPay / MoMo cập nhật qua IPN (lát 12), không đối soát tay.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DoiSoatService {

    /** Giá trị lọc "tiền mặt thu tại quầy" (COD không có vận đơn). */
    public static final String TAI_QUAY = "TAI_QUAY";

    public enum Loai { CHUYEN_KHOAN, COD }

    private static final int KICH_THUOC_TOI_DA = 100;

    private final DonHangRepository donHangRepository;
    private final NguoiDungRepository nguoiDungRepository;
    private final TransactionTemplate transactionTemplate;
    private final ThongBaoEmailService thongBaoEmail;
    private final DonHangService donHangService;

    // ----- Xem -----

    /** Đơn chờ đối soát, cũ nhất trước (chuyển khoản gần hết hạn / tiền COD giữ lâu nhất lên đầu). */
    @Transactional(readOnly = true)
    public TrangResponse<DoiSoatResponse> danhSach(Loai loai, String donVi, String tuKhoa, int trang, int kichThuoc) {
        var trangHoi = PageRequest.of(Math.max(0, trang), Math.clamp(kichThuoc, 1, KICH_THUOC_TOI_DA),
                Sort.by(Sort.Direction.ASC, "ngayDat", "id"));
        var ketQua = donHangRepository.findAll(
                DonHangDieuKien.choDoiSoat(loai == Loai.CHUYEN_KHOAN, donVi, TAI_QUAY, tuKhoa), trangHoi);
        return TrangResponse.tu(ketQua, DoiSoatResponse::tu);
    }

    @Transactional(readOnly = true)
    public TongQuanDoiSoatResponse tongQuan() {
        Object[] ck = donHangRepository.tongChuyenKhoanCho().getFirst();
        List<TongQuanDoiSoatResponse.NhomCod> cod = new ArrayList<>();
        long soCod = 0;
        long tienCod = 0;
        for (Object[] dong : donHangRepository.tongCodChoTheoDonVi()) {
            long so = so(dong[1]);
            long tien = so(dong[2]);
            cod.add(new TongQuanDoiSoatResponse.NhomCod(dong[0] == null ? TAI_QUAY : (String) dong[0], so, tien));
            soCod += so;
            tienCod += tien;
        }
        return new TongQuanDoiSoatResponse(so(ck[0]), so(ck[1]), soCod, tienCod, cod);
    }

    // ----- Đối soát -----

    /** Một lượt đối soát nhiều đơn (trang Đối soát). */
    public KetQuaDoiSoatResponse doiSoat(DoiSoatRequest req, Long nguoiId) {
        String nguoi = DonHangService.tenNguoi(nguoi(nguoiId));
        List<KetQuaDoiSoatResponse.Dong> khop = new ArrayList<>();
        List<KetQuaDoiSoatResponse.Dong> lech = new ArrayList<>();
        for (DongDoiSoatRequest dong : req.dong()) {
            KetQuaDoiSoatResponse.Dong kq;
            try {
                kq = transactionTemplate.execute(trangThai -> {
                    DonHang d = donHangRepository.khoaTheoId(dong.donHangId())
                            .orElseThrow(() -> NghiepVuException.khongTimThay("Không tìm thấy đơn hàng"));
                    return apDung(d, dong.soTienNhan(), dong.maGiaoDich(), nguoi);
                });
            } catch (NghiepVuException e) {
                kq = new KetQuaDoiSoatResponse.Dong(dong.donHangId(), null, null, 0, dong.soTienNhan(), 0, false,
                        e.getMessage());
            }
            (kq.khop() ? khop : lech).add(kq);
        }
        long tong = khop.stream().mapToLong(KetQuaDoiSoatResponse.Dong::soTienCan).sum();
        log.info("{} đối soát {} đơn: {} khớp ({}), {} lệch", nguoi, req.dong().size(), khop.size(),
                DinhDangTien.tu(tong), lech.size());
        return new KetQuaDoiSoatResponse(khop, lech, tong);
    }

    /**
     * Đối chiếu tiền của một đơn đã khóa (gọi trong giao dịch; dùng chung cho trang Đối soát và nút trên chi tiết đơn).
     * Khớp thì đổi trạng thái tiền (và xác nhận đơn chuyển khoản); không khớp thì không đổi gì, trả lý do.
     */
    KetQuaDoiSoatResponse.Dong apDung(DonHang d, long soTienNhan, String maGiaoDich, String nguoi) {
        ThanhToan tt = d.getThanhToan();
        long can = tt.getSoTien();
        String lyDo = lyDoKhongDoiSoatDuoc(d);
        if (lyDo == null && soTienNhan != can) {
            lyDo = "Nhận " + DinhDangTien.tu(soTienNhan) + ", cần " + DinhDangTien.tu(can) + " ("
                    + (soTienNhan < can ? "thiếu " : "thừa ") + DinhDangTien.tu(Math.abs(soTienNhan - can)) + ")";
        }
        if (lyDo != null) {
            return dong(d, soTienNhan, false, lyDo);
        }
        String maGD = maGiaoDich == null || maGiaoDich.isBlank() ? null : maGiaoDich.trim();
        if (tt.getPhuongThuc() == PhuongThuc.CHUYEN_KHOAN) {
            tt.xacNhanChuyenKhoan(maGD);
            d.xacNhan(nguoi, "Đã nhận chuyển khoản " + DinhDangTien.tu(soTienNhan)
                    + (maGD == null ? "" : " (mã GD " + maGD + ")") + ", đơn được xác nhận");
            // Email: đã nhận tiền, đơn được xác nhận (gửi khi giao dịch của dòng này lưu xong)
            thongBaoEmail.baoDon(d, null);
            log.info("{} xác nhận đã nhận chuyển khoản đơn {} ({})", nguoi, d.getMaDon(), DinhDangTien.tu(soTienNhan));
        } else {
            if (d.getTrangThai() == TrangThaiDon.DANG_GIAO) {
                // Tiền thu hộ đã về = shipper đã giao được hàng
                donHangService.ghiDaGiao(d, nguoi, "Đã nhận tiền thu hộ từ " + d.getVanDon().getDonVi()
                        + " (đối soát COD) – hàng đã giao tới khách");
                thongBaoEmail.baoDon(d, null);
            }
            tt.doiSoatCOD(soTienNhan, maGD);
            log.info("{} đối soát COD đơn {} ({})", nguoi, d.getMaDon(), DinhDangTien.tu(soTienNhan));
        }
        return dong(d, soTienNhan, true, null);
    }

    /** Đơn có đang chờ đối soát không; null = được, còn lại là lý do không được. */
    static String lyDoKhongDoiSoatDuoc(DonHang d) {
        ThanhToan tt = d.getThanhToan();
        return switch (tt.getPhuongThuc()) {
            case CHUYEN_KHOAN -> {
                if (tt.getTrangThai() != TrangThaiTT.CHUA_THANH_TOAN) {
                    yield "Đơn đã ghi nhận tiền trước đó";
                }
                if (d.getTrangThai() == TrangThaiDon.DA_HUY) {
                    yield "Đơn đã bị hủy (quá hạn hoặc khách hủy). Nếu khách đã chuyển tiền thì cần hoàn lại cho khách";
                }
                yield d.getTrangThai() == TrangThaiDon.CHO_XAC_NHAN ? null
                        : "Đơn đang ở trạng thái " + d.getTrangThai() + ", không chờ chuyển khoản";
            }
            case COD -> tt.getTrangThai() == TrangThaiTT.CHO_THU_HO || codDangGiao(d) ? null
                    : tt.getTrangThai() != TrangThaiTT.CHUA_THANH_TOAN ? "Đơn đã đối soát trước đó"
                    : d.getVanDon() != null && d.getVanDon().getTrangThai() == TrangThaiVD.HOAN_VE
                    ? "Đơn giao thất bại, hàng đang hoàn về nên không có tiền thu hộ"
                    : "Đơn COD chưa giao cho shipper, chưa có tiền thu hộ";
            case VNPAY, MOMO -> "Đơn VNPay / MoMo được cập nhật tự động qua cổng thanh toán, không đối soát tay";
        };
    }

    /** COD chưa thu, đơn và vận đơn đang giao (khách chưa xác nhận đã nhận). */
    static boolean codDangGiao(DonHang d) {
        return d.getThanhToan().getPhuongThuc() == PhuongThuc.COD
                && d.getThanhToan().getTrangThai() == TrangThaiTT.CHUA_THANH_TOAN
                && d.getTrangThai() == TrangThaiDon.DANG_GIAO
                && d.getVanDon() != null && d.getVanDon().getTrangThai() == TrangThaiVD.DANG_GIAO;
    }

    private static KetQuaDoiSoatResponse.Dong dong(DonHang d, long soTienNhan, boolean khop, String lyDo) {
        long can = d.getThanhToan().getSoTien();
        return new KetQuaDoiSoatResponse.Dong(d.getId(), d.getMaDon(), d.getThanhToan().getPhuongThuc(), can,
                soTienNhan, soTienNhan - can, khop, lyDo);
    }

    private NguoiDung nguoi(Long id) {
        return nguoiDungRepository.findById(id)
                .orElseThrow(() -> NghiepVuException.khongTimThay("Không tìm thấy tài khoản"));
    }

    private static long so(Object o) {
        return o == null ? 0 : ((Number) o).longValue();
    }
}
