package com.moajob.user.application.port.in;

import java.time.Instant;

/** F-01 로그인. 성공하면 액세스 토큰 하나를 준다(리프레시 토큰 없음). */
public interface LogInUseCase {

    LogInResult logIn(LogInCommand command);

    record LogInCommand(String nickname, String rawPassword) {
    }

    record LogInResult(String accessToken, Instant expiresAt) {
    }
}
