package com.moajob.user.adapter.out.persistence;

import com.moajob.user.domain.Profile;
import com.moajob.user.domain.User;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.List;

/** users 테이블 모양. 도메인 User와 분리해 테이블 구조가 바뀌어도 도메인·서비스는 그대로 둔다. */
@Entity
@Table(name = "users") // user는 H2·PostgreSQL 예약어라 피한다
class UserJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String nickname;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    // 프로필 칸은 나중에 추가돼 예전 행에는 비어 있을 수 있다. 그래서 null을 허용하고 읽을 때 빈 값으로 본다.
    @Convert(converter = StringListJsonConverter.class)
    @Column(name = "skills", length = 2000)
    private List<String> skills;

    @Column(name = "career_years")
    private Integer years;

    @Convert(converter = StringListJsonConverter.class)
    @Column(name = "desired_roles", length = 2000)
    private List<String> desiredRoles;

    @Convert(converter = StringListJsonConverter.class)
    @Column(name = "locations", length = 2000)
    private List<String> locations;

    protected UserJpaEntity() {
    }

    static UserJpaEntity from(User user) {
        UserJpaEntity entity = new UserJpaEntity();
        entity.nickname = user.nickname();
        entity.passwordHash = user.passwordHash();
        entity.createdAt = user.createdAt();
        entity.applyProfile(user.profile());
        return entity;
    }

    /** 이미 저장된 회원의 바뀔 수 있는 값만 옮긴다. 닉네임·비밀번호 변경은 아직 기능이 없다. */
    void update(User user) {
        applyProfile(user.profile());
    }

    private void applyProfile(Profile profile) {
        this.skills = profile.skills();
        this.years = profile.years();
        this.desiredRoles = profile.desiredRoles();
        this.locations = profile.locations();
    }

    User toDomain() {
        Profile profile = new Profile(skills, years == null ? 0 : years, desiredRoles, locations);
        return User.restore(id, nickname, passwordHash, createdAt, profile);
    }
}
