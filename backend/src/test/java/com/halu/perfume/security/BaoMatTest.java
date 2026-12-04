package com.halu.perfume.security;

import com.halu.perfume.model.entity.NguoiDung;
import com.halu.perfume.model.enums.VaiTro;
import com.halu.perfume.repository.NguoiDungRepository;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import com.nimbusds.jose.proc.SecurityContext;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.test.util.ReflectionTestUtils;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Kiểm thử đơn vị DV-47 … DV-49: tạo token đăng nhập và kiểm tra người cầm token. */
class BaoMatTest {

    /** Khóa giả chỉ dùng trong test (≥ 32 ký tự như SecurityConfig yêu cầu). */
    private static final SecretKey KHOA = new SecretKeySpec(
            "khoa-gia-chi-dung-trong-kiem-thu-don-vi-0123456789".getBytes(StandardCharsets.UTF_8), "HmacSHA256");

    private static NguoiDung nguoiDung(long id, VaiTro vaiTro) {
        NguoiDung nd = new NguoiDung("Nguyễn Văn A", "a@test.vn", null, "$2a$10$hash", vaiTro);
        ReflectionTestUtils.setField(nd, "id", id);
        return nd;
    }

    private static Jwt jwt(long id, Instant iat) {
        return Jwt.withTokenValue("t").header("alg", "HS256").subject(String.valueOf(id))
                .issuedAt(iat).expiresAt(iat.plusSeconds(3600)).build();
    }

    @Test
    @DisplayName("DV-47 JwtService.taoToken: đúng người, vai trò, hạn 1440 phút, chữ ký kiểm được")
    void taoToken() {
        JwtService jwtService = new JwtService(new NimbusJwtEncoder(new ImmutableSecret<SecurityContext>(KHOA)), 1440);
        String token = jwtService.taoToken(nguoiDung(5, VaiTro.NV_KHO));
        Jwt doc = NimbusJwtDecoder.withSecretKey(KHOA).macAlgorithm(MacAlgorithm.HS256).build().decode(token);
        assertThat(doc.getSubject()).isEqualTo("5");
        assertThat(doc.getClaimAsString("vaiTro")).isEqualTo("NV_KHO");
        assertThat(Duration.between(doc.getIssuedAt(), doc.getExpiresAt())).isEqualTo(Duration.ofMinutes(1440));
        String sua = token.substring(0, token.length() - 2) + (token.endsWith("A") ? "BB" : "AA");
        assertThatThrownBy(() -> NimbusJwtDecoder.withSecretKey(KHOA).macAlgorithm(MacAlgorithm.HS256).build().decode(sua))
                .isInstanceOf(Exception.class);
    }

    @Test
    @DisplayName("DV-48 token của tài khoản bị khóa / không còn tồn tại bị từ chối")
    void taiKhoanKhoa() {
        NguoiDungRepository repo = mock(NguoiDungRepository.class);
        NguoiDung nd = nguoiDung(7, VaiTro.KHACH_HANG);
        nd.khoaTaiKhoan();
        when(repo.findById(7L)).thenReturn(Optional.of(nd));
        when(repo.findById(8L)).thenReturn(Optional.empty());
        NguoiDungJwtConverter conv = new NguoiDungJwtConverter(repo);
        assertThatThrownBy(() -> conv.convert(jwt(7, Instant.now()))).isInstanceOf(DisabledException.class)
                .hasMessage("Tài khoản đã bị khóa");
        assertThatThrownBy(() -> conv.convert(jwt(8, Instant.now()))).isInstanceOf(InvalidBearerTokenException.class);
    }

    @Test
    @DisplayName("DV-49 token cấp trước lần đổi mật khẩu bị từ chối, token mới được gắn đúng quyền")
    void doiMatKhau() {
        NguoiDungRepository repo = mock(NguoiDungRepository.class);
        NguoiDung nd = nguoiDung(9, VaiTro.CHU_CUA_HANG);
        LocalDateTime doiLuc = LocalDateTime.of(2026, 12, 2, 10, 0, 30);
        ReflectionTestUtils.setField(nd, "matKhauDoiLuc", doiLuc);
        when(repo.findById(9L)).thenReturn(Optional.of(nd));
        NguoiDungJwtConverter conv = new NguoiDungJwtConverter(repo);
        Instant moc = doiLuc.atZone(ZoneId.systemDefault()).toInstant();

        assertThatThrownBy(() -> conv.convert(jwt(9, moc.minusSeconds(30))))
                // Sửa lỗi L-03: lớp lỗi riêng để JsonLoiBaoMat trả đúng câu "Mật khẩu đã được thay đổi…"
                .isInstanceOf(MatKhauDaDoiException.class)
                .hasMessage("Mật khẩu đã được thay đổi, vui lòng đăng nhập lại");
        AbstractAuthenticationToken auth = conv.convert(jwt(9, moc.plusSeconds(1)));
        assertThat(auth.getName()).isEqualTo("9");
        assertThat(auth.getAuthorities()).extracting(GrantedAuthority::getAuthority).containsExactly("ROLE_CHU_CUA_HANG");
    }
}
