package com.halu.perfume.service;

import com.halu.perfume.dto.response.BaoCaoResponse;
import com.halu.perfume.dto.response.TongQuanKhoResponse;
import com.halu.perfume.exception.NghiepVuException;
import com.halu.perfume.model.entity.HinhAnh;
import com.halu.perfume.model.entity.SanPham;
import com.halu.perfume.model.enums.KenhBan;
import com.halu.perfume.model.enums.PhuongThuc;
import com.halu.perfume.model.enums.TrangThaiDon;
import com.halu.perfume.repository.BienTheRepository;
import com.halu.perfume.repository.DonHangRepository;
import com.halu.perfume.repository.MucDonHangRepository;
import com.halu.perfume.repository.NguoiDungRepository;
import com.halu.perfume.repository.SanPhamRepository;
import com.halu.perfume.repository.ThanhToanRepository;
import com.halu.perfume.repository.VanDonRepository;
import com.halu.perfume.repository.YeuCauDoiTraRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Lát 11 – báo cáo thống kê (UC16, sơ đồ trình tự S15), chỉ chủ cửa hàng.
 * Doanh thu chỉ tính tiền đã về thật (S15): đơn có ThanhToan DA_THANH_TOAN / DA_DOI_SOAT (hoặc HOAN_TIEN – đã nhận rồi mới hoàn),
 * ghi vào ngày nhận tiền của khách (thoiGianTT: lúc NV xác nhận chuyển khoản, lúc giao xong / thu tiền tại quầy với COD);
 * tiền hoàn trừ vào đúng ngày hoàn từng lần (đơn hủy: lúc hoàn; đổi trả: ngày hoàn tất của từng yêu cầu). COD đã thu nhưng chưa đối soát chưa tính (báo riêng ở choThuHo).
 * Số liệu nhỏ (chạy trên máy cá nhân) nên lấy từng dòng tiền rồi cộng trong Java – gom theo ngày / tháng / kênh dễ đọc hơn SQL.
 */
@Service
@RequiredArgsConstructor
public class BaoCaoService {

    /** Kỳ dài hơn số ngày này thì biểu đồ gom theo tháng. */
    private static final int SO_NGAY_TOI_DA_THEO_NGAY = 62;
    /** Kỳ báo cáo dài nhất (ngày). */
    private static final int SO_NGAY_TOI_DA = 731;
    private static final int SO_SAN_PHAM_BAN_CHAY = 10;

    private final ThanhToanRepository thanhToanRepository;
    private final DonHangRepository donHangRepository;
    private final MucDonHangRepository mucDonHangRepository;
    private final SanPhamRepository sanPhamRepository;
    private final BienTheRepository bienTheRepository;
    private final NguoiDungRepository nguoiDungRepository;
    private final KhoService khoService;
    private final YeuCauDoiTraRepository yeuCauDoiTraRepository;
    private final VanDonRepository vanDonRepository;

    /** tuNgay, denNgay null = 30 ngày gần nhất tính tới hôm nay. */
    @Transactional(readOnly = true)
    public BaoCaoResponse baoCao(LocalDate tuNgay, LocalDate denNgay) {
        LocalDate den = denNgay != null ? denNgay : LocalDate.now();
        LocalDate tu = tuNgay != null ? tuNgay : den.minusDays(29);
        if (tu.isAfter(den)) {
            throw NghiepVuException.khongHopLe("denNgay", "Ngày kết thúc phải từ ngày bắt đầu trở đi");
        }
        long soNgay = ChronoUnit.DAYS.between(tu, den) + 1;
        if (soNgay > SO_NGAY_TOI_DA) {
            throw NghiepVuException.khongHopLe("tuNgay", "Mỗi lần xem tối đa " + SO_NGAY_TOI_DA + " ngày (2 năm)");
        }
        boolean theoThang = soNgay > SO_NGAY_TOI_DA_THEO_NGAY;
        LocalDateTime batDau = tu.atStartOfDay();
        LocalDateTime ketThuc = den.plusDays(1).atStartOfDay();

        List<Object[]> nhan = thanhToanRepository.tienNhan(batDau, ketThuc);
        List<Object[]> hoan = tienHoan(batDau, ketThuc);

        // Biểu đồ: đủ mọi ngày / tháng trong kỳ (kể cả ngày không bán được) để cột không bị hụt
        Map<String, long[]> bieuDo = new LinkedHashMap<>();
        if (theoThang) {
            for (YearMonth t = YearMonth.from(tu); !t.isAfter(YearMonth.from(den)); t = t.plusMonths(1)) {
                bieuDo.put(t.toString(), new long[3]);
            }
        } else {
            for (LocalDate n = tu; !n.isAfter(den); n = n.plusDays(1)) {
                bieuDo.put(n.toString(), new long[3]);
            }
        }
        Function<LocalDateTime, String> moc = luc -> theoThang ? YearMonth.from(luc).toString() : luc.toLocalDate().toString();
        Map<KenhBan, long[]> theoKenh = new EnumMap<>(KenhBan.class);
        Map<PhuongThuc, long[]> theoPt = new EnumMap<>(PhuongThuc.class);
        // long[] = {tiền nhận, tiền hoàn, số đơn có tiền}
        for (Object[] d : nhan) {
            long tien = so(d[1]);
            for (long[] o : List.of(bieuDo.get(moc.apply((LocalDateTime) d[0])),
                    theoKenh.computeIfAbsent((KenhBan) d[2], k -> new long[3]),
                    theoPt.computeIfAbsent((PhuongThuc) d[3], k -> new long[3]))) {
                o[0] += tien;
                o[2]++;
            }
        }
        for (Object[] d : hoan) {
            long tien = so(d[1]);
            for (long[] o : List.of(bieuDo.get(moc.apply((LocalDateTime) d[0])),
                    theoKenh.computeIfAbsent((KenhBan) d[2], k -> new long[3]),
                    theoPt.computeIfAbsent((PhuongThuc) d[3], k -> new long[3]))) {
                o[1] += tien;
            }
        }

        // Đơn đặt trong kỳ
        Map<TrangThaiDon, Long> theoTrangThai = new EnumMap<>(TrangThaiDon.class);
        for (TrangThaiDon tt : TrangThaiDon.values()) {
            theoTrangThai.put(tt, 0L);
        }
        for (Object[] d : donHangRepository.demTrongKy(batDau, ketThuc)) {
            theoTrangThai.put((TrangThaiDon) d[0], so(d[1]));
        }
        long soDonDat = theoTrangThai.values().stream().mapToLong(Long::longValue).sum();
        var donHang = new BaoCaoResponse.DonHang(soDonDat,
                theoTrangThai.get(TrangThaiDon.DA_GIAO) + theoTrangThai.get(TrangThaiDon.HOAN_TAT),
                theoTrangThai.entrySet().stream()
                        .filter(e -> e.getKey() != TrangThaiDon.DA_GIAO && e.getKey() != TrangThaiDon.HOAN_TAT
                                && e.getKey() != TrangThaiDon.DA_HUY)
                        .mapToLong(Map.Entry::getValue).sum(),
                theoTrangThai.get(TrangThaiDon.DA_HUY), theoTrangThai);

        TongQuanKhoResponse kho = khoService.tongQuan();
        Object[] ton = bienTheRepository.tongTonKho().getFirst();
        Object[] choThu = thanhToanRepository.tongChoThuHo().getFirst();

        return new BaoCaoResponse(tu, den, theoThang ? "THANG" : "NGAY",
                tien(tu, den, nhan, hoan, soDonDat),
                kyTruoc(tu, soNgay),
                bieuDo.entrySet().stream()
                        .map(e -> new BaoCaoResponse.Diem(e.getKey(), e.getValue()[0], e.getValue()[1],
                                e.getValue()[0] - e.getValue()[1], e.getValue()[2]))
                        .toList(),
                nhom(theoKenh), nhom(theoPt), donHang,
                sanPhamBanChay(batDau, ketThuc),
                new BaoCaoResponse.Khach(nguoiDungRepository.demKhachMoi(batDau, ketThuc),
                        donHangRepository.demKhachMuaTrongKy(batDau, ketThuc)),
                new BaoCaoResponse.TonKho(kho.nguongCanhBao(), kho.soBienTheDangBan(), kho.soSapHet(), kho.soHetHang(),
                        so(ton[0]), so(ton[1]), so(ton[2])),
                new BaoCaoResponse.ChoThuHo(so(choThu[0]), so(choThu[1])),
                chiPhi(batDau, ketThuc));
    }

    /** Chi phí cửa hàng tự chịu trong kỳ – báo riêng, không đụng tới doanh thu thực. */
    private BaoCaoResponse.ChiPhi chiPhi(LocalDateTime tu, LocalDateTime den) {
        Object[] hong = yeuCauDoiTraRepository.chiPhiHangHong(tu, den).getFirst();
        Object[] hoanVe = yeuCauDoiTraRepository.chiPhiShipHoanVe(tu, den).getFirst();
        Object[] mienPhi = vanDonRepository.chiPhiShipMienPhi(tu, den).getFirst();
        var hangHong = new BaoCaoResponse.HangHong(so(hong[0]), so(hong[1]));
        var shipHoanVe = new BaoCaoResponse.ShipHoanVe(so(hoanVe[0]), so(hoanVe[1]), so(hoanVe[2]));
        var shipMienPhi = new BaoCaoResponse.ShipMienPhi(so(mienPhi[0]), so(mienPhi[1]));
        return new BaoCaoResponse.ChiPhi(hangHong.tien() + shipHoanVe.tien() + shipMienPhi.tien(),
                hangHong, shipHoanVe, shipMienPhi);
    }

    /** Kỳ ngay trước, dài bằng kỳ đang xem (ví dụ 30 ngày trước đó). */
    private BaoCaoResponse.Tien kyTruoc(LocalDate tu, long soNgay) {
        LocalDate truocDen = tu.minusDays(1);
        LocalDate truocTu = tu.minusDays(soNgay);
        LocalDateTime a = truocTu.atStartOfDay();
        LocalDateTime b = tu.atStartOfDay();
        long soDon = donHangRepository.demTrongKy(a, b).stream().mapToLong(d -> so(d[1])).sum();
        return tien(truocTu, truocDen, thanhToanRepository.tienNhan(a, b), tienHoan(a, b), soDon);
    }

    /** Mọi khoản hoàn trong kỳ, mỗi lần hoàn một dòng [lúc hoàn, số tiền, KenhBan, PhuongThuc]. */
    private List<Object[]> tienHoan(LocalDateTime tu, LocalDateTime den) {
        List<Object[]> hoan = new ArrayList<>(thanhToanRepository.tienHoanDoiTra(tu, den));
        hoan.addAll(thanhToanRepository.tienHoanKhac(tu, den));
        return hoan;
    }

    private static BaoCaoResponse.Tien tien(LocalDate tu, LocalDate den, List<Object[]> nhan, List<Object[]> hoan, long soDonDat) {
        long tienNhan = nhan.stream().mapToLong(d -> so(d[1])).sum();
        long tienHoan = hoan.stream().mapToLong(d -> so(d[1])).sum();
        long soDon = nhan.size();
        return new BaoCaoResponse.Tien(tu, den, tienNhan, tienHoan, tienNhan - tienHoan, soDon,
                soDon == 0 ? 0 : Math.round((double) tienNhan / soDon), soDonDat);
    }

    private static <E extends Enum<E>> List<BaoCaoResponse.Nhom> nhom(Map<E, long[]> m) {
        return m.entrySet().stream()
                .map(e -> new BaoCaoResponse.Nhom(e.getKey().name(), e.getValue()[2], e.getValue()[0], e.getValue()[1],
                        e.getValue()[0] - e.getValue()[1]))
                .sorted(Comparator.comparingLong(BaoCaoResponse.Nhom::doanhThu).reversed())
                .toList();
    }

    /**
     * Bán chạy = số chai giữ lại (đã giao − đã trả), cùng số thì doanh số thực tế cao hơn trước.
     * Doanh số niêm yết = số chai × giá bán lúc đặt; thực tế = sau khi chia tiền mã giảm giá của đơn cho từng dòng
     * theo tỉ lệ giá trị (cùng cách tính tiền hoàn hàng trả ở YeuCauDoiTra.giaTriHangTra). Cả hai đã trừ chai bị trả.
     */
    private List<BaoCaoResponse.SanPhamBanChay> sanPhamBanChay(LocalDateTime tu, LocalDateTime den) {
        Map<Long, long[]> sl = new HashMap<>(); // {bán, niêm yết bán, thực tế bán, trả, niêm yết trả, thực tế trả}
        cong(sl, mucDonHangRepository.banTheoSanPham(tu, den), 0);
        cong(sl, mucDonHangRepository.traTheoSanPham(tu, den), 3);
        List<Map.Entry<Long, long[]>> top = sl.entrySet().stream()
                .filter(e -> e.getValue()[0] - e.getValue()[3] > 0)
                .sorted(Comparator.<Map.Entry<Long, long[]>>comparingLong(e -> e.getValue()[0] - e.getValue()[3])
                        .thenComparingLong(e -> e.getValue()[2] - e.getValue()[5])
                        .reversed()
                        .thenComparing(Map.Entry::getKey))
                .limit(SO_SAN_PHAM_BAN_CHAY)
                .toList();
        Map<Long, SanPham> sanPham = new HashMap<>();
        sanPhamRepository.findAllById(top.stream().map(Map.Entry::getKey).toList())
                .forEach(sp -> sanPham.put(sp.getId(), sp));
        List<BaoCaoResponse.SanPhamBanChay> kq = new ArrayList<>();
        for (var e : top) {
            SanPham sp = sanPham.get(e.getKey());
            long[] o = e.getValue();
            kq.add(new BaoCaoResponse.SanPhamBanChay(e.getKey(),
                    sp == null ? "Sản phẩm đã xóa" : sp.getTen(),
                    sp == null ? null : sp.getSlug(),
                    sp == null || sp.getThuongHieu() == null ? null : sp.getThuongHieu().getTen(),
                    sp == null ? null : sp.anhChinh().map(HinhAnh::getUrl).orElse(null),
                    sp != null && sp.isDangBan(),
                    o[0], o[3], o[0] - o[3], o[1] - o[4], (o[1] - o[4]) - (o[2] - o[5]), o[2] - o[5]));
        }
        return kq;
    }

    /** Cộng các dòng [sanPhamId, số chai, đơn giá, tạm tính đơn, tiền giảm đơn] vào sl[tu..tu+2] = {chai, niêm yết, thực tế}. */
    private static void cong(Map<Long, long[]> sl, List<Object[]> dong, int tu) {
        for (Object[] d : dong) {
            long[] o = sl.computeIfAbsent((Long) d[0], k -> new long[6]);
            long chai = so(d[1]);
            long niemYet = Math.multiplyExact(chai, so(d[2]));
            long tamTinh = so(d[3]);
            long giam = so(d[4]);
            o[tu] += chai;
            o[tu + 1] += niemYet;
            o[tu + 2] += tamTinh <= 0 || giam <= 0 ? niemYet
                    : Math.floorDiv(Math.multiplyExact(niemYet, tamTinh - giam), tamTinh);
        }
    }

    private static long so(Object o) {
        return o == null ? 0 : ((Number) o).longValue();
    }
}
