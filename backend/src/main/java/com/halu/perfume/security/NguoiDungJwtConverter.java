package com.halu.perfume.security;

import com.halu.perfume.model.entity.NguoiDung;
import com.halu.perfume.repository.NguoiDungRepository;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.time.Instant;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Sau khi token hợp lệ (đúng chữ ký, còn hạn): đọc người dùng trong CSDL để biết vai trò hiện tại
 * và chặn tài khoản đã bị khóa ngay lập tức, không phải chờ token hết hạn.
 * Lát 8: token phát hành trước lần đổi / đặt lại mật khẩu gần nhất cũng bị chặn (đăng xuất mọi thiết bị cũ).
 * Tên (getName) của Authentication là id người dùng.
 *
 * Không đánh dấu @Component để Spring MVC không đăng ký nhầm làm bộ chuyển kiểu.
 */
public class NguoiDungJwtConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    private final NguoiDungRepository nguoiDungRepository;

    public NguoiDungJwtConverter(NguoiDungRepository nguoiDungRepository) {
        this.nguoiDungRepository = nguoiDungRepository;
    }

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        long id;
        try {
            id = Long.parseLong(jwt.getSubject());
        } catch (NumberFormatException e) {
            // Mô tả của InvalidBearerTokenException phải là ASCII (câu tiếng Việt bị thư viện thay bằng "Invalid token");
            // người dùng luôn thấy câu chung của JsonLoiBaoMat
            throw new InvalidBearerTokenException("Invalid subject");
        }
        NguoiDung nguoiDung = nguoiDungRepository.findById(id)
                .orElseThrow(() -> new InvalidBearerTokenException("User not found"));
        if (!nguoiDung.isDangHoatDong()) {
            throw new DisabledException("Tài khoản đã bị khóa");
        }
        if (nguoiDung.getMatKhauDoiLuc() != null && jwt.getIssuedAt() != null) {
            // iat của JWT chỉ tính tới giây: so với mốc đổi mật khẩu đã cắt phần lẻ của giây
            Instant doiLuc = nguoiDung.getMatKhauDoiLuc().truncatedTo(ChronoUnit.SECONDS)
                    .atZone(ZoneId.systemDefault()).toInstant();
            if (jwt.getIssuedAt().isBefore(doiLuc)) {
                throw new MatKhauDaDoiException();
            }
        }
        var quyen = List.of(new SimpleGrantedAuthority("ROLE_" + nguoiDung.getVaiTro().name()));
        return new JwtAuthenticationToken(jwt, quyen, String.valueOf(id));
    }
}
