package com.halu.perfume.security;

import com.halu.perfume.model.entity.NguoiDung;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;

/**
 * Tạo token đăng nhập (JWT ký HS256). Việc kiểm token do JwtDecoder trong SecurityConfig làm.
 * Token chứa: sub = id người dùng, vaiTro, hạn dùng (app.jwt.expiration-minutes).
 */
@Service
public class JwtService {

    public static final String NOI_PHAT_HANH = "halu-perfume";

    private final JwtEncoder jwtEncoder;
    private final Duration thoiHan;

    public JwtService(JwtEncoder jwtEncoder, @Value("${app.jwt.expiration-minutes:1440}") long soPhut) {
        this.jwtEncoder = jwtEncoder;
        this.thoiHan = Duration.ofMinutes(soPhut);
    }

    public String taoToken(NguoiDung nguoiDung) {
        Instant bayGio = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(NOI_PHAT_HANH)
                .subject(String.valueOf(nguoiDung.getId()))
                .issuedAt(bayGio)
                .expiresAt(bayGio.plus(thoiHan))
                .claim("vaiTro", nguoiDung.getVaiTro().name())
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }
}
