package com.sideproject.trip.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sideproject.trip.config.SecurityConfig;
import java.lang.reflect.Method;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

/** 출입증 발급 · 검사, 구글 토큰 내용 읽기 (DB 없이) */
class AuthTokenTest {

    private static final AuthProperties PROPS =
            new AuthProperties("client-id", "test-secret-test-secret-test-secret!!", 30);

    @Test
    void 발급한_출입증은_같은_비밀값으로_검사를_통과하고_다른_값이면_실패() throws Exception {
        AppUser user = AppUser.create("google-1");
        user.updateProfile(new GoogleUser("google-1", "a@test.local", "인구", null));
        ReflectionTestUtils.setField(user, "id", 7L);

        String token = new TokenService(bean("jwtEncoder", JwtEncoder.class, PROPS), PROPS).issue(user);
        Jwt jwt = bean("jwtDecoder", JwtDecoder.class, PROPS).decode(token);
        assertThat(jwt.getSubject()).isEqualTo("7");
        assertThat(jwt.getClaimAsString("name")).isEqualTo("인구");
        assertThat(jwt.getExpiresAt()).isAfter(Instant.now().plusSeconds(29L * 24 * 3600));

        AuthProperties other = new AuthProperties("client-id", "another-secret-another-secret-12345", 30);
        assertThatThrownBy(() -> bean("jwtDecoder", JwtDecoder.class, other).decode(token))
                .isInstanceOf(JwtException.class);
    }

    @Test
    void 비밀값이_짧으면_서버가_켜질_때_알려줌() {
        assertThatThrownBy(() -> new AuthProperties("c", "short", 30).secretKey())
                .hasMessageContaining("JWT_SECRET");
    }

    @Test
    void 구글_토큰에서_사용자_정보를_꺼내고_이메일_미확인은_거절() {
        Jwt ok = google(true);
        assertThat(GoogleTokenVerifier.toUser(ok))
                .isEqualTo(new GoogleUser("g-sub", "a@gmail.com", "인구", "https://pic"));
        assertThatThrownBy(() -> GoogleTokenVerifier.toUser(google(false)))
                .isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void 구글_토큰_검증에_실패하면_401() {
        JwtDecoder failing = token -> { throw new JwtException("bad"); };
        assertThatThrownBy(() -> new GoogleTokenVerifier(failing).verify("x"))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("401");
    }

    private static Jwt google(boolean verified) {
        return Jwt.withTokenValue("t").header("alg", "RS256")
                .subject("g-sub").claim("email", "a@gmail.com").claim("email_verified", verified)
                .claim("name", "인구").claim("picture", "https://pic").build();
    }

    /** SecurityConfig의 @Bean 메서드를 직접 불러서 같은 설정의 encoder/decoder를 만들어요. */
    private static <T> T bean(String name, Class<T> type, AuthProperties props) throws Exception {
        Method m = SecurityConfig.class.getDeclaredMethod(name, AuthProperties.class);
        m.setAccessible(true);
        return type.cast(m.invoke(new SecurityConfig(), props));
    }
}
