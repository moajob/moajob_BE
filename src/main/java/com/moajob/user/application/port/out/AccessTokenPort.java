package com.moajob.user.application.port.out;

import java.time.Instant;

/** 로그인한 회원에게 줄 액세스 토큰 발급. 서비스는 JWT라는 형식을 모른다. */
public interface AccessTokenPort {

    IssuedToken issue(Long userId, Instant issuedAt);

    record IssuedToken(String value, Instant expiresAt) {
    }
}
