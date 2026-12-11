package com.sideproject.trip.auth;

import java.time.Duration;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

/**
 * 우리 서비스 출입증(JWT) 발급
 * 세션처럼 서버에 저장하지 않고, 서버만 아는 비밀 값으로 서명해서 줘요.
 * 화면은 매 요청에 "Authorization: Bearer 출입증"을 붙이고, Spring Security가 서명과 만료를 검사해요.
 * (검사 설정은 SecurityConfig의 JwtDecoder)
 */
@Service
@RequiredArgsConstructor
public class TokenService {

    static final String ISSUER = "trip-api";

    private final JwtEncoder encoder;
    private final AuthProperties props;

    public String issue(AppUser user) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(ISSUER)
                .subject(String.valueOf(user.getId())) // 누구의 출입증인지 (app_user.id)
                .issuedAt(now)
                .expiresAt(now.plus(Duration.ofDays(props.tokenDays())))
                .claim("name", user.getName())
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }
}
