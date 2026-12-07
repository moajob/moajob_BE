package com.moajob.global.security;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "moajob.jwt")
public record JwtProperties(String secret, Duration accessTokenTtl) {

    /** HS256은 256비트(32바이트) 이상의 키를 요구한다. 짧거나 비면 토큰이 위조될 수 있어 시작할 때 막는다. */
    private static final int MIN_SECRET_BYTES = 32;

    public JwtProperties {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < MIN_SECRET_BYTES) {
            throw new IllegalStateException(
                    "JWT_SECRET 환경변수가 없거나 32바이트보다 짧습니다. 예: openssl rand -base64 48");
        }
        if (accessTokenTtl == null || accessTokenTtl.isNegative() || accessTokenTtl.isZero()) {
            throw new IllegalStateException("moajob.jwt.access-token-ttl은 0보다 커야 합니다.");
        }
    }
}
