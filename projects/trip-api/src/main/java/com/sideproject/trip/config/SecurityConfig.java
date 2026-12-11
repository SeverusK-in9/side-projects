package com.sideproject.trip.config;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import com.sideproject.trip.auth.AuthProperties;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * 보안 설정 (예전 web.xml의 로그인 필터 + 인터셉터를 한곳에 모은 것)
 * - 세션 없음(STATELESS): 로그인 상태는 요청마다 붙어 오는 출입증(JWT)으로만 판단해요.
 * - CSRF 끔: 쿠키를 쓰지 않아서 다른 사이트가 몰래 요청을 보내도 출입증이 붙지 않아요.
 * - 로그인 API와 초대 링크 미리보기만 로그인 없이 허용, 나머지는 출입증이 있어야 해요. (없거나 틀리면 401)
 */
@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .cors(Customizer.withDefaults()) // 아래 corsConfigurationSource를 써요.
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.POST, "/api/auth/google").permitAll()
                        // 초대 링크를 연 친구가 로그인 전에 "어떤 여행인지" 볼 수 있게
                        .requestMatchers(HttpMethod.GET, "/api/invites/*").permitAll()
                        .requestMatchers("/error").permitAll() // 오류 응답(400 메시지 등)은 그대로 보여주게
                        .anyRequest().authenticated())
                // "Authorization: Bearer ..." 헤더의 JWT를 아래 jwtDecoder로 검사해요.
                .oauth2ResourceServer(rs -> rs.jwt(Customizer.withDefaults()));
        return http.build();
    }

    /** 출입증 서명 확인 (서명이 맞고, 만료되지 않았는지) */
    @Bean
    JwtDecoder jwtDecoder(AuthProperties props) {
        return NimbusJwtDecoder.withSecretKey(props.secretKey()).macAlgorithm(MacAlgorithm.HS256).build();
    }

    /** 출입증 서명 (TokenService가 써요) */
    @Bean
    JwtEncoder jwtEncoder(AuthProperties props) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(props.secretKey()));
    }

    /** 화면 주소(Vue)에서 API를 부를 수 있게 허용 (예전 WebConfig의 CORS 설정을 옮겨 왔어요) */
    @Bean
    CorsConfigurationSource corsConfigurationSource(CorsProperties cors) {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(cors.allowedOrigins());
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", config);
        return source;
    }
}
