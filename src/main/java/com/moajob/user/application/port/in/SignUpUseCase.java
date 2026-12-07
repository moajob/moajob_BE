package com.moajob.user.application.port.in;

/** F-01 회원가입. 컨트롤러는 서비스 클래스가 아니라 이 인터페이스만 안다. */
public interface SignUpUseCase {

    SignUpResult signUp(SignUpCommand command);

    record SignUpCommand(String nickname, String rawPassword) {
    }

    record SignUpResult(Long userId, String nickname) {
    }
}
