package com.halu.perfume.service;

import com.halu.perfume.dto.request.GioHangTamRequest;
import com.halu.perfume.dto.request.ThemVaoGioRequest;
import com.halu.perfume.dto.response.GioHangResponse;
import com.halu.perfume.dto.response.MucGioHangResponse;
import com.halu.perfume.exception.NghiepVuException;
import com.halu.perfume.model.entity.BienThe;
import com.halu.perfume.model.entity.GioHang;
import com.halu.perfume.model.entity.MucGioHang;
import com.halu.perfume.repository.BienTheRepository;
import com.halu.perfume.repository.GioHangRepository;
import com.halu.perfume.repository.NguoiDungRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Giỏ hàng (UC04, sơ đồ S6). Thêm / sửa số lượng thì kiểm tra số còn bán được (tonThuc − dangGiu) và giới hạn
 * mỗi sản phẩm (app.gio-hang.so-luong-toi-da). Giảm số lượng, xóa dòng luôn làm được.
 * Bỏ vào giỏ không giữ hàng: hàng chỉ được giữ khi đặt hàng (lát 5), nên giỏ có thể "hết hàng" sau khi thêm.
 * Khách vãng lai: giỏ tạm lưu trên trình duyệt; xemTam tính giá / còn hàng cho giỏ tạm, gop gộp vào CSDL sau đăng nhập.
 */
@Service
@RequiredArgsConstructor
public class GioHangService {

    /** Số dòng (biến thể khác nhau) tối đa trong một giỏ. */
    public static final int SO_DONG_TOI_DA = 30;

    private final GioHangRepository gioHangRepository;
    private final BienTheRepository bienTheRepository;
    private final NguoiDungRepository nguoiDungRepository;

    @Value("${app.gio-hang.so-luong-toi-da:10}")
    private int soLuongToiDa;

    @Transactional(readOnly = true)
    public GioHangResponse xem(Long nguoiDungId) {
        return gioHangRepository.findByNguoiDungId(nguoiDungId)
                .map(gio -> traVe(gio, List.of()))
                .orElseGet(() -> GioHangResponse.tu(List.of(), soLuongToiDa, List.of()));
    }

    /** Thêm vào giỏ; đã có thì cộng dồn. Không đủ hàng / vượt giới hạn thì báo lỗi, giỏ giữ nguyên. */
    @Transactional
    public GioHangResponse them(Long nguoiDungId, ThemVaoGioRequest req) {
        BienThe bt = bienTheRepository.findById(req.bienTheId())
                .orElseThrow(() -> NghiepVuException.khongTimThay("Không tìm thấy sản phẩm"));
        kiemConBan(bt);
        GioHang gio = layHoacTaoGio(nguoiDungId);
        int daCo = gio.timMuc(bt.getId()).map(MucGioHang::getSoLuong).orElse(0);
        if (daCo == 0 && gio.getDanhSachMuc().size() >= SO_DONG_TOI_DA) {
            throw NghiepVuException.khongHopLe("bienTheId",
                    "Giỏ hàng tối đa " + SO_DONG_TOI_DA + " sản phẩm khác nhau");
        }
        kiemSoLuong(bt, daCo + req.soLuong(), daCo);
        gio.themSanPham(bt, req.soLuong());
        return traVe(gio, List.of());
    }

    /** Đặt lại số lượng một dòng. Tăng thì kiểm tra còn hàng; giảm thì luôn được. */
    @Transactional
    public GioHangResponse capNhatSoLuong(Long nguoiDungId, Long bienTheId, int soLuong) {
        GioHang gio = gioHangRepository.findByNguoiDungId(nguoiDungId)
                .orElseThrow(() -> NghiepVuException.khongTimThay("Sản phẩm không có trong giỏ hàng"));
        MucGioHang muc = gio.timMuc(bienTheId)
                .orElseThrow(() -> NghiepVuException.khongTimThay("Sản phẩm không có trong giỏ hàng"));
        if (soLuong > muc.getSoLuong()) {
            kiemConBan(muc.getBienThe());
            kiemSoLuong(muc.getBienThe(), soLuong, 0);
        }
        gio.capNhatSoLuong(muc, soLuong);
        return traVe(gio, List.of());
    }

    /** Xóa một dòng; dòng không có thì thôi (bấm xóa hai lần không lỗi). */
    @Transactional
    public GioHangResponse xoaMuc(Long nguoiDungId, Long bienTheId) {
        return gioHangRepository.findByNguoiDungId(nguoiDungId)
                .map(gio -> {
                    gio.timMuc(bienTheId).ifPresent(gio::xoaMuc);
                    return traVe(gio, List.of());
                })
                .orElseGet(() -> GioHangResponse.tu(List.of(), soLuongToiDa, List.of()));
    }

    @Transactional
    public GioHangResponse lamTrong(Long nguoiDungId) {
        gioHangRepository.findByNguoiDungId(nguoiDungId).ifPresent(GioHang::lamTrong);
        return GioHangResponse.tu(List.of(), soLuongToiDa, List.of());
    }

    /**
     * Gộp giỏ tạm (trên trình duyệt) vào giỏ trong CSDL sau khi đăng nhập (ghi chú dưới S6).
     * Không báo lỗi: dòng nào không thêm được, hoặc phải giảm số lượng, thì ghi một câu vào thongBao.
     */
    @Transactional
    public GioHangResponse gop(Long nguoiDungId, GioHangTamRequest req) {
        Map<Long, Integer> tam = gopDongTrung(req);
        if (tam.isEmpty()) {
            return xem(nguoiDungId);
        }
        Map<Long, BienThe> bienThe = napBienThe(tam);
        GioHang gio = layHoacTaoGio(nguoiDungId);
        List<String> thongBao = new ArrayList<>();
        tam.forEach((id, sl) -> {
            BienThe bt = bienThe.get(id);
            if (bt == null) {
                return; // biến thể đã bị xóa: bỏ qua
            }
            String ten = bt.getSanPham().getTen() + " " + bt.getDungTichMl() + "ml";
            if (!conBan(bt)) {
                thongBao.add(ten + ": đã ngừng bán, không thêm vào giỏ");
                return;
            }
            int daCo = gio.timMuc(id).map(MucGioHang::getSoLuong).orElse(0);
            if (daCo == 0 && gio.getDanhSachMuc().size() >= SO_DONG_TOI_DA) {
                thongBao.add(ten + ": giỏ hàng đã đủ " + SO_DONG_TOI_DA + " sản phẩm, không thêm được");
                return;
            }
            if (bt.conLai() == 0) {
                thongBao.add(ten + ": tạm hết hàng, không thêm vào giỏ");
                return;
            }
            int muon = daCo + sl;
            int duoc = Math.min(muon, Math.min(soLuongToiDa, bt.conLai()));
            if (duoc > daCo) {
                gio.themSanPham(bt, duoc - daCo);
            }
            if (duoc < muon) {
                thongBao.add(ten + ": giỏ hàng có " + Math.max(duoc, daCo)
                        + " (chỉ còn ít hàng hoặc vượt giới hạn " + soLuongToiDa + " mỗi sản phẩm)");
            }
        });
        return traVe(gio, thongBao);
    }

    /** Tính giá, còn hàng cho giỏ tạm của khách vãng lai (không lưu gì). Biến thể đã bị xóa thì bỏ khỏi kết quả. */
    @Transactional(readOnly = true)
    public GioHangResponse xemTam(GioHangTamRequest req) {
        Map<Long, Integer> tam = gopDongTrung(req);
        Map<Long, BienThe> bienThe = napBienThe(tam);
        List<MucGioHangResponse> muc = tam.entrySet().stream()
                .filter(e -> bienThe.containsKey(e.getKey()))
                .limit(SO_DONG_TOI_DA)
                .map(e -> MucGioHangResponse.tu(bienThe.get(e.getKey()), e.getValue(), soLuongToiDa))
                .toList();
        return GioHangResponse.tu(muc, soLuongToiDa, List.of());
    }

    // ----- Phụ trợ -----

    private GioHang layHoacTaoGio(Long nguoiDungId) {
        return gioHangRepository.findByNguoiDungId(nguoiDungId)
                .orElseGet(() -> gioHangRepository.save(new GioHang(nguoiDungRepository.getReferenceById(nguoiDungId))));
    }

    private static boolean conBan(BienThe bt) {
        return bt.isDangBan() && bt.getSanPham().isDangBan();
    }

    private static void kiemConBan(BienThe bt) {
        if (!conBan(bt)) {
            throw NghiepVuException.xungDot("Sản phẩm này đã ngừng bán");
        }
    }

    /** tong = số lượng sau thay đổi; daCo = số đang có trong giỏ (để câu báo lỗi rõ hơn). */
    private void kiemSoLuong(BienThe bt, int tong, int daCo) {
        if (tong > soLuongToiDa) {
            throw NghiepVuException.khongHopLe("soLuong", daCo > 0
                    ? "Giỏ hàng đã có " + daCo + ", mỗi sản phẩm mua tối đa " + soLuongToiDa
                    : "Mỗi sản phẩm mua tối đa " + soLuongToiDa);
        }
        int conLai = bt.conLai();
        if (conLai == 0) {
            throw NghiepVuException.xungDot("Sản phẩm tạm hết hàng");
        }
        if (tong > conLai) {
            throw NghiepVuException.xungDot(daCo > 0
                    ? "Chỉ còn " + conLai + " sản phẩm, giỏ hàng đã có " + daCo
                    : "Chỉ còn " + conLai + " sản phẩm");
        }
    }

    /** Gộp các dòng trùng biến thể (cộng số lượng, tối đa 99), giữ thứ tự xuất hiện. */
    private static Map<Long, Integer> gopDongTrung(GioHangTamRequest req) {
        Map<Long, Integer> tam = new LinkedHashMap<>();
        req.muc().forEach(m -> tam.merge(m.bienTheId(), m.soLuong(), (a, b) -> Math.min(99, a + b)));
        return tam;
    }

    private Map<Long, BienThe> napBienThe(Map<Long, Integer> tam) {
        if (tam.isEmpty()) {
            return Map.of();
        }
        return bienTheRepository.findAllById(tam.keySet()).stream()
                .collect(Collectors.toMap(BienThe::getId, Function.identity()));
    }

    private GioHangResponse traVe(GioHang gio, List<String> thongBao) {
        List<MucGioHangResponse> muc = gio.getDanhSachMuc().stream()
                .map(m -> MucGioHangResponse.tu(m.getBienThe(), m.getSoLuong(), soLuongToiDa))
                .toList();
        return GioHangResponse.tu(muc, soLuongToiDa, thongBao);
    }
}
