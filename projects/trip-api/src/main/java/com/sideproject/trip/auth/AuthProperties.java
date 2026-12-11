package com.sideproject.trip.auth;

import java.nio.charset.StandardCharsets;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * 로그인 설정 (application.yml의 app.auth.*)
 * 값은 .env의 GOOGLE_CLIENT_ID, JWT_SECRET에서 읽어요.
 */
@ConfigurationProperties(prefix = "app.auth")
public record AuthProperties(String googleClientId, String jwtSecret, @DefaultValue("30") int tokenDays) {

    /** HS256 서명에는 32바이트(256비트) 이상의 비밀 값이 필요해요. 짧으면 서버가 켜질 때 바로 알려줘요. */
    public SecretKey secretKey() {
        if (jwtSecret == null || jwtSecret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException(".env의 JWT_SECRET을 32자 이상으로 넣어주세요. (.env.example 참고)");
        }
        return new SecretKeySpec(jwtSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }
}
