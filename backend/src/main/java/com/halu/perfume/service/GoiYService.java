package com.halu.perfume.service;

import com.halu.perfume.dto.response.GoiYResponse;
import com.halu.perfume.dto.response.SanPhamTomTatResponse;
import com.halu.perfume.model.entity.SanPham;
import com.halu.perfume.model.enums.GioiTinh;
import com.halu.perfume.model.enums.NongDo;
import com.halu.perfume.repository.SanPhamRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Gợi ý mùi hương (UC02, S4): đổi câu trả lời (dành cho ai, dịp dùng, mùi thích, ngân sách) thành bộ lọc
 * (giới tính, nồng độ, nhóm hương) rồi chấm điểm từng sản phẩm đang bán – không lọc cứng theo mùi để luôn có kết quả.
 * Nhóm hương trong CSDL là chữ tự do ("Gỗ", "Hoa cỏ"…) nên so bằng từ khóa không dấu, nguyên từ.
 */
@Service
@RequiredArgsConstructor
public class GoiYService {

    public static final int SO_KET_QUA = 12;

    /** Dịp dùng → nồng độ hợp (chính / phụ) và mùi hợp không khí dịp đó. */
    public enum DipDung {
        HANG_NGAY("Đi học, đi làm hằng ngày", EnumSet.of(NongDo.EDT), EnumSet.of(NongDo.EDC, NongDo.EDP),
                EnumSet.of(MuiHuong.TUOI_MAT, MuiHuong.CAM_CHANH, MuiHuong.HOA_CO), "nhẹ nhàng, không gắt"),
        HEN_HO("Hẹn hò, gặp gỡ", EnumSet.of(NongDo.EDP), EnumSet.of(NongDo.PARFUM, NongDo.EDT),
                EnumSet.of(MuiHuong.HOA_CO, MuiHuong.NGOT_NGAO, MuiHuong.PHUONG_DONG), "lưu hương lâu, cuốn hút"),
        TIEC_TOI("Tiệc tối, sự kiện", EnumSet.of(NongDo.PARFUM, NongDo.EDP), EnumSet.noneOf(NongDo.class),
                EnumSet.of(MuiHuong.PHUONG_DONG, MuiHuong.GO, MuiHuong.NGOT_NGAO), "đậm, nổi bật"),
        MUA_HE("Ngày nóng, vận động", EnumSet.of(NongDo.EDC, NongDo.EDT), EnumSet.noneOf(NongDo.class),
                EnumSet.of(MuiHuong.CAM_CHANH, MuiHuong.TUOI_MAT), "mát, sảng khoái");

        final String ten;
        final Set<NongDo> nongDoChinh;
        final Set<NongDo> nongDoPhu;
        final Set<MuiHuong> muiHop;
        final String tinhChat;

        DipDung(String ten, Set<NongDo> nongDoChinh, Set<NongDo> nongDoPhu, Set<MuiHuong> muiHop, String tinhChat) {
            this.ten = ten;
            this.nongDoChinh = nongDoChinh;
            this.nongDoPhu = nongDoPhu;
            this.muiHop = muiHop;
            this.tinhChat = tinhChat;
        }
    }

    /**
     * Nhóm mùi khách chọn. tuNhom: so với SanPham.nhomHuong (+3 điểm); tuMoTa: so với mô tả (+1),
     * chỉ dùng cụm từ rõ nghĩa để không bắt nhầm (ví dụ "cam" trong "cảm giác").
     */
    public enum MuiHuong {
        HOA_CO("Hoa cỏ", List.of("hoa", "hoa co", "floral", "hoa hong", "hoa nhai"),
                List.of("huong hoa", "hoa hong", "hoa nhai", "hoa lai", "hoa dien vi", "floral", "rose", "jasmine")),
        GO("Gỗ", List.of("go", "woody", "huong go", "dan huong", "tuyet tung", "tram huong", "oud"),
                List.of("huong go", "go dan huong", "dan huong", "tuyet tung", "tram huong", "woody", "sandalwood", "cedar", "vetiver", "oud")),
        CAM_CHANH("Cam chanh", List.of("cam chanh", "citrus", "cam", "chanh", "cam quyt"),
                List.of("cam chanh", "citrus", "bergamot", "vo chanh", "chanh vang", "qua buoi", "cam bergamot")),
        TUOI_MAT("Tươi mát", List.of("tuoi mat", "aquatic", "bien", "fresh", "aromatic", "thao moc", "xanh"),
                List.of("tuoi mat", "mat lanh", "huong bien", "gio bien", "aquatic", "fresh", "thao moc", "bac ha", "lavender", "oai huong")),
        PHUONG_DONG("Phương Đông, ấm áp", List.of("phuong dong", "oriental", "amber", "ho phach", "gia vi", "xa huong"),
                List.of("phuong dong", "oriental", "ho phach", "amber", "gia vi", "xa huong", "musk", "am ap")),
        NGOT_NGAO("Ngọt ngào", List.of("ngot", "ngot ngao", "gourmand", "trai cay", "fruity", "vani", "vanilla"),
                List.of("ngot ngao", "vani", "vanilla", "caramel", "mat ong", "trai cay", "fruity", "gourmand", "socola"));

        final String ten;
        final List<String> tuNhom;
        final List<String> tuMoTa;

        MuiHuong(String ten, List<String> tuNhom, List<String> tuMoTa) {
            this.ten = ten;
            this.tuNhom = tuNhom;
            this.tuMoTa = tuMoTa;
        }
    }

    private final SanPhamRepository sanPhamRepository;

    /**
     * @param gioiTinh NAM / NU (gồm cả UNISEX), UNISEX (chỉ unisex), null = không quan trọng
     * @param muiHuong rỗng = mùi nào cũng được
     * @param giaDen   ngân sách tối đa (giá thấp nhất của sản phẩm phải ≤ số này), null = không giới hạn
     */
    @Transactional(readOnly = true)
    public GoiYResponse goiY(GioiTinh gioiTinh, DipDung dip, Set<MuiHuong> muiHuong, Long giaDen) {
        Set<MuiHuong> mui = muiHuong == null || muiHuong.isEmpty() ? EnumSet.noneOf(MuiHuong.class) : EnumSet.copyOf(muiHuong);

        // 1. Câu trả lời → bộ lọc
        Set<GioiTinh> gioiTinhLoc = gioiTinh == null ? EnumSet.allOf(GioiTinh.class)
                : gioiTinh == GioiTinh.UNISEX ? EnumSet.of(GioiTinh.UNISEX) : EnumSet.of(gioiTinh, GioiTinh.UNISEX);
        List<String> tieuChi = new ArrayList<>();
        tieuChi.add("Dành cho: " + (gioiTinh == null ? "mọi giới tính"
                : gioiTinh == GioiTinh.UNISEX ? "Unisex" : tenGioiTinh(gioiTinh) + " (gồm cả Unisex)"));
        if (dip != null) {
            tieuChi.add("Dịp dùng: " + dip.ten + " → ưu tiên " + tenNongDo(dip.nongDoChinh) + " (" + dip.tinhChat + ")");
        }
        if (!mui.isEmpty()) {
            tieuChi.add("Mùi thích: " + mui.stream().map(m -> m.ten).collect(Collectors.joining(", ")));
        }
        if (giaDen != null) {
            tieuChi.add("Ngân sách: tới " + DinhDangTien.tu(giaDen));
        }

        // 2. Truy vấn sản phẩm phù hợp rồi chấm điểm
        List<KetQua> ketQua = new ArrayList<>();
        for (SanPham sp : sanPhamRepository.dangBanTheoGioiTinh(gioiTinhLoc)) {
            Long gia = sp.giaThapNhat();
            if (gia == null || (giaDen != null && gia > giaDen)) {
                continue;
            }
            ketQua.add(cham(sp, gioiTinh, dip, mui));
        }
        boolean khopDayDu = mui.isEmpty() || ketQua.stream().anyMatch(k -> k.hopMui);
        List<GoiYResponse.SanPhamGoiY> top = ketQua.stream()
                .sorted(Comparator.comparingInt(KetQua::diem).reversed()
                        .thenComparing(k -> !k.sp.conHang())
                        .thenComparing(k -> -k.sp.getDiemDanhGia())
                        .thenComparing(k -> -k.sp.getId()))
                .limit(SO_KET_QUA)
                .map(k -> new GoiYResponse.SanPhamGoiY(SanPhamTomTatResponse.tu(k.sp), k.diem, k.lyDo))
                .toList();
        return new GoiYResponse(tieuChi, khopDayDu, top);
    }

    private record KetQua(SanPham sp, int diem, List<String> lyDo, boolean hopMui) {
    }

    private static KetQua cham(SanPham sp, GioiTinh gioiTinh, DipDung dip, Set<MuiHuong> mui) {
        int diem = 0;
        List<String> lyDo = new ArrayList<>();
        boolean hopMui = false;
        String nhom = khongDau(sp.getNhomHuong());
        String moTa = khongDau(sp.getMoTa());

        // Mùi khách thích: nhóm hương nặng điểm nhất
        for (MuiHuong m : mui) {
            if (coTu(nhom, m.tuNhom)) {
                diem += 3;
                hopMui = true;
                lyDo.add("Nhóm hương " + sp.getNhomHuong() + " – đúng mùi " + m.ten.toLowerCase(Locale.ROOT) + " bạn thích");
            } else if (coTu(moTa, m.tuMoTa)) {
                diem += 1;
                hopMui = true;
                lyDo.add("Có nốt hương " + m.ten.toLowerCase(Locale.ROOT));
            }
        }
        // Dịp dùng: nồng độ, và mùi hợp không khí dịp đó
        if (dip != null) {
            if (dip.nongDoChinh.contains(sp.getNongDo())) {
                diem += 2;
                lyDo.add(sp.getNongDo().name() + " hợp " + dip.ten.toLowerCase(Locale.ROOT) + " (" + dip.tinhChat + ")");
            } else if (dip.nongDoPhu.contains(sp.getNongDo())) {
                diem += 1;
            }
            boolean hopDip = dip.muiHop.stream().filter(m -> !mui.contains(m)).anyMatch(m -> coTu(nhom, m.tuNhom));
            if (hopDip) {
                diem += 1;
            }
        }
        if (gioiTinh != null && gioiTinh != GioiTinh.UNISEX && sp.getGioiTinh() == gioiTinh) {
            diem += 1;
        }
        if (sp.conHang()) {
            diem += 1;
        }
        if (sp.diemTrungBinh() != null && sp.diemTrungBinh() >= 4.0) {
            diem += 1;
            lyDo.add("Khách chấm " + sp.diemTrungBinh() + "★ (" + sp.getSoDanhGia() + " đánh giá)");
        }
        return new KetQua(sp, diem, lyDo, hopMui);
    }

    /** " go dan huong " – chữ thường, bỏ dấu, chỉ còn chữ / số cách nhau 1 khoảng trắng, có khoảng trắng 2 đầu. */
    static String khongDau(String s) {
        if (s == null || s.isBlank()) {
            return " ";
        }
        String t = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}+", "")
                .replace('đ', 'd').replace('Đ', 'D').toLowerCase(Locale.ROOT);
        return " " + t.replaceAll("[^a-z0-9]+", " ").trim() + " ";
    }

    /** Có cụm từ nào xuất hiện nguyên từ trong chuỗi đã bỏ dấu. */
    private static boolean coTu(String chuoiKhongDau, List<String> tu) {
        return tu.stream().anyMatch(t -> chuoiKhongDau.contains(" " + t + " "));
    }

    private static String tenGioiTinh(GioiTinh g) {
        return switch (g) {
            case NAM -> "Nam";
            case NU -> "Nữ";
            case UNISEX -> "Unisex";
        };
    }

    private static String tenNongDo(Set<NongDo> nd) {
        return nd.stream().map(n -> n == NongDo.PARFUM ? "Parfum" : n.name()).collect(Collectors.joining(", "));
    }
}
