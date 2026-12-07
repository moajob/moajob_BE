package com.moajob.user.adapter.out.security;

import com.moajob.global.security.JwtProperties;
import com.moajob.user.application.port.out.AccessTokenPort;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;

/** 회원 id를 sub에 담은 HS256 JWT를 만든다. 검증은 global.security의 JwtDecoder가 맡는다. */
@Component
class JwtAccessTokenAdapter implements AccessTokenPort {

    static final String ISSUER = "moajob";

    private final JwtEncoder jwtEncoder;
    private final JwtProperties props;

    JwtAccessTokenAdapter(JwtEncoder jwtEncoder, JwtProperties props) {
        this.jwtEncoder = jwtEncoder;
        this.props = props;
    }

    @Override
    public IssuedToken issue(Long userId, Instant requestedAt) {
        // JWT의 iat·exp는 초 단위라서, 응답의 expiresAt이 토큰 안의 exp와 같도록 미리 초로 자른다.
        Instant issuedAt = requestedAt.truncatedTo(ChronoUnit.SECONDS);
        Instant expiresAt = issuedAt.plus(props.accessTokenTtl());
        // 토큰은 서명만 될 뿐 암호화되지 않아 누구나 내용을 읽을 수 있다. 닉네임 같은 개인정보는 넣지 않는다.
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(ISSUER)
                .subject(String.valueOf(userId))
                .issuedAt(issuedAt)
                .expiresAt(expiresAt)
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String value = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new IssuedToken(value, expiresAt);
    }
}
