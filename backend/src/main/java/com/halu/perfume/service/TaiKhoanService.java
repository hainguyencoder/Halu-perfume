package com.halu.perfume.service;

import com.halu.perfume.dto.request.CapNhatThongTinRequest;
import com.halu.perfume.dto.request.DangKyRequest;
import com.halu.perfume.dto.request.DangNhapRequest;
import com.halu.perfume.dto.request.DoiMatKhauRequest;
import com.halu.perfume.dto.response.DangNhapResponse;
import com.halu.perfume.dto.response.NguoiDungResponse;
import com.halu.perfume.dto.response.ThongBaoResponse;
import com.halu.perfume.exception.NghiepVuException;
import com.halu.perfume.model.entity.NguoiDung;
import com.halu.perfume.model.enums.VaiTro;
import com.halu.perfume.repository.NguoiDungRepository;
import com.halu.perfume.security.GioiHanThu;
import com.halu.perfume.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

/**
 * Nghiệp vụ tài khoản (UC08 phần thông tin, UC09) – sơ đồ trình tự S1, S2. Quên mật khẩu ở QuenMatKhauService.
 */
@Service
@RequiredArgsConstructor
public class TaiKhoanService {

    private static final String SAI_DANG_NHAP = "Email hoặc mật khẩu không đúng";

    private final NguoiDungRepository nguoiDungRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final ThongBaoEmailService thongBaoEmail;
    private final GioiHanThu gioiHanThu;

    /**
     * Kết quả có kèm token đăng nhập mới. Controller gửi token qua cookie HttpOnly (CookieDangNhap),
     * chỉ {@code noiDung} được trả trong JSON (lát 1 nâng cấp bảo mật).
     */
    public record CoToken<T>(String token, T noiDung) {
    }

    /** Đăng ký khách hàng mới, đăng nhập luôn (kèm token). */
    @Transactional
    public CoToken<DangNhapResponse> dangKy(DangKyRequest req) {
        String email = chuanHoaEmail(req.email());
        if (nguoiDungRepository.existsByEmail(email)) {
            throw NghiepVuException.trung("email", "Email này đã được đăng ký");
        }
        NguoiDung moi = new NguoiDung(req.hoTen().trim(), email, chuanHoaSdt(req.soDienThoai()),
                passwordEncoder.encode(req.matKhau()), VaiTro.KHACH_HANG);
        nguoiDungRepository.save(moi);
        return phienDangNhap(moi);
    }

    /**
     * Lát 1 nâng cấp bảo mật: email đang tạm khóa (sai quá nhiều lần) → 429, kể cả đúng mật khẩu.
     * Sai mật khẩu – hay email chưa đăng ký – đều ghi một lần sai; đăng nhập đúng xóa bộ đếm.
     */
    @Transactional(readOnly = true)
    public CoToken<DangNhapResponse> dangNhap(DangNhapRequest req) {
        String email = chuanHoaEmail(req.email());
        gioiHanThu.kiemTraKhoaEmail(email);
        NguoiDung nd = nguoiDungRepository.findByEmail(email).orElse(null);
        // Kiểm mật khẩu trước, chỉ người biết đúng mật khẩu mới được biết tài khoản bị khóa
        if (nd == null || !passwordEncoder.matches(req.matKhau(), nd.getMatKhauHash())) {
            gioiHanThu.ghiSai(email);
            throw NghiepVuException.saiDangNhap(SAI_DANG_NHAP);
        }
        gioiHanThu.xoaSai(email);
        if (!nd.isDangHoatDong()) {
            throw NghiepVuException.khongCoQuyen("Tài khoản đã bị khóa, vui lòng liên hệ cửa hàng");
        }
        return phienDangNhap(nd);
    }

    @Transactional(readOnly = true)
    public NguoiDungResponse layThongTin(Long id) {
        return NguoiDungResponse.tu(timTheoId(id));
    }

    @Transactional
    public NguoiDungResponse capNhatThongTin(Long id, CapNhatThongTinRequest req) {
        NguoiDung nd = timTheoId(id);
        nd.capNhatThongTin(req.hoTen().trim(), chuanHoaSdt(req.soDienThoai()));
        return NguoiDungResponse.tu(nd);
    }

    /**
     * Đổi mật khẩu: mọi token cũ hết hiệu lực (đăng xuất thiết bị khác), cấp token mới (cookie) cho thiết bị đang dùng;
     * gửi email báo mật khẩu vừa đổi.
     */
    @Transactional
    public CoToken<ThongBaoResponse> doiMatKhau(Long id, DoiMatKhauRequest req) {
        NguoiDung nd = timTheoId(id);
        if (!passwordEncoder.matches(req.matKhauCu(), nd.getMatKhauHash())) {
            throw NghiepVuException.khongHopLe("matKhauCu", "Mật khẩu hiện tại không đúng");
        }
        if (req.matKhauCu().equals(req.matKhauMoi())) {
            throw NghiepVuException.khongHopLe("matKhauMoi", "Mật khẩu mới phải khác mật khẩu hiện tại");
        }
        nd.datMatKhauHash(passwordEncoder.encode(req.matKhauMoi()));
        thongBaoEmail.matKhauDaDoi(nd, false);
        return new CoToken<>(jwtService.taoToken(nd),
                new ThongBaoResponse("Đã đổi mật khẩu. Các thiết bị khác cần đăng nhập lại."));
    }

    private CoToken<DangNhapResponse> phienDangNhap(NguoiDung nd) {
        return new CoToken<>(jwtService.taoToken(nd), new DangNhapResponse(nd.getHoTen(), nd.getVaiTro()));
    }

    private NguoiDung timTheoId(Long id) {
        return nguoiDungRepository.findById(id)
                .orElseThrow(() -> NghiepVuException.khongTimThay("Không tìm thấy tài khoản"));
    }

    /** Email không phân biệt hoa thường: lưu và tìm bằng chữ thường. */
    public static String chuanHoaEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private static String chuanHoaSdt(String sdt) {
        return (sdt == null || sdt.isBlank()) ? null : sdt.trim();
    }
}
