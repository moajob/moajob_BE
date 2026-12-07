package com.moajob.user.adapter.out.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.moajob.global.security.JwtConfig;
import com.moajob.global.security.JwtProperties;
import com.moajob.user.application.port.out.AccessTokenPort.IssuedToken;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import javax.crypto.SecretKey;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;

class JwtAccessTokenAdapterTest {

    private static final String SECRET = "test-only-secret-key-not-for-production-0123456789";

    private final JwtProperties props = new JwtProperties(SECRET, Duration.ofDays(7));
    private final JwtConfig config = new JwtConfig();
    private final SecretKey key = config.jwtSecretKey(props);
    private final JwtAccessTokenAdapter adapter = new JwtAccessTokenAdapter(config.jwtEncoder(key), props);
    private final JwtDecoder decoder = config.jwtDecoder(key);

    @Test
    void issued_token_is_verified_by_decoder_with_user_id_as_subject() {
        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);

        IssuedToken token = adapter.issue(42L, now);
        Jwt jwt = decoder.decode(token.value());

        assertThat(jwt.getSubject()).isEqualTo("42");
        assertThat(jwt.getClaimAsString("iss")).isEqualTo("moajob");
        assertThat(jwt.getExpiresAt()).isEqualTo(now.plus(Duration.ofDays(7)));
        assertThat(token.expiresAt()).isEqualTo(jwt.getExpiresAt());
    }

    @Test
    void response_expiry_matches_token_exp_even_with_sub_second_time() {
        Instant withNanos = Instant.now().truncatedTo(ChronoUnit.SECONDS).plusNanos(123_456_789);

        IssuedToken token = adapter.issue(42L, withNanos);

        assertThat(token.expiresAt()).isEqualTo(decoder.decode(token.value()).getExpiresAt());
    }

    @Test
    void expired_token_is_rejected() {
        IssuedToken token = adapter.issue(42L, Instant.now().minus(Duration.ofDays(8)));

        assertThatThrownBy(() -> decoder.decode(token.value())).isInstanceOf(JwtException.class);
    }

    @Test
    void token_signed_with_another_key_is_rejected() {
        JwtProperties other = new JwtProperties("another-secret-key-that-is-long-enough-000000", Duration.ofDays(7));
        JwtAccessTokenAdapter forger = new JwtAccessTokenAdapter(config.jwtEncoder(config.jwtSecretKey(other)), other);

        String forged = forger.issue(42L, Instant.now()).value();

        assertThatThrownBy(() -> decoder.decode(forged)).isInstanceOf(JwtException.class);
    }

    @Test
    void short_secret_fails_fast() {
        assertThatThrownBy(() -> new JwtProperties("too-short", Duration.ofDays(7)))
                .isInstanceOf(IllegalStateException.class);
    }
}
