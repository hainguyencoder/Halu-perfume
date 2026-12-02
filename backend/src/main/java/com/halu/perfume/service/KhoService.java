package com.halu.perfume.service;

import com.halu.perfume.dto.request.PhieuChietRequest;
import com.halu.perfume.dto.request.PhieuKhoRequest;
import com.halu.perfume.dto.request.PhieuNhapRequest;
import com.halu.perfume.dto.response.BienDongKhoResponse;
import com.halu.perfume.dto.response.ChietHangResponse;
import com.halu.perfume.dto.response.PhieuChietResponse;
import com.halu.perfume.dto.response.PhieuKhoResponse;
import com.halu.perfume.dto.response.PhieuNhapResponse;
import com.halu.perfume.dto.response.PhieuNhapTomTatResponse;
import com.halu.perfume.dto.response.TonKhoResponse;
import com.halu.perfume.dto.response.TongQuanKhoResponse;
import com.halu.perfume.dto.response.TrangResponse;
import com.halu.perfume.exception.NghiepVuException;
import com.halu.perfume.integration.storage.LuuTruAnh;
import com.halu.perfume.model.entity.BienDongKho;
import com.halu.perfume.model.entity.BienThe;
import com.halu.perfume.model.entity.NguoiDung;
import com.halu.perfume.model.entity.PhieuNhap;
import com.halu.perfume.model.enums.LoaiBienDong;
import com.halu.perfume.repository.BienDongKhoDieuKien;
import com.halu.perfume.repository.BienDongKhoRepository;
import com.halu.perfume.repository.BienTheDieuKien;
import com.halu.perfume.repository.BienTheRepository;
import com.halu.perfume.repository.NguoiDungRepository;
import com.halu.perfume.repository.PhieuNhapDieuKien;
import com.halu.perfume.repository.PhieuNhapRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Predicate;

/**
 * Quản lý tồn kho (UC21, sơ đồ S19 + hoạt động 2.5).
 * NV kho lập phiếu nhập kho theo chứng từ NCC, nhiều dòng (tonThuc tăng, S19c), và phiếu một biến thể:
 * hàng hỏng (tonThuc giảm), kiểm kê (tonThuc = số đếm được).
 * Mỗi lần số tồn đổi ghi 1 dòng BienDongKho. Luôn giữ tonThuc ≥ dangGiu: hàng đã giữ cho đơn không bị trừ mất.
 * Sau mỗi phiếu tính lại số bán được; ≤ ngưỡng (app.kho.nguong-canh-bao) thì cảnh báo sắp hết.
 * Giữ / nhả / xuất hàng cho đơn (lát 5, 6) và nhập hàng trả (lát 9) gọi các phương thức ở phần "đơn hàng, đổi trả".
 * Lát 13: phiếu chiết hàng (S19b) – mở chai nguồn, cộng ống chiết, các dòng lịch sử cùng maPhieu.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class KhoService {

    /** Người thực hiện ghi cho các thay đổi tự động (ví dụ tác vụ hủy đơn quá hạn). */
    public static final String HE_THONG = "Hệ thống";
    private static final int KICH_THUOC_TOI_DA = 100;
    private static final DateTimeFormatter NGAY_MA = DateTimeFormatter.ofPattern("yyMMdd");
    private static final String KY_TU_MA = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom NGAU_NHIEN = new SecureRandom();
    private static final DateTimeFormatter NGAY_HIEN_THI = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final BienTheRepository bienTheRepository;
    private final BienDongKhoRepository bienDongKhoRepository;
    private final NguoiDungRepository nguoiDungRepository;
    private final PhieuNhapRepository phieuNhapRepository;
    private final LuuTruAnh luuTruAnh;

    @PersistenceContext
    private EntityManager entityManager;

    @Value("${app.kho.nguong-canh-bao:5}")
    private int nguongCanhBao;

    // ----- Xem -----

    @Transactional(readOnly = true)
    public TrangResponse<TonKhoResponse> danhSach(String tuKhoa, BienTheDieuKien.TinhTrang tinhTrang,
                                                  BienTheDieuKien.SapXep sapXep, int trang, int kichThuoc) {
        var trangHoi = PageRequest.of(Math.max(0, trang), Math.clamp(kichThuoc, 1, KICH_THUOC_TOI_DA));
        var ketQua = bienTheRepository.findAll(BienTheDieuKien.theo(tuKhoa, tinhTrang, nguongCanhBao, sapXep), trangHoi);
        return TrangResponse.tu(ketQua, bt -> TonKhoResponse.tu(bt, nguongCanhBao));
    }

    @Transactional(readOnly = true)
    public TonKhoResponse mot(Long bienTheId) {
        BienThe bt = bienTheRepository.findById(bienTheId)
                .orElseThrow(() -> NghiepVuException.khongTimThay("Không tìm thấy biến thể"));
        return TonKhoResponse.tu(bt, nguongCanhBao);
    }

    @Transactional(readOnly = true)
    public TongQuanKhoResponse tongQuan() {
        return new TongQuanKhoResponse(nguongCanhBao,
                dem(BienTheDieuKien.TinhTrang.DANG_BAN),
                dem(BienTheDieuKien.TinhTrang.SAP_HET),
                dem(BienTheDieuKien.TinhTrang.HET_HANG));
    }

    @Transactional(readOnly = true)
    public TrangResponse<BienDongKhoResponse> lichSu(Long bienTheId, LoaiBienDong loai, String maPhieu, LocalDate tuNgay,
                                                     LocalDate denNgay, int trang, int kichThuoc) {
        if (tuNgay != null && denNgay != null && tuNgay.isAfter(denNgay)) {
            throw NghiepVuException.khongHopLe("denNgay", "Ngày kết thúc phải từ ngày bắt đầu trở đi");
        }
        var trangHoi = PageRequest.of(Math.max(0, trang), Math.clamp(kichThuoc, 1, KICH_THUOC_TOI_DA),
                Sort.by(Sort.Order.desc("thoiGian"), Sort.Order.desc("id")));
        var ketQua = bienDongKhoRepository.findAll(BienDongKhoDieuKien.theo(bienTheId, loai, maPhieu, tuNgay, denNgay), trangHoi);
        return TrangResponse.tu(ketQua, BienDongKhoResponse::tu);
    }

    // ----- Lập phiếu (sơ đồ hoạt động 2.5) -----

    /** anh: ảnh chai hỏng, chỉ dùng cho phiếu HANG_HONG, có thể null. */
    @Transactional
    public PhieuKhoResponse lapPhieu(PhieuKhoRequest req, MultipartFile anh, Long nguoiId) {
        String nguoi = tenNguoi(nguoiId);
        BienThe bt = khoaBienThe(req.bienTheId());
        boolean coAnh = anh != null && !anh.isEmpty();
        if (coAnh && req.loai() != PhieuKhoRequest.LoaiPhieu.HANG_HONG) {
            throw NghiepVuException.khongHopLe("anh", "Chỉ phiếu hàng hỏng mới đính kèm ảnh");
        }
        int sl = req.soLuong();
        String lyDo = rongThanhNull(req.lyDo());

        BienDongKho bienDong;
        String thongBao;
        switch (req.loai()) {
            case HANG_HONG -> {
                kiemHangHong(bt, sl, lyDo);
                String urlAnh = coAnh ? luuTruAnh.luu(anh, "kho", "anh") : null;
                bt.ghiHong(sl);
                bienDong = ghi(bt, LoaiBienDong.HONG, -sl, lyDo, urlAnh, nguoi);
                thongBao = "Đã ghi " + sl + " chai " + bt.getSku() + " bị hỏng, tồn thật: " + bt.getTonThuc();
            }
            case KIEM_KE -> {
                int heThong = bt.getTonThuc();
                if (sl == heThong) {
                    // Không lệch: không ghi lịch sử, chỉ tính lại số bán được
                    bienDong = null;
                    thongBao = "Số đếm khớp với hệ thống (" + heThong + " chai), không cần điều chỉnh";
                } else {
                    kiemKiemKe(bt, sl, lyDo);
                    int lech = bt.dieuChinh(sl);
                    String ghiChu = "Hệ thống " + heThong + ", đếm được " + sl + ". Lý do: " + lyDo;
                    bienDong = ghi(bt, LoaiBienDong.DIEU_CHINH, lech, ghiChu, null, nguoi);
                    thongBao = "Đã điều chỉnh " + bt.getSku() + " từ " + heThong + " thành " + sl + " chai ("
                            + (lech > 0 ? "+" : "") + lech + ")";
                }
            }
            default -> throw NghiepVuException.khongHopLe("loai", "Loại phiếu không hợp lệ");
        }

        if (bienDong != null) {
            log.info("{} lập phiếu {} cho biến thể #{} {}: {} → tồn {}", nguoi, req.loai(), bt.getId(), bt.getSku(),
                    bienDong.getSoLuong(), bt.getTonThuc());
        }
        return new PhieuKhoResponse(thongBao, bienDong == null ? null : BienDongKhoResponse.tu(bienDong),
                TonKhoResponse.tu(bt, nguongCanhBao), canhBao(bt));
    }

    // ----- Phiếu nhập kho theo chứng từ NCC (S19c) -----

    @Transactional(readOnly = true)
    public TrangResponse<PhieuNhapTomTatResponse> danhSachPhieuNhap(String tuKhoa, LocalDate tuNgay, LocalDate denNgay,
                                                                    int trang, int kichThuoc) {
        if (tuNgay != null && denNgay != null && tuNgay.isAfter(denNgay)) {
            throw NghiepVuException.khongHopLe("denNgay", "Ngày kết thúc phải từ ngày bắt đầu trở đi");
        }
        var trangHoi = PageRequest.of(Math.max(0, trang), Math.clamp(kichThuoc, 1, KICH_THUOC_TOI_DA),
                Sort.by(Sort.Order.desc("thoiGian"), Sort.Order.desc("id")));
        return TrangResponse.tu(phieuNhapRepository.findAll(PhieuNhapDieuKien.theo(tuKhoa, tuNgay, denNgay), trangHoi),
                PhieuNhapTomTatResponse::tu);
    }

    @Transactional(readOnly = true)
    public PhieuNhapResponse phieuNhap(String maPhieu) {
        PhieuNhap p = phieuNhapRepository.findByMaPhieu(maPhieu.trim().toUpperCase(Locale.ROOT))
                .orElseThrow(() -> NghiepVuException.khongTimThay("Không tìm thấy phiếu nhập " + maPhieu));
        return PhieuNhapResponse.tu(p, bienDongKhoRepository.findByPhieuNhapIdOrderByIdAsc(p.getId()));
    }

    /** Tên nhà cung cấp đã dùng (gần đây trước) để gợi ý khi gõ; không có danh mục NCC riêng. */
    @Transactional(readOnly = true)
    public List<String> tenNhaCungCap() {
        return phieuNhapRepository.tenNhaCungCap(PageRequest.of(0, 50));
    }

    /**
     * Lập phiếu nhập trong 1 giao dịch: kiểm tra đầu phiếu và từng dòng (lỗi nào cũng không lưu gì),
     * khóa các biến thể theo id tăng dần (tránh kẹt khóa), cộng tonThuc, ghi PhieuNhap + mỗi dòng 1 BienDongKho NHAP.
     */
    @Transactional
    public PhieuNhapResponse lapPhieuNhap(PhieuNhapRequest req, Long nguoiId) {
        String nguoi = tenNguoi(nguoiId);
        String ncc = chuan(req.nhaCungCap());
        String soChungTu = chuan(req.soChungTu());
        String ghiChuPhieu = rongThanhNull(req.ghiChu());
        List<PhieuNhapRequest.MucNhap> muc = req.muc();

        Map<String, String> loi = new LinkedHashMap<>();
        if (soChungTu == null && ghiChuPhieu == null) {
            loi.put("ghiChu", "Hàng không có chứng từ: vui lòng ghi nguồn hàng vào ghi chú");
        }
        if (req.ngayChungTu() != null && soChungTu == null) {
            loi.put("soChungTu", "Có ngày chứng từ thì nhập cả số chứng từ");
        }
        if (soChungTu != null) {
            phieuNhapRepository.findFirstByNhaCungCapAndSoChungTu(ncc, soChungTu).ifPresent(cu ->
                    loi.put("soChungTu", "Chứng từ " + cu.getSoChungTu() + " của " + cu.getNhaCungCap()
                            + " đã nhập ở phiếu " + cu.getMaPhieu()));
        }
        Set<Long> daGap = new HashSet<>();
        for (int i = 0; i < muc.size(); i++) {
            if (!daGap.add(muc.get(i).bienTheId())) {
                loi.put("muc[" + i + "].bienTheId", "Biến thể bị trùng với dòng khác, hãy cộng vào một dòng");
            }
        }
        Map<Long, BienThe> coSan = new HashMap<>();
        bienTheRepository.findAllById(daGap).forEach(bt -> coSan.put(bt.getId(), bt));
        kiemDong(muc, loi, id -> !coSan.containsKey(id), "Biến thể không tồn tại (có thể đã bị xóa)");
        kiemDong(muc, loi, id -> coSan.containsKey(id) && coSan.get(id).laHangChiet(),
                "Hàng chiết do cửa hàng tự chiết, hãy dùng phiếu chiết thay vì nhập kho");
        if (!loi.isEmpty()) {
            throw NghiepVuException.nhieuLoi(loi);
        }

        Map<Long, BienThe> daKhoa = new HashMap<>();
        for (Long id : new TreeSet<>(daGap)) {
            daKhoa.put(id, khoaBienThe(id));
        }
        int tong = muc.stream().mapToInt(PhieuNhapRequest.MucNhap::soLuong).sum();
        PhieuNhap phieu = phieuNhapRepository.save(new PhieuNhap(taoMaPhieu("PN", phieuNhapRepository::existsByMaPhieu),
                ncc, soChungTu, req.ngayChungTu(), ghiChuPhieu, muc.size(), tong, nguoi));

        String chungTu = soChungTu == null ? "không có chứng từ"
                : "chứng từ " + soChungTu + (req.ngayChungTu() == null ? "" : " ngày " + req.ngayChungTu().format(NGAY_HIEN_THI));
        String ghiChuDong = ghep("Phiếu nhập " + phieu.getMaPhieu() + " – " + ncc + ", " + chungTu, ghiChuPhieu);
        List<BienDongKho> dong = new ArrayList<>();
        for (PhieuNhapRequest.MucNhap m : muc) {
            BienThe bt = daKhoa.get(m.bienTheId());
            bt.nhapKho(m.soLuong());
            dong.add(bienDongKhoRepository.save(new BienDongKho(bt, m.soLuong(), phieu, ghiChuDong, nguoi)));
        }
        log.info("{} lập phiếu nhập {}: {} dòng, {} chai, NCC {}, chứng từ {}", nguoi, phieu.getMaPhieu(), muc.size(),
                tong, ncc, soChungTu);
        return PhieuNhapResponse.tu(phieu, dong);
    }

    /** Ghi lỗi vào ô muc[i].bienTheId cho các dòng thỏa điều kiện (nếu ô đó chưa có lỗi). */
    private static void kiemDong(List<PhieuNhapRequest.MucNhap> muc, Map<String, String> loi, Predicate<Long> sai,
                                 String thongBao) {
        for (int i = 0; i < muc.size(); i++) {
            if (sai.test(muc.get(i).bienTheId())) {
                loi.putIfAbsent("muc[" + i + "].bienTheId", thongBao);
            }
        }
    }

    /** Bỏ khoảng trắng thừa ("Cty  ABC " → "Cty ABC") để so trùng chứng từ chính xác; rỗng → null. */
    private static String chuan(String s) {
        String g = rongThanhNull(s);
        return g == null ? null : g.replaceAll("\\s+", " ");
    }

    // ----- Phiếu chiết hàng (lát 13, S19b) -----

    /** Các chai nguồn đang có hàng chiết gắn vào (R26), để chọn khi lập phiếu chiết. */
    @Transactional(readOnly = true)
    public List<TonKhoResponse> chaiNguon() {
        return bienTheRepository.chaiNguon().stream().map(bt -> TonKhoResponse.tu(bt, nguongCanhBao)).toList();
    }

    /** Chai nguồn + các cỡ chiết gắn với nó + số ống gợi ý mỗi chai. */
    @Transactional(readOnly = true)
    public ChietHangResponse chiet(Long bienTheNguonId) {
        BienThe nguon = bienTheRepository.findById(bienTheNguonId)
                .orElseThrow(() -> NghiepVuException.khongTimThay("Không tìm thấy chai nguồn"));
        List<ChietHangResponse.CoChiet> co = bienTheRepository.findByBienTheNguonIdOrderByDungTichMlAscIdAsc(bienTheNguonId)
                .stream()
                .map(bt -> new ChietHangResponse.CoChiet(TonKhoResponse.tu(bt, nguongCanhBao),
                        soOngGoiY(nguon.getDungTichMl(), bt.getDungTichMl())))
                .toList();
        return new ChietHangResponse(TonKhoResponse.tu(nguon, nguongCanhBao), co);
    }

    /** (dung tích nguồn ÷ dung tích chiết) − 1 ống mỗi chai, chừa hao hụt; ít nhất 1. */
    static int soOngGoiY(int mlNguon, int mlChiet) {
        return Math.max(1, mlNguon / mlChiet - 1);
    }

    /**
     * Lập phiếu chiết trong 1 giao dịch: khóa chai nguồn + các cỡ chiết theo id tăng dần (tránh kẹt khóa),
     * kiểm tra rồi chai nguồn tonThuc − soChai (XUAT_CHIET), mỗi cỡ chiết tonThuc + soOng (NHAP_CHIET), cùng maPhieu.
     */
    @Transactional
    public PhieuChietResponse lapPhieuChiet(PhieuChietRequest req, Long nguoiId) {
        String nguoi = tenNguoi(nguoiId);
        List<PhieuChietRequest.MucChiet> muc = req.muc();

        Map<String, String> loi = new LinkedHashMap<>();
        Set<Long> daGap = new HashSet<>();
        for (int i = 0; i < muc.size(); i++) {
            if (!daGap.add(muc.get(i).bienTheId())) {
                loi.put("muc[" + i + "].bienTheId", "Cỡ chiết bị trùng với dòng khác");
            }
        }
        if (daGap.contains(req.bienTheNguonId())) {
            loi.put("muc", "Chai nguồn không thể đồng thời là cỡ chiết");
        }
        if (!loi.isEmpty()) {
            throw NghiepVuException.nhieuLoi(loi);
        }

        TreeSet<Long> canKhoa = new TreeSet<>(daGap);
        canKhoa.add(req.bienTheNguonId());
        Map<Long, BienThe> daKhoa = new HashMap<>();
        for (Long id : canKhoa) {
            daKhoa.put(id, khoaBienThe(id));
        }
        BienThe nguon = daKhoa.get(req.bienTheNguonId());
        int soChai = req.soChai();

        if (nguon.laHangChiet()) {
            loi.put("bienTheNguonId", "Biến thể này là hàng chiết, không dùng làm chai nguồn được");
        } else if (soChai > nguon.conLai()) {
            loi.put("soChai", "Chỉ mở được tối đa " + nguon.conLai() + " chai " + nguon.getSku() + " (tồn thật "
                    + nguon.getTonThuc() + ", đang giữ cho đơn " + nguon.getDangGiu() + ")");
        }
        long tongOng = 0;
        long tongMl = 0;
        for (int i = 0; i < muc.size(); i++) {
            BienThe bt = daKhoa.get(muc.get(i).bienTheId());
            BienThe nguonCuaBt = bt.getBienTheNguon();
            if (nguonCuaBt == null || !nguonCuaBt.getId().equals(nguon.getId())) {
                loi.put("muc[" + i + "].bienTheId", bt.getSku() + " không phải cỡ chiết của chai " + nguon.getSku());
                continue;
            }
            int soOng = muc.get(i).soOng();
            tongOng += soOng;
            tongMl += (long) soOng * bt.getDungTichMl();
        }
        long mlMo = (long) soChai * nguon.getDungTichMl();
        if (tongOng < 1) {
            loi.putIfAbsent("muc", "Phiếu chiết phải làm ra ít nhất 1 ống");
        } else if (tongMl > mlMo) {
            loi.putIfAbsent("muc", "Tổng " + tongMl + " ml chiết vượt " + mlMo + " ml của " + soChai + " chai "
                    + nguon.getDungTichMl() + " ml");
        }
        if (!loi.isEmpty()) {
            throw NghiepVuException.nhieuLoi(loi);
        }

        String maPhieu = taoMaPhieu("CH", bienDongKhoRepository::existsByMaPhieu);
        List<String> phanChiet = new ArrayList<>();
        for (PhieuChietRequest.MucChiet m : muc) {
            if (m.soOng() > 0) {
                phanChiet.add("+" + m.soOng() + " × " + daKhoa.get(m.bienTheId()).getDungTichMl() + " ml");
            }
        }
        String tomTat = "Phiếu chiết " + maPhieu + ": −" + soChai + " × " + nguon.getDungTichMl() + " ml "
                + nguon.getSku() + " → " + String.join(", ", phanChiet);
        String ghiChu = ghep(tomTat, nhan("Ghi chú", req.ghiChu()));

        List<BienDongKhoResponse> bienDong = new ArrayList<>();
        nguon.xuatChiet(soChai);
        bienDong.add(BienDongKhoResponse.tu(ghiPhieuChiet(nguon, LoaiBienDong.XUAT_CHIET, -soChai, maPhieu, ghiChu, nguoi)));
        List<TonKhoResponse> hangChiet = new ArrayList<>();
        List<String> canhBao = new ArrayList<>();
        String cbNguon = canhBao(nguon);
        if (cbNguon != null) {
            canhBao.add(cbNguon);
        }
        for (PhieuChietRequest.MucChiet m : muc) {
            BienThe bt = daKhoa.get(m.bienTheId());
            if (m.soOng() > 0) {
                bt.nhapKho(m.soOng());
                bienDong.add(BienDongKhoResponse.tu(ghiPhieuChiet(bt, LoaiBienDong.NHAP_CHIET, m.soOng(), maPhieu, ghiChu, nguoi)));
            }
            hangChiet.add(TonKhoResponse.tu(bt, nguongCanhBao));
            String cb = canhBao(bt);
            if (cb != null) {
                canhBao.add(cb);
            }
        }
        log.info("{} lập phiếu chiết {}: {} chai #{} {} → {} ống ({} ml)", nguoi, maPhieu, soChai, nguon.getId(),
                nguon.getSku(), tongOng, tongMl);
        return new PhieuChietResponse("Đã lập phiếu chiết " + maPhieu + ": mở " + soChai + " chai " + nguon.getSku()
                + ", làm ra " + tongOng + " ống", maPhieu, bienDong, TonKhoResponse.tu(nguon, nguongCanhBao),
                hangChiet, canhBao);
    }

    /** Tiền tố (CH phiếu chiết, PN phiếu nhập) + yyMMdd + 4 ký tự (bỏ O/0/I/1) giống mã đơn, ví dụ PN261117K7QD. */
    private static String taoMaPhieu(String tienTo, Predicate<String> daDung) {
        String ngay = LocalDate.now().format(NGAY_MA);
        for (int lan = 0; lan < 10; lan++) {
            StringBuilder ma = new StringBuilder(tienTo).append(ngay);
            for (int i = 0; i < 4; i++) {
                ma.append(KY_TU_MA.charAt(NGAU_NHIEN.nextInt(KY_TU_MA.length())));
            }
            if (!daDung.test(ma.toString())) {
                return ma.toString();
            }
        }
        throw new IllegalStateException("Không tạo được mã phiếu " + tienTo + " không trùng");
    }

    private static void kiemHangHong(BienThe bt, int sl, String lyDo) {
        Map<String, String> loi = new LinkedHashMap<>();
        if (sl <= 0) {
            loi.put("soLuong", "Số chai hỏng phải lớn hơn 0");
        } else if (sl > bt.conLai()) {
            loi.put("soLuong", "Chỉ trừ được tối đa " + bt.conLai() + " chai (tồn thật " + bt.getTonThuc()
                    + ", đang giữ cho đơn " + bt.getDangGiu() + "). Chai hỏng thuộc đơn đang giữ thì xử lý đơn trước.");
        }
        if (lyDo == null) {
            loi.put("lyDo", "Vui lòng nhập lý do hỏng");
        }
        if (!loi.isEmpty()) {
            throw NghiepVuException.nhieuLoi(loi);
        }
    }

    private static void kiemKiemKe(BienThe bt, int soThucTe, String lyDo) {
        Map<String, String> loi = new LinkedHashMap<>();
        if (soThucTe < bt.getDangGiu()) {
            loi.put("soLuong", "Số đếm được nhỏ hơn số đang giữ cho đơn (" + bt.getDangGiu()
                    + " chai). Hãy đếm lại, hoặc xử lý các đơn đang giữ trước.");
        }
        if (lyDo == null) {
            loi.put("lyDo", "Số đếm lệch với hệ thống (" + bt.getTonThuc() + " chai), vui lòng nhập lý do lệch");
        }
        if (!loi.isEmpty()) {
            throw NghiepVuException.nhieuLoi(loi);
        }
    }

    /** Cảnh báo khi biến thể đang bán và số bán được ≤ ngưỡng; null nếu không cần. */
    private String canhBao(BienThe bt) {
        if (!bt.isDangBan() || !bt.getSanPham().isDangBan() || bt.conLai() > nguongCanhBao) {
            return null;
        }
        if (bt.conLai() == 0) {
            return "Hết hàng: " + bt.getSku() + " đang hiện \"Hết hàng\" trên trang bán";
        }
        return "Sắp hết hàng: " + bt.getSku() + " chỉ còn " + bt.conLai() + " chai bán được (ngưỡng cảnh báo "
                + nguongCanhBao + ")";
    }

    // ----- Dùng cho đơn hàng, đổi trả (lát 5, 6, 9); gọi trong @Transactional của service gọi tới -----

    /**
     * Lấy biến thể và khóa dòng tới hết giao dịch; mọi thay đổi số tồn phải đi qua đây.
     * Biến thể có thể đã được đọc trước đó trong cùng giao dịch (ví dụ qua giỏ hàng, đơn hàng): khi đó Hibernate
     * trả lại bản cũ trong bộ nhớ dù câu khóa đã chạy, nên phải refresh để đọc lại số tồn sau khi đã khóa.
     * Câu refresh chỉ thấy số mới nhất nhờ mức cô lập READ COMMITTED (spring.datasource.hikari.transaction-isolation);
     * để REPEATABLE READ mặc định của MySQL thì giao dịch sau vẫn thấy số cũ → bán vượt tồn khi đặt cùng lúc (lỗi L-01).
     * Gọi trước khi sửa biến thể (refresh bỏ các thay đổi chưa ghi).
     */
    public BienThe khoaBienThe(Long bienTheId) {
        BienThe bt = bienTheRepository.khoaDeCapNhatKho(bienTheId)
                .orElseThrow(() -> NghiepVuException.khongTimThay("Không tìm thấy biến thể"));
        entityManager.refresh(bt, LockModeType.PESSIMISTIC_WRITE);
        return bt;
    }

    /** Giữ hàng cho đơn. false = không đủ hàng bán được, không ghi gì. */
    public boolean giuHang(BienThe bt, int sl, String ghiChu, String nguoi) {
        if (!bt.giuHang(sl)) {
            return false;
        }
        ghi(bt, LoaiBienDong.GIU_HANG, sl, ghiChu, null, nguoi);
        return true;
    }

    /** Nhả hàng đang giữ (đơn hủy / quá hạn). */
    public void nhaHang(BienThe bt, int sl, String ghiChu, String nguoi) {
        bt.nhaHang(sl);
        ghi(bt, LoaiBienDong.NHA_GIU, -sl, ghiChu, null, nguoi);
    }

    /** Bàn giao shipper: trừ kho phần đang giữ. */
    public void xuatKho(BienThe bt, int sl, String ghiChu, String nguoi) {
        bt.xuatKho(sl);
        ghi(bt, LoaiBienDong.BAN, -sl, ghiChu, null, nguoi);
    }

    /** Hàng khách trả về còn nguyên vẹn: nhập lại kho. */
    public void nhapTra(BienThe bt, int sl, String ghiChu, String nguoi) {
        bt.nhapKho(sl);
        ghi(bt, LoaiBienDong.NHAP_TRA, sl, ghiChu, null, nguoi);
    }

    /**
     * Lát 9 – chai khách trả về bị hỏng (hoạt động 2.3): ghi nhận hàng đã về (NHAP_TRA) rồi ghi hỏng ngay (HONG),
     * nên tồn bán được không đổi nhưng lịch sử kho vẫn thấy chai đã quay về và bị loại. anh: ảnh khách gửi (có thể null).
     */
    public void nhapTraHong(BienThe bt, int sl, String ghiChu, String anh, String nguoi) {
        bt.nhapKho(sl);
        ghi(bt, LoaiBienDong.NHAP_TRA, sl, ghiChu, null, nguoi);
        bt.ghiHong(sl);
        ghi(bt, LoaiBienDong.HONG, -sl, ghiChu, anh, nguoi);
    }

    /**
     * Lát 9 nâng cấp 2026-11-24 – sửa kết quả kiểm tra hàng trả: chai đã nhập lại kho là nguyên vẹn nhưng thật ra hỏng
     * → ghi HONG, trừ khỏi tồn. Chỉ trừ được phần chưa giữ cho đơn (bt.conLai()); người gọi kiểm trước để báo lỗi rõ.
     * Chiều ngược lại (báo hỏng nhầm, thật ra nguyên vẹn) dùng nhapTra.
     */
    public void ghiHongHangTra(BienThe bt, int sl, String ghiChu, String anh, String nguoi) {
        bt.ghiHong(sl);
        ghi(bt, LoaiBienDong.HONG, -sl, ghiChu, anh, nguoi);
    }

    // ----- Phụ trợ -----

    private BienDongKho ghi(BienThe bt, LoaiBienDong loai, int soLuong, String ghiChu, String anh, String nguoi) {
        return bienDongKhoRepository.save(new BienDongKho(bt, loai, soLuong, ghiChu, anh, nguoi));
    }

    private BienDongKho ghiPhieuChiet(BienThe bt, LoaiBienDong loai, int soLuong, String maPhieu, String ghiChu,
                                      String nguoi) {
        return bienDongKhoRepository.save(new BienDongKho(bt, loai, soLuong, maPhieu, ghiChu, null, nguoi));
    }

    private long dem(BienTheDieuKien.TinhTrang tinhTrang) {
        return bienTheRepository.count(BienTheDieuKien.theo(null, tinhTrang, nguongCanhBao, null));
    }

    /** "Họ tên (email)" để lịch sử vẫn đọc được dù sau này tài khoản đổi tên. */
    private String tenNguoi(Long nguoiId) {
        NguoiDung nd = nguoiDungRepository.findById(nguoiId)
                .orElseThrow(() -> NghiepVuException.khongTimThay("Không tìm thấy tài khoản"));
        return nd.getHoTen() + " (" + nd.getEmail() + ")";
    }

    private static String nhan(String nhan, String giaTri) {
        String g = rongThanhNull(giaTri);
        return g == null ? null : nhan + ": " + g;
    }

    private static String ghep(String... phan) {
        List<String> co = new ArrayList<>();
        for (String p : phan) {
            if (p != null) {
                co.add(p);
            }
        }
        return co.isEmpty() ? null : String.join(" · ", co);
    }

    private static String rongThanhNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }
}
