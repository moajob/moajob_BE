package com.moajob.user.adapter.in.web;

import com.moajob.user.application.port.in.LogInUseCase;
import com.moajob.user.application.port.in.LogInUseCase.LogInCommand;
import com.moajob.user.application.port.in.LogInUseCase.LogInResult;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.time.Instant;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
class AuthController {

    private final LogInUseCase logInUseCase;

    AuthController(LogInUseCase logInUseCase) {
        this.logInUseCase = logInUseCase;
    }

    @PostMapping("/login")
    LogInResponse logIn(@Valid @RequestBody LogInRequest request) {
        return LogInResponse.from(logInUseCase.logIn(new LogInCommand(request.nickname(), request.password())));
    }

    /** 가입 규칙(길이·문자)은 검사하지 않는다. 규칙이 바뀌어도 기존 회원이 로그인할 수 있어야 한다. */
    record LogInRequest(@NotBlank String nickname, @NotBlank String password) {
    }

    record LogInResponse(String accessToken, String tokenType, Instant expiresAt) {

        static LogInResponse from(LogInResult result) {
            return new LogInResponse(result.accessToken(), "Bearer", result.expiresAt());
        }
    }
}
