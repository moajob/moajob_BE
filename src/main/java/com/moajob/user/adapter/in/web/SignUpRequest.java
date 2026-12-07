package com.moajob.user.adapter.in.web;

import com.moajob.user.application.port.in.SignUpUseCase.SignUpCommand;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

record SignUpRequest(
        @NotBlank @Size(min = 2, max = 20) String nickname,
        // BCrypt는 72바이트까지만 읽는다. 공백 없는 ASCII로 제한해 64자 = 64바이트를 보장한다.
        @NotBlank @Size(min = 8, max = 64)
        @Pattern(regexp = "^[\\x21-\\x7E]+$", message = "영문, 숫자, 특수문자만 쓸 수 있습니다(공백 불가).")
        String password) {

    SignUpCommand toCommand() {
        return new SignUpCommand(nickname, password);
    }
}
