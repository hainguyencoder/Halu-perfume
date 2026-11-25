package com.halu.perfume.service;

import com.halu.perfume.dto.request.CapNhatThongTinRequest;
import com.halu.perfume.dto.request.DangKyRequest;
import com.halu.perfume.dto.request.DangNhapRequest;
import com.halu.perfume.dto.request.DoiMatKhauRequest;
import com.halu.perfume.dto.response.DangNhapResponse;
import com.halu.perfume.dto.response.DoiMatKhauResponse;
import com.halu.perfume.dto.response.NguoiDungResponse;
import com.halu.perfume.exception.NghiepVuException;
import com.halu.perfume.model.entity.NguoiDung;
import com.halu.perfume.model.enums.VaiTro;
import com.halu.perfume.repository.NguoiDungRepository;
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

    /** Đăng ký khách hàng mới, đăng nhập luôn (trả token). */
    @Transactional
    public DangNhapResponse dangKy(DangKyRequest req) {
        String email = chuanHoaEmail(req.email());
        if (nguoiDungRepository.existsByEmail(email)) {
            throw NghiepVuException.trung("email", "Email này đã được đăng ký");
        }
        NguoiDung moi = new NguoiDung(req.hoTen().trim(), email, chuanHoaSdt(req.soDienThoai()),
                passwordEncoder.encode(req.matKhau()), VaiTro.KHACH_HANG);
        nguoiDungRepository.save(moi);
        return phienDangNhap(moi);
    }

    @Transactional(readOnly = true)
    public DangNhapResponse dangNhap(DangNhapRequest req) {
        NguoiDung nd = nguoiDungRepository.findByEmail(chuanHoaEmail(req.email()))
                .orElseThrow(() -> NghiepVuException.saiDangNhap(SAI_DANG_NHAP));
        // Kiểm mật khẩu trước, chỉ người biết đúng mật khẩu mới được biết tài khoản bị khóa
        if (!passwordEncoder.matches(req.matKhau(), nd.getMatKhauHash())) {
            throw NghiepVuException.saiDangNhap(SAI_DANG_NHAP);
        }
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
     * Đổi mật khẩu: mọi token cũ hết hiệu lực (đăng xuất thiết bị khác), trả token mới cho thiết bị đang dùng;
     * gửi email báo mật khẩu vừa đổi.
     */
    @Transactional
    public DoiMatKhauResponse doiMatKhau(Long id, DoiMatKhauRequest req) {
        NguoiDung nd = timTheoId(id);
        if (!passwordEncoder.matches(req.matKhauCu(), nd.getMatKhauHash())) {
            throw NghiepVuException.khongHopLe("matKhauCu", "Mật khẩu hiện tại không đúng");
        }
        if (req.matKhauCu().equals(req.matKhauMoi())) {
            throw NghiepVuException.khongHopLe("matKhauMoi", "Mật khẩu mới phải khác mật khẩu hiện tại");
        }
        nd.datMatKhauHash(passwordEncoder.encode(req.matKhauMoi()));
        thongBaoEmail.matKhauDaDoi(nd, false);
        return new DoiMatKhauResponse("Đã đổi mật khẩu. Các thiết bị khác cần đăng nhập lại.", jwtService.taoToken(nd));
    }

    private DangNhapResponse phienDangNhap(NguoiDung nd) {
        return new DangNhapResponse(jwtService.taoToken(nd), nd.getHoTen(), nd.getVaiTro());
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
