package com.moajob.user.adapter.in.web;

import com.moajob.user.application.port.in.SignUpUseCase.SignUpResult;

record SignUpResponse(Long id, String nickname) {

    static SignUpResponse from(SignUpResult result) {
        return new SignUpResponse(result.userId(), result.nickname());
    }
}
