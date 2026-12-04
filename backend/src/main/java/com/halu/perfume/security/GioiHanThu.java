package com.halu.perfume.security;

import com.halu.perfume.exception.QuaNhieuYeuCauException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Lát 1 nâng cấp bảo mật – chống dò mật khẩu, chống gửi dồn dập.
 * <ul>
 *   <li>Theo email: sai mật khẩu {@code saiToiDa} lần trong {@code saiTrong} → tạm khóa đăng nhập email đó {@code thoiGianKhoa},
 *       kể cả gõ đúng mật khẩu trong lúc khóa. Đếm cả email chưa đăng ký để không lộ email nào có tài khoản.
 *       Đây là tạm khóa tự hết, khác "khóa tài khoản" của chủ cửa hàng (NguoiDung.dangHoatDong).</li>
 *   <li>Theo máy gửi tới (IP): giới hạn số lần đăng nhập / đăng ký / quên mật khẩu.</li>
 *   <li>Theo email: số thư "quên mật khẩu" được gửi mỗi giờ.</li>
 * </ul>
 * Bộ đếm nằm trong bộ nhớ: khởi động lại backend thì đếm lại từ đầu (chấp nhận cho web chạy một máy).
 */
@Component
public class GioiHanThu {

    private static final String THAO_TAC_NHANH = "Bạn thao tác quá nhanh, vui lòng thử lại sau ít phút.";
    private static final Duration MOT_PHUT = Duration.ofMinutes(1);
    private static final Duration MOT_GIO = Duration.ofHours(1);

    /** khóa ("loại:giá trị") → các mốc thời gian còn trong cửa sổ, cũ nhất ở đầu. */
    private final Map<String, Deque<Instant>> mocThoiGian = new ConcurrentHashMap<>();
    /** email → tạm khóa đăng nhập tới lúc nào. */
    private final Map<String, Instant> khoaDen = new ConcurrentHashMap<>();

    private final int saiToiDa;
    private final Duration saiTrong;
    private final Duration thoiGianKhoa;
    private final int dangNhapMoiPhut;
    private final int dangKyMoiGio;
    private final int quenMatKhauMoiGio;
    private final int thuQuenMatKhauMoiGio;

    /** Đồng hồ: kiểm thử đơn vị thay bằng đồng hồ giả để không phải chờ thật. */
    Clock dongHo = Clock.systemUTC();

    public GioiHanThu(@Value("${app.bao-mat.sai-toi-da:5}") int saiToiDa,
                      @Value("${app.bao-mat.sai-trong:15m}") Duration saiTrong,
                      @Value("${app.bao-mat.thoi-gian-khoa:15m}") Duration thoiGianKhoa,
                      @Value("${app.bao-mat.dang-nhap-moi-phut:20}") int dangNhapMoiPhut,
                      @Value("${app.bao-mat.dang-ky-moi-gio:10}") int dangKyMoiGio,
                      @Value("${app.bao-mat.quen-mat-khau-moi-gio:10}") int quenMatKhauMoiGio,
                      @Value("${app.bao-mat.thu-quen-mat-khau-moi-gio:3}") int thuQuenMatKhauMoiGio) {
        this.saiToiDa = saiToiDa;
        this.saiTrong = saiTrong;
        this.thoiGianKhoa = thoiGianKhoa;
        this.dangNhapMoiPhut = dangNhapMoiPhut;
        this.dangKyMoiGio = dangKyMoiGio;
        this.quenMatKhauMoiGio = quenMatKhauMoiGio;
        this.thuQuenMatKhauMoiGio = thuQuenMatKhauMoiGio;
    }

    // ----- Theo email: sai mật khẩu -----

    /** Email đang bị tạm khóa đăng nhập → 429 "thử lại sau N phút". */
    public void kiemTraKhoaEmail(String email) {
        Instant den = khoaDen.get(email);
        if (den == null) {
            return;
        }
        Instant bayGio = dongHo.instant();
        if (bayGio.isBefore(den)) {
            long giay = soGiayLamTronLen(Duration.between(bayGio, den));
            long phut = Math.max(1, (giay + 59) / 60);
            throw new QuaNhieuYeuCauException(
                    "Bạn đã nhập sai quá " + saiToiDa + " lần. Vui lòng thử lại sau " + phut + " phút.", giay);
        }
        khoaDen.remove(email, den);
    }

    /** Ghi một lần sai mật khẩu; đủ số lần trong cửa sổ thì bắt đầu tạm khóa (đếm lại từ đầu sau khi hết khóa). */
    public void ghiSai(String email) {
        Instant bayGio = dongHo.instant();
        String khoa = "sai:" + email;
        int[] soLan = {0};
        mocThoiGian.compute(khoa, (k, ds) -> {
            Deque<Instant> moc = boMocCu(ds, bayGio.minus(saiTrong));
            moc.addLast(bayGio);
            soLan[0] = moc.size();
            return moc;
        });
        if (soLan[0] >= saiToiDa) {
            khoaDen.put(email, bayGio.plus(thoiGianKhoa));
            mocThoiGian.remove(khoa);
        }
    }

    /** Đăng nhập đúng: xóa các lần sai trước đó. */
    public void xoaSai(String email) {
        mocThoiGian.remove("sai:" + email);
    }

    // ----- Theo máy gửi tới (IP) -----

    public void chanDangNhapTheoMay(String ip) {
        chan("dang-nhap:" + ip, dangNhapMoiPhut, MOT_PHUT);
    }

    public void chanDangKyTheoMay(String ip) {
        chan("dang-ky:" + ip, dangKyMoiGio, MOT_GIO);
    }

    public void chanQuenMatKhauTheoMay(String ip) {
        chan("quen-mat-khau:" + ip, quenMatKhauMoiGio, MOT_GIO);
    }

    // ----- Theo email: thư quên mật khẩu -----

    /** Còn được gửi thư đặt lại mật khẩu cho email này trong giờ này không (có thì tính luôn một lượt). */
    public boolean layLuotThuQuenMatKhau(String email) {
        return layLuot("thu-quen-mat-khau:" + email, thuQuenMatKhauMoiGio, MOT_GIO) == 0;
    }

    // ----- Dọn bộ nhớ -----

    /** 10 phút một lần bỏ các mốc / tạm khóa đã hết hạn để bộ nhớ không phình. */
    @Scheduled(fixedDelay = 600_000, initialDelay = 600_000)
    public void donMucCu() {
        Instant bayGio = dongHo.instant();
        Duration daiNhat = saiTrong.compareTo(MOT_GIO) > 0 ? saiTrong : MOT_GIO;
        Instant tu = bayGio.minus(daiNhat);
        for (String khoa : mocThoiGian.keySet()) {
            mocThoiGian.computeIfPresent(khoa, (k, ds) -> ds.isEmpty() || !ds.peekLast().isAfter(tu) ? null : ds);
        }
        khoaDen.values().removeIf(den -> !den.isAfter(bayGio));
    }

    // ----- Bên trong -----

    private void chan(String khoa, int toiDa, Duration cuaSo) {
        long cho = layLuot(khoa, toiDa, cuaSo);
        if (cho > 0) {
            throw new QuaNhieuYeuCauException(THAO_TAC_NHANH, cho);
        }
    }

    /**
     * Cửa sổ trượt: còn dưới {@code toiDa} mốc trong {@code cuaSo} thì ghi thêm một mốc và trả 0;
     * hết lượt thì trả số giây phải chờ tới khi mốc cũ nhất ra khỏi cửa sổ.
     */
    private long layLuot(String khoa, int toiDa, Duration cuaSo) {
        Instant bayGio = dongHo.instant();
        long[] cho = {0};
        mocThoiGian.compute(khoa, (k, ds) -> {
            Deque<Instant> moc = boMocCu(ds, bayGio.minus(cuaSo));
            if (moc.size() < toiDa) {
                moc.addLast(bayGio);
            } else {
                cho[0] = Math.max(1, soGiayLamTronLen(Duration.between(bayGio, moc.peekFirst().plus(cuaSo))));
            }
            return moc;
        });
        return cho[0];
    }

    private static Deque<Instant> boMocCu(Deque<Instant> ds, Instant tu) {
        Deque<Instant> moc = ds == null ? new ArrayDeque<>() : ds;
        while (!moc.isEmpty() && !moc.peekFirst().isAfter(tu)) {
            moc.pollFirst();
        }
        return moc;
    }

    private static long soGiayLamTronLen(Duration d) {
        return d.toSeconds() + (d.toNanosPart() > 0 ? 1 : 0);
    }
}
