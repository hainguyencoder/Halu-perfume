package com.halu.perfume.config;

import com.halu.perfume.repository.NguoiDungRepository;
import com.halu.perfume.security.CookieDangNhap;
import com.halu.perfume.security.JsonLoiBaoMat;
import com.halu.perfume.security.JwtService;
import com.halu.perfume.security.KiemTraNguonGoc;
import com.halu.perfume.security.NguoiDungJwtConverter;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import com.nimbusds.jose.proc.SecurityContext;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.access.hierarchicalroles.RoleHierarchy;
import org.springframework.security.access.hierarchicalroles.RoleHierarchyImpl;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Phân quyền theo đường dẫn:
 * - Công khai: POST /api/auth/** (đăng ký, đăng nhập) và các GET xem sản phẩm / nội dung (dùng ở lát sau).
 * - /api/quan-tri/**: nhân viên hoặc chủ cửa hàng. Phân quyền chi tiết hơn dùng @PreAuthorize ở controller.
 * - Còn lại: phải đăng nhập.
 * Không dùng session: mỗi yêu cầu tự mang token trong cookie HttpOnly halu_token (lát 1 nâng cấp bảo mật,
 * trước đây là header Authorization: Bearer ...).
 */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    /** Đường dẫn GET xem công khai, không cần đăng nhập. */
    private static final String[] GET_CONG_KHAI = {
            "/api/san-pham/**", "/api/danh-muc/**", "/api/thuong-hieu/**",
            "/api/goi-y/**", "/api/banner/**", "/api/bai-viet/**", "/uploads/**",
            // Lát 5 nâng cấp: gợi ý mã giảm giá công khai (giỏ hàng của khách vãng lai cũng dùng)
            "/api/ma-giam-gia/**"
    };

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http,
                                            NguoiDungRepository nguoiDungRepository,
                                            JsonLoiBaoMat jsonLoiBaoMat,
                                            CookieDangNhap cookieDangNhap,
                                            @Value("${app.frontend-url}") String frontendUrl) throws Exception {
        http
                // Lát 1 nâng cấp: cookie tự gửi theo yêu cầu nên chặn POST/PUT/PATCH/DELETE từ trang lạ
                .addFilterBefore(new KiemTraNguonGoc(frontendUrl), BearerTokenAuthenticationFilter.class)
                .csrf(AbstractHttpConfigurer::disable)
                .cors(cors -> {
                })
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(a -> a
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers("/error").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/**").permitAll()
                        .requestMatchers(HttpMethod.GET, GET_CONG_KHAI).permitAll()
                        // Khách vãng lai xem giỏ tạm (tính giá, còn hàng), không lưu gì
                        .requestMatchers(HttpMethod.POST, "/api/gio-hang/tam").permitAll()
                        // Lát 12: cổng thanh toán gọi về (máy chủ gọi máy chủ, không có token); tự kiểm chữ ký
                        .requestMatchers(HttpMethod.GET, "/api/thanh-toan/vnpay/ipn").permitAll()
                        .requestMatchers("/api/quan-tri/**").hasAnyRole("CHU_CUA_HANG", "NV_BAN_HANG", "NV_KHO")
                        .anyRequest().authenticated())
                .oauth2ResourceServer(o -> o
                        .bearerTokenResolver(docTokenTuCookie(cookieDangNhap))
                        .jwt(j -> j.jwtAuthenticationConverter(new NguoiDungJwtConverter(nguoiDungRepository)))
                        .authenticationEntryPoint(jsonLoiBaoMat)
                        .accessDeniedHandler(jsonLoiBaoMat))
                .exceptionHandling(e -> e
                        .authenticationEntryPoint(jsonLoiBaoMat)
                        .accessDeniedHandler(jsonLoiBaoMat));
        return http.build();
    }

    /**
     * Lát 1 nâng cấp: token chỉ đọc từ cookie HttpOnly {@code halu_token}; header Authorization bị bỏ qua.
     * Đăng ký / đăng nhập / đăng xuất không đọc token cũ: token cũ hết hạn không làm hỏng lần đăng nhập mới.
     */
    private BearerTokenResolver docTokenTuCookie(CookieDangNhap cookieDangNhap) {
        return request -> request.getRequestURI().startsWith("/api/auth/") ? null : cookieDangNhap.doc(request);
    }

    /** Chủ cửa hàng làm được mọi việc của NV bán hàng và NV kho. */
    @Bean
    static RoleHierarchy roleHierarchy() {
        return RoleHierarchyImpl.withDefaultRolePrefix()
                .role("CHU_CUA_HANG").implies("NV_BAN_HANG", "NV_KHO")
                .build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    SecretKey jwtSecretKey(@Value("${app.jwt.secret}") String secret) {
        byte[] khoa = secret.getBytes(StandardCharsets.UTF_8);
        if (khoa.length < 32) {
            throw new IllegalStateException("app.jwt.secret phải dài ít nhất 32 ký tự (đặt trong application-local.properties)");
        }
        return new SecretKeySpec(khoa, "HmacSHA256");
    }

    @Bean
    JwtEncoder jwtEncoder(SecretKey jwtSecretKey) {
        return new NimbusJwtEncoder(new ImmutableSecret<SecurityContext>(jwtSecretKey));
    }

    @Bean
    JwtDecoder jwtDecoder(SecretKey jwtSecretKey) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(jwtSecretKey)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
        // Kiểm hạn dùng (mặc định) + đúng nơi phát hành
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(JwtService.NOI_PHAT_HANH));
        return decoder;
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource(@Value("${app.frontend-url}") String frontendUrl) {
        CorsConfiguration cors = new CorsConfiguration();
        cors.setAllowedOrigins(List.of(frontendUrl));
        cors.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        cors.setAllowedHeaders(List.of("*"));
        UrlBasedCorsConfigurationSource nguon = new UrlBasedCorsConfigurationSource();
        nguon.registerCorsConfiguration("/api/**", cors);
        return nguon;
    }
}
