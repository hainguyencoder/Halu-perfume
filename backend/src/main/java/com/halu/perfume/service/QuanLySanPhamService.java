package com.halu.perfume.service;

import com.halu.perfume.dto.request.BienTheRequest;
import com.halu.perfume.dto.request.HoSoMuiHuongRequest;
import com.halu.perfume.dto.request.MuiHuongChinhRequest;
import com.halu.perfume.dto.request.SanPhamRequest;
import com.halu.perfume.dto.response.MuiHuongGoiYResponse;
import com.halu.perfume.dto.response.SanPhamChiTietResponse;
import com.halu.perfume.dto.response.XoaSanPhamResponse;
import com.halu.perfume.exception.NghiepVuException;
import com.halu.perfume.integration.storage.LuuTruAnh;
import com.halu.perfume.model.entity.BienThe;
import com.halu.perfume.model.entity.DanhMuc;
import com.halu.perfume.model.entity.HinhAnh;
import com.halu.perfume.model.entity.HoSoMuiHuong;
import com.halu.perfume.model.entity.MuiHuongChinh;
import com.halu.perfume.model.entity.SanPham;
import com.halu.perfume.model.entity.ThuongHieu;
import com.halu.perfume.repository.BienDongKhoRepository;
import com.halu.perfume.repository.BienTheRepository;
import com.halu.perfume.repository.DanhMucRepository;
import com.halu.perfume.repository.MucDonHangRepository;
import com.halu.perfume.repository.SanPhamRepository;
import com.halu.perfume.repository.ThuongHieuRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Chủ cửa hàng quản lý sản phẩm, biến thể, ảnh (UC12, sơ đồ S12 + sơ đồ hoạt động 2.4).
 * Kiểm tra trước khi lưu: đủ ô bắt buộc, slug và SKU không trùng, giá > 0, có ít nhất 1 biến thể, 1–4 link ảnh.
 * Biến thể mới có tồn kho = 0; số lượng nhập ở chức năng Tồn kho (lát 3).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class QuanLySanPhamService {

    private static final long KHONG_CO_ID = 0L;
    /** Độ dài tối đa của SKU (cột bien_the.sku). */
    private static final int SKU_TOI_DA = 250;
    /** Slug trùng với đường dẫn cố định của API /api/san-pham/... */
    private static final Set<String> SLUG_DANH_RIENG = Set.of("nhom-huong");

    private final SanPhamRepository sanPhamRepository;
    private final BienTheRepository bienTheRepository;
    private final BienDongKhoRepository bienDongKhoRepository;
    private final MucDonHangRepository mucDonHangRepository;
    private final DanhMucRepository danhMucRepository;
    private final ThuongHieuRepository thuongHieuRepository;
    private final LuuTruAnh luuTruAnh;

    /** (UI-3 nâng cấp 2026-11-25) Danh mục mùi hương chính tự gom từ các sản phẩm đã lưu, cho form chọn nhanh. */
    @Transactional(readOnly = true)
    public List<MuiHuongGoiYResponse> danhMucMuiHuong() {
        return sanPhamRepository.demMuiHuongChinh().stream()
                .map(d -> new MuiHuongGoiYResponse((String) d[0], ((Number) d[1]).longValue()))
                .toList();
    }

    @Transactional(readOnly = true)
    public SanPhamChiTietResponse chiTiet(Long id) {
        return SanPhamChiTietResponse.quanTri(tim(id));
    }

    @Transactional
    public SanPhamChiTietResponse tao(SanPhamRequest req, Long nguoiSua) {
        DuLieuHopLe d = kiemTra(req, null);
        SanPham sp = new SanPham(d.ten, d.slug, rongThanhNull(req.moTa()), req.nongDo(), req.gioiTinh(),
                rongThanhNull(req.nhomHuong()), d.dangBan, d.danhMuc, d.thuongHieu);
        datThapHuong(sp, req);
        datHoSoMuiHuong(sp, req);
        sp.datDanhSachAnh(d.hinhAnh);
        for (int i = 0; i < req.bienThe().size(); i++) {
            sp.themBienThe(bienTheMoi(req.bienThe().get(i), d.sku.get(i)));
        }
        sanPhamRepository.save(sp);
        datNguon(sp, req, d.sku);
        log.info("Người dùng #{} thêm sản phẩm #{} {}", nguoiSua, sp.getId(), sp.getTen());
        return SanPhamChiTietResponse.quanTri(sp);
    }

    @Transactional
    public SanPhamChiTietResponse sua(Long id, SanPhamRequest req, Long nguoiSua) {
        SanPham sp = tim(id);
        DuLieuHopLe d = kiemTra(req, sp);
        sp.capNhatThongTin(d.ten, d.slug, rongThanhNull(req.moTa()), req.nongDo(), req.gioiTinh(),
                rongThanhNull(req.nhomHuong()), d.dangBan, d.danhMuc, d.thuongHieu);
        datThapHuong(sp, req);
        datHoSoMuiHuong(sp, req);
        // Ảnh kiểu cũ (file trong /uploads) bị bỏ thì xóa file; link web thì bỏ qua
        luuTruAnh.xoaSauKhiLuu(sp.datDanhSachAnh(d.hinhAnh));

        // Xóa biến thể bị bỏ trước (ghi xuống CSDL ngay) để SKU của chúng dùng lại được cho biến thể mới
        if (!d.bienTheBoDi.isEmpty()) {
            boLienKetChiet(d.bienTheBoDi);
            d.bienTheBoDi.forEach(sp::xoaBienThe);
            sanPhamRepository.flush();
        }
        Map<Long, BienThe> theoId = new HashMap<>();
        sp.getDanhSachBienThe().forEach(bt -> theoId.put(bt.getId(), bt));
        for (int i = 0; i < req.bienThe().size(); i++) {
            BienTheRequest b = req.bienThe().get(i);
            if (b.id() == null) {
                sp.themBienThe(bienTheMoi(b, d.sku.get(i)));
            } else {
                theoId.get(b.id()).capNhat(d.sku.get(i), b.dungTichMl(), b.gia(), giaKhuyenMai(b), dangBan(b));
            }
        }
        sanPhamRepository.flush();
        datNguon(sp, req, d.sku);
        sanPhamRepository.flush();
        log.info("Người dùng #{} sửa sản phẩm #{} (xóa {} biến thể)", nguoiSua, id, d.bienTheBoDi.size());
        return SanPhamChiTietResponse.quanTri(sp);
    }

    /** Ẩn / hiện trên trang bán. */
    @Transactional
    public SanPhamChiTietResponse doiTrangThai(Long id, boolean dangBan, Long nguoiSua) {
        SanPham sp = tim(id);
        if (dangBan) {
            if (!sp.coBienTheDangBan()) {
                throw NghiepVuException.khongHopLe("dangBan",
                        "Sản phẩm chưa có biến thể nào đang bán, hãy bật bán ít nhất 1 biến thể trước");
            }
            sp.hien();
        } else {
            sp.an();
        }
        log.info("Người dùng #{} {} sản phẩm #{}", nguoiSua, dangBan ? "hiện" : "ẩn", id);
        return SanPhamChiTietResponse.quanTri(sp);
    }

    /**
     * Sơ đồ 2.4: sản phẩm đã có trong đơn hàng thì chỉ ẩn, giữ dữ liệu cho đơn cũ và báo cáo;
     * chưa có thì xóa cùng biến thể và ảnh. Còn hàng hoặc đã có lịch sử kho cũng chỉ ẩn (lịch sử kho không xóa).
     */
    @Transactional
    public XoaSanPhamResponse xoa(Long id, Long nguoiSua) {
        SanPham sp = tim(id);
        if (sp.getDanhSachBienThe().stream().anyMatch(this::khongXoaDuoc)) {
            sp.an();
            log.info("Người dùng #{} bấm xóa sản phẩm #{}: đã có đơn / có dữ liệu kho nên chỉ ẩn", nguoiSua, id);
            return new XoaSanPhamResponse(false,
                    "Sản phẩm đã có đơn hàng hoặc đã nhập kho nên chỉ được ẩn khỏi trang bán, dữ liệu vẫn được giữ lại.");
        }
        List<String> anh = sp.getDanhSachHinhAnh().stream().map(HinhAnh::getUrl).toList();
        boLienKetChiet(sp.getDanhSachBienThe());
        sanPhamRepository.delete(sp);
        luuTruAnh.xoaSauKhiLuu(anh);
        log.info("Người dùng #{} xóa sản phẩm #{} {}", nguoiSua, id, sp.getTen());
        return new XoaSanPhamResponse(true, "Đã xóa sản phẩm");
    }

    // ----- Kiểm tra dữ liệu -----

    private record DuLieuHopLe(String ten, String slug, DanhMuc danhMuc, ThuongHieu thuongHieu,
                               boolean dangBan, List<BienThe> bienTheBoDi, List<String> hinhAnh,
                               List<String> sku) {
    }

    /** Gom mọi lỗi để báo ngay tại từng ô (key giống lỗi @Valid, ví dụ "bienThe[1].sku"). */
    private DuLieuHopLe kiemTra(SanPhamRequest req, SanPham hienTai) {
        Long id = hienTai == null ? KHONG_CO_ID : hienTai.getId();
        Map<String, String> loi = new LinkedHashMap<>();
        String ten = ChuanHoaChu.ten(req.ten());
        if (ten.isEmpty()) {
            throw NghiepVuException.khongHopLe("ten", "Vui lòng nhập tên sản phẩm");
        }

        // Slug: bỏ trống thì tự tạo từ tên (tự thêm -2, -3 nếu trùng); tự nhập mà trùng thì báo lỗi
        boolean tuTao = req.slug() == null || req.slug().isBlank();
        String slug = TaoSlug.tu(tuTao ? ten : req.slug(), 220);
        if (slug.isEmpty()) {
            loi.put(tuTao ? "ten" : "slug", "Slug phải có ít nhất 1 chữ cái hoặc chữ số không dấu");
        } else if (tuTao) {
            slug = TaoSlug.khongTrung(slug, s -> SLUG_DANH_RIENG.contains(s) || sanPhamRepository.existsBySlugAndIdNot(s, id));
        } else if (SLUG_DANH_RIENG.contains(slug)) {
            loi.put("slug", "Slug này hệ thống đã dùng, hãy chọn slug khác");
        } else if (sanPhamRepository.existsBySlugAndIdNot(slug, id)) {
            loi.put("slug", "Slug đã được dùng cho sản phẩm khác");
        }

        DanhMuc danhMuc = danhMucRepository.findById(req.danhMucId()).orElse(null);
        if (danhMuc == null) {
            loi.put("danhMucId", "Danh mục không tồn tại");
        }
        ThuongHieu thuongHieu = thuongHieuRepository.findById(req.thuongHieuId()).orElse(null);
        if (thuongHieu == null) {
            loi.put("thuongHieuId", "Thương hiệu không tồn tại");
        }

        // Biến thể: không trùng SKU / dung tích trong danh sách, giá khuyến mãi < giá gốc
        Map<Long, BienThe> cu = new HashMap<>();
        if (hienTai != null) {
            hienTai.getDanhSachBienThe().forEach(bt -> cu.put(bt.getId(), bt));
        }
        Set<Long> giuLai = new HashSet<>();
        Set<Integer> dungTichDaGap = new HashSet<>();
        List<BienTheRequest> bienThe = req.bienThe();
        for (int i = 0; i < bienThe.size(); i++) {
            BienTheRequest b = bienThe.get(i);
            String o = "bienThe[" + i + "].";
            if (b.id() != null) {
                if (cu.containsKey(b.id())) {
                    giuLai.add(b.id());
                } else {
                    loi.put(o + "sku", "Biến thể này không thuộc sản phẩm, hãy tải lại trang");
                }
            }
            if (!dungTichDaGap.add(b.dungTichMl())) {
                loi.put(o + "dungTichMl", "Dung tích bị trùng với dòng khác");
            }
            Long km = giaKhuyenMai(b);
            if (km != null && km >= b.gia()) {
                loi.put(o + "giaKhuyenMai", "Giá khuyến mãi phải nhỏ hơn giá gốc");
            }
        }

        // Biến thể bị bỏ khỏi danh sách = xóa: chỉ được xóa khi chưa có đơn và không còn hàng trong kho
        List<BienThe> boDi = new ArrayList<>();
        List<String> phaiGiuLai = new ArrayList<>();
        for (BienThe bt : cu.values()) {
            if (!giuLai.contains(bt.getId())) {
                boDi.add(bt);
                if (khongXoaDuoc(bt)) {
                    phaiGiuLai.add(bt.getSku() + " (" + bt.getDungTichMl() + "ml)");
                }
            }
        }
        if (!phaiGiuLai.isEmpty()) {
            loi.put("bienThe", "Không xóa được biến thể " + String.join(", ", phaiGiuLai)
                    + " vì đã có đơn hàng hoặc đã nhập kho. Hãy giữ lại và bỏ chọn \"Đang bán\" để ẩn.");
        }

        Set<Long> idBoDi = new HashSet<>();
        boDi.forEach(bt -> idBoDi.add(bt.getId()));
        List<String> sku = chotSku(ten, bienThe, cu, idBoDi, loi);

        kiemTraNguon(bienThe, id, idBoDi, loi);

        List<String> hinhAnh = kiemTraAnh(req.hinhAnh(), hienTai, loi);

        boolean dangBan = req.dangBan() == null || req.dangBan();
        if (dangBan && bienThe.stream().noneMatch(QuanLySanPhamService::dangBan)) {
            loi.put("dangBan", "Sản phẩm đang bán phải có ít nhất 1 biến thể đang bán");
        }

        if (!loi.isEmpty()) {
            throw NghiepVuException.nhieuLoi(loi);
        }
        return new DuLieuHopLe(ten, slug, danhMuc, thuongHieu, dangBan, boDi, hinhAnh, sku);
    }

    /**
     * (Lát 13, R26) Ô "Chiết từ": chai nguồn tồn tại, không phải chính nó, không phải hàng chiết, dung tích lớn hơn cỡ chiết;
     * biến thể đang là chai nguồn của hàng chiết khác thì không được làm hàng chiết (chỉ 1 tầng).
     * Chai nguồn cùng sản phẩm thì lấy dung tích / nguồn theo form đang lưu, không theo CSDL. Lỗi gắn ô "bienThe[i].bienTheNguonId".
     */
    private void kiemTraNguon(List<BienTheRequest> bienThe, Long sanPhamId, Set<Long> idBoDi, Map<String, String> loi) {
        Map<Long, BienTheRequest> trongForm = new HashMap<>();
        Set<Long> laNguonTrongForm = new HashSet<>();
        for (BienTheRequest b : bienThe) {
            if (b.id() != null) {
                trongForm.put(b.id(), b);
            }
            if (b.bienTheNguonId() != null) {
                laNguonTrongForm.add(b.bienTheNguonId());
            }
        }
        for (int i = 0; i < bienThe.size(); i++) {
            BienTheRequest b = bienThe.get(i);
            Long nguonId = b.bienTheNguonId();
            if (nguonId == null) {
                continue;
            }
            String o = "bienThe[" + i + "].bienTheNguonId";
            if (nguonId.equals(b.id())) {
                loi.put(o, "Biến thể không thể chiết từ chính nó");
                continue;
            }
            BienThe nguon = bienTheRepository.findById(nguonId).orElse(null);
            if (nguon == null) {
                loi.put(o, "Chai nguồn không tồn tại");
                continue;
            }
            boolean cungSanPham = nguon.getSanPham().getId().equals(sanPhamId);
            if (cungSanPham && idBoDi.contains(nguonId)) {
                loi.put(o, "Chai nguồn đang bị xóa ở lần lưu này");
                continue;
            }
            BienTheRequest nguonTrongForm = cungSanPham ? trongForm.get(nguonId) : null;
            boolean nguonLaChiet = nguonTrongForm != null ? nguonTrongForm.bienTheNguonId() != null : nguon.laHangChiet();
            int mlNguon = nguonTrongForm != null ? nguonTrongForm.dungTichMl() : nguon.getDungTichMl();
            if (nguonLaChiet) {
                loi.put(o, "Chai " + nguon.getSku() + " là hàng chiết, hãy chọn chai gốc");
            } else if (mlNguon <= b.dungTichMl()) {
                loi.put(o, "Chai nguồn (" + mlNguon + " ml) phải lớn hơn dung tích chiết (" + b.dungTichMl() + " ml)");
            } else if (b.id() != null && (laNguonTrongForm.contains(b.id())
                    || bienTheRepository.existsByBienTheNguonIdAndSanPhamIdNot(b.id(), sanPhamId))) {
                loi.put(o, "Biến thể này đang là chai nguồn của hàng chiết khác, không thể đồng thời là hàng chiết");
            }
        }
    }

    /** Gắn chai nguồn sau khi biến thể đã có id (đã kiểm tra ở kiemTraNguon). Thứ tự danh sách biến thể khớp với form. */
    private void datNguon(SanPham sp, SanPhamRequest req, List<String> sku) {
        Map<String, BienThe> theoSku = new HashMap<>();
        sp.getDanhSachBienThe().forEach(bt -> theoSku.put(bt.getSku(), bt));
        for (int i = 0; i < req.bienThe().size(); i++) {
            BienTheRequest b = req.bienThe().get(i);
            BienThe bt = theoSku.get(sku.get(i));
            Long nguonId = b.bienTheNguonId();
            Long hienTai = bt.laHangChiet() ? bt.getBienTheNguon().getId() : null;
            if (java.util.Objects.equals(nguonId, hienTai)) {
                continue;
            }
            bt.datNguon(nguonId == null ? null : bienTheRepository.getReferenceById(nguonId));
        }
    }

    /** Chai nguồn sắp bị xóa: các cỡ chiết trỏ tới nó bỏ liên kết (tồn chiết còn lại vẫn bán). */
    private void boLienKetChiet(java.util.Collection<BienThe> sapXoa) {
        if (sapXoa.isEmpty()) {
            return;
        }
        List<Long> ids = sapXoa.stream().map(BienThe::getId).toList();
        bienTheRepository.findByBienTheNguonIdIn(ids).forEach(bt -> bt.datNguon(null));
        bienTheRepository.flush();
    }

    /**
     * Ảnh: 1–4 link http / https, không trùng nhau (số lượng đã kiểm ở @Valid). Ảnh cũ giữ nguyên
     * (kể cả file /uploads/... tải lên trước khi đổi sang link) thì không kiểm tra lại. Lỗi gắn ô "hinhAnh[i]".
     */
    private static List<String> kiemTraAnh(List<String> danhSach, SanPham hienTai, Map<String, String> loi) {
        Set<String> anhCu = new HashSet<>();
        if (hienTai != null) {
            hienTai.getDanhSachHinhAnh().forEach(a -> anhCu.add(a.getUrl()));
        }
        List<String> ketQua = new ArrayList<>();
        Set<String> daGap = new HashSet<>();
        for (int i = 0; i < danhSach.size(); i++) {
            String link = danhSach.get(i).strip();
            String o = "hinhAnh[" + i + "]";
            if (link.isEmpty()) {
                loi.put(o, "Vui lòng nhập link ảnh hoặc xóa dòng này");
            } else if (!anhCu.contains(link) && !LinkAnh.hopLe(link)) {
                loi.put(o, LinkAnh.LOI);
            } else if (!daGap.add(link)) {
                loi.put(o, "Ảnh này bị trùng với ảnh phía trên");
            }
            ketQua.add(link);
        }
        return ketQua;
    }

    /** Biến thể chỉ được ẩn, không được xóa: còn hàng, đã có lịch sử kho (R9) hoặc đã có đơn (R12). */
    private boolean khongXoaDuoc(BienThe bt) {
        return bt.coTonKho() || bienDongKhoRepository.existsByBienTheId(bt.getId()) || daCoDonHang(bt);
    }

    /** Biến thể đã nằm trong đơn hàng nào chưa (kể cả đơn đã hủy). */
    private boolean daCoDonHang(BienThe bt) {
        return mucDonHangRepository.existsByBienTheId(bt.getId());
    }

    private SanPham tim(Long id) {
        return sanPhamRepository.findById(id)
                .orElseThrow(() -> NghiepVuException.khongTimThay("Không tìm thấy sản phẩm"));
    }

    private static BienThe bienTheMoi(BienTheRequest b, String sku) {
        return new BienThe(sku, b.dungTichMl(), b.gia(), giaKhuyenMai(b), dangBan(b));
    }

    /**
     * Chốt SKU từng dòng biến thể (thứ tự như form), lỗi gắn ô "bienThe[i].sku":
     * - Ô SKU trống: tự tạo = tên sản phẩm không dấu + "-" + dung tích, ví dụ "Nước hoa Việt Nam EDP" 50 ml →
     *   nuoc-hoa-viet-nam-edp-50 (lấy đủ cả EDP / EDT / EDC trong tên); trùng biến thể khác thì thêm -2, -3.
     * - Tự gõ: lưu chữ thường; biến thể cũ giữ nguyên SKU đang có nếu chỉ khác hoa thường (không tự đổi SKU cũ).
     * - Không trùng giữa các dòng và với biến thể khác trong CSDL (trừ biến thể đang bị xóa ở lần lưu này).
     * Đổi tên sản phẩm không đổi SKU đã có: muốn tạo lại thì xóa trống ô SKU.
     */
    private List<String> chotSku(String tenSanPham, List<BienTheRequest> bienThe, Map<Long, BienThe> cu,
                                 Set<Long> idBoDi, Map<String, String> loi) {
        String[] ketQua = new String[bienThe.size()];
        Set<String> daDung = new HashSet<>(); // chữ thường, để so không phân biệt hoa thường
        // 1. Dòng tự gõ SKU
        for (int i = 0; i < bienThe.size(); i++) {
            BienTheRequest b = bienThe.get(i);
            String go = b.sku() == null ? "" : b.sku().strip();
            if (go.isEmpty()) {
                continue;
            }
            BienThe hienTai = b.id() == null ? null : cu.get(b.id());
            String s = hienTai != null && hienTai.getSku().equalsIgnoreCase(go) ? hienTai.getSku() : go.toLowerCase(Locale.ROOT);
            String o = "bienThe[" + i + "].sku";
            if (!daDung.add(s.toLowerCase(Locale.ROOT))) {
                loi.put(o, "SKU bị trùng với dòng khác");
            } else if (skuDaCoNoiKhac(s, b.id(), idBoDi)) {
                loi.put(o, "SKU đã được dùng cho biến thể khác");
            }
            ketQua[i] = s;
        }
        // 2. Dòng để trống: tự tạo
        String goc = TaoSlug.tu(tenSanPham, SKU_TOI_DA - 10);
        for (int i = 0; i < bienThe.size(); i++) {
            if (ketQua[i] != null) {
                continue;
            }
            BienTheRequest b = bienThe.get(i);
            if (goc.isEmpty()) {
                loi.put("bienThe[" + i + "].sku", "Tên sản phẩm không có chữ / số không dấu để tạo SKU, hãy tự nhập SKU");
                ketQua[i] = "";
                continue;
            }
            String s = TaoSlug.khongTrung(goc + "-" + b.dungTichMl(),
                    x -> daDung.contains(x) || skuDaCoNoiKhac(x, b.id(), idBoDi));
            daDung.add(s);
            ketQua[i] = s;
        }
        return List.of(ketQua);
    }

    /** SKU đã thuộc biến thể khác trong CSDL (so không phân biệt hoa thường nhờ collation MySQL). */
    private boolean skuDaCoNoiKhac(String sku, Long idDong, Set<Long> idBoDi) {
        return bienTheRepository.findBySku(sku)
                .filter(daCo -> !daCo.getId().equals(idDong) && !idBoDi.contains(daCo.getId()))
                .isPresent();
    }

    /** 0 hoặc bỏ trống = không khuyến mãi. */
    private static Long giaKhuyenMai(BienTheRequest b) {
        return (b.giaKhuyenMai() == null || b.giaKhuyenMai() == 0) ? null : b.giaKhuyenMai();
    }

    private static boolean dangBan(BienTheRequest b) {
        return b.dangBan() == null || b.dangBan();
    }

    /** (UI-3) Slogan và tháp hương nhập ở form sản phẩm; ô để trống lưu null. */
    private static void datThapHuong(SanPham sp, SanPhamRequest req) {
        sp.datKhauHieu(rongThanhNull(req.khauHieu()));
        sp.datThapHuong(rongThanhNull(req.huongDau()), rongThanhNull(req.huongGiua()), rongThanhNull(req.huongCuoi()));
    }

    /** (UI-3 nâng cấp 2026-11-24) Hồ sơ mùi hương kiểu Fragrantica; mùi hương chính trùng tên (không phân biệt hoa thường) bỏ bớt. */
    private static void datHoSoMuiHuong(SanPham sp, SanPhamRequest req) {
        HoSoMuiHuongRequest h = req.hoSoMuiHuong();
        if (h == null) {
            sp.datHoSoMuiHuong(null, List.of());
            return;
        }
        HoSoMuiHuong hoSo = new HoSoMuiHuong(h.muaDong(), h.muaXuan(), h.muaHe(),
                h.muaThu(), h.banNgay(), h.banDem(), h.luuHuongGio(), h.toaHuongMet());
        Set<String> daCo = new HashSet<>();
        List<MuiHuongChinh> mui = new ArrayList<>();
        for (MuiHuongChinhRequest m : h.muiHuongChinh() == null ? List.<MuiHuongChinhRequest>of() : h.muiHuongChinh()) {
            String ten = m.ten().trim().replaceAll("\\s+", " ");
            if (daCo.add(ten.toLowerCase(Locale.ROOT))) {
                mui.add(new MuiHuongChinh(ten, m.doManh()));
            }
        }
        sp.datHoSoMuiHuong(hoSo, mui);
    }

    private static String rongThanhNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }
}
