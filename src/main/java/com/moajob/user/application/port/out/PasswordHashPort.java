package com.moajob.user.application.port.out;

/** 비밀번호 단방향 해시. 서비스가 BCrypt 같은 구현 기술을 모르게 포트로 뺀다. */
public interface PasswordHashPort {

    String hash(String rawPassword);

    boolean matches(String rawPassword, String passwordHash);
}
