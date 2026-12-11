package com.sideproject.trip.auth;

import java.util.List;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

/**
 * 구글 로그인 버튼이 준 ID 토큰(credential)이 진짜인지 확인해요.
 * 1. 서명: 구글 공개키(JWKS)로 서명을 확인 → 구글이 만든 토큰이 맞는지
 * 2. aud: 우리 클라이언트 ID용으로 발급된 토큰인지 (다른 사이트용 토큰 재사용 방지)
 * 3. iss · 만료 시각: 구글이 발급했고 아직 유효한지
 * 4. email_verified: 확인된 이메일인지
 */
@Component
public class GoogleTokenVerifier {

    private static final String GOOGLE_KEYS = "https://www.googleapis.com/oauth2/v3/certs";
    private static final Set<String> ISSUERS = Set.of("accounts.google.com", "https://accounts.google.com");

    private final JwtDecoder decoder;
    private final boolean enabled;

    @Autowired // 생성자가 두 개라 Spring이 쓸 생성자를 알려줘요.
    public GoogleTokenVerifier(AuthProperties props) {
        String clientId = props.googleClientId();
        this.enabled = clientId != null && !clientId.isBlank();
        NimbusJwtDecoder google = NimbusJwtDecoder.withJwkSetUri(GOOGLE_KEYS).build();
        google.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                new JwtTimestampValidator(),
                new JwtClaimValidator<Object>("iss", iss -> iss != null && ISSUERS.contains(iss.toString())),
                new JwtClaimValidator<List<String>>("aud", aud -> aud != null && aud.contains(clientId))));
        this.decoder = google;
    }

    /** 테스트용: 서명 검사 대신 다른 decoder를 넣을 수 있게 */
    GoogleTokenVerifier(JwtDecoder decoder) {
        this.decoder = decoder;
        this.enabled = true;
    }

    public GoogleUser verify(String credential) {
        if (!enabled) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "구글 로그인 설정이 없어요. 서버 .env에 GOOGLE_CLIENT_ID를 넣어주세요.");
        }
        Jwt jwt;
        try {
            jwt = decoder.decode(credential);
        } catch (JwtException e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "구글 로그인 확인에 실패했어요. 다시 시도해주세요.");
        }
        return toUser(jwt);
    }

    static GoogleUser toUser(Jwt jwt) {
        if (!Boolean.TRUE.equals(jwt.getClaimAsBoolean("email_verified"))) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "이메일 확인이 안 된 구글 계정이에요.");
        }
        String email = jwt.getClaimAsString("email");
        String name = jwt.getClaimAsString("name");
        return new GoogleUser(jwt.getSubject(), email,
                name == null || name.isBlank() ? email : name,
                jwt.getClaimAsString("picture"));
    }
}
