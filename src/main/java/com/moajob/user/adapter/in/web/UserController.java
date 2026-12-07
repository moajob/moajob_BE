package com.moajob.user.adapter.in.web;

import com.moajob.user.application.port.in.GetMyInfoUseCase;
import com.moajob.user.application.port.in.GetMyInfoUseCase.MyInfo;
import com.moajob.user.application.port.in.SignUpUseCase;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
class UserController {

    private final SignUpUseCase signUpUseCase;
    private final GetMyInfoUseCase getMyInfoUseCase;

    UserController(SignUpUseCase signUpUseCase, GetMyInfoUseCase getMyInfoUseCase) {
        this.signUpUseCase = signUpUseCase;
        this.getMyInfoUseCase = getMyInfoUseCase;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    SignUpResponse signUp(@Valid @RequestBody SignUpRequest request) {
        return SignUpResponse.from(signUpUseCase.signUp(request.toCommand()));
    }

    /** 회원 id는 서명이 검증된 토큰의 sub에서만 꺼낸다. */
    @GetMapping("/me")
    MyInfoResponse me(@AuthenticationPrincipal Jwt jwt) {
        return MyInfoResponse.from(getMyInfoUseCase.getMyInfo(Long.valueOf(jwt.getSubject())));
    }

    record MyInfoResponse(Long id, String nickname) {

        static MyInfoResponse from(MyInfo info) {
            return new MyInfoResponse(info.userId(), info.nickname());
        }
    }
}
