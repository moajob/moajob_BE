package com.moajob.user.domain;

import java.time.Instant;
import java.util.Objects;

/**
 * 회원. JPA를 모르는 순수 자바 객체이고, 저장 방식은 persistence 어댑터가 정한다.
 * 비밀번호 원문은 이 객체에 들어오지 않는다. 해시는 서비스가 포트로 만든 뒤 넘긴다.
 */
public class User {

    private final Long id;
    private final String nickname;
    private final String passwordHash;
    private final Instant createdAt;
    private Profile profile;

    private User(Long id, String nickname, String passwordHash, Instant createdAt, Profile profile) {
        this.id = id;
        this.nickname = requireText(nickname, "nickname");
        this.passwordHash = requireText(passwordHash, "passwordHash");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
        this.profile = profile == null ? Profile.empty() : profile;
    }

    /** 새 회원. 아직 저장 전이라 id가 없고 프로필은 비어 있다. */
    public static User create(String nickname, String passwordHash, Instant now) {
        return new User(null, nickname, passwordHash, now, Profile.empty());
    }

    /** 저장소에서 읽어 온 회원을 다시 만든다. 어댑터만 쓴다. */
    public static User restore(Long id, String nickname, String passwordHash, Instant createdAt, Profile profile) {
        return new User(Objects.requireNonNull(id, "id"), nickname, passwordHash, createdAt, profile);
    }

    public void changeProfile(Profile newProfile) {
        this.profile = Objects.requireNonNull(newProfile, "profile");
    }

    private static String requireText(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
        return value;
    }

    public Long id() {
        return id;
    }

    public String nickname() {
        return nickname;
    }

    public String passwordHash() {
        return passwordHash;
    }

    public Instant createdAt() {
        return createdAt;
    }

    public Profile profile() {
        return profile;
    }
}
