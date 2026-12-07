package com.moajob.user.adapter.out.persistence;

import com.moajob.user.domain.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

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

    protected UserJpaEntity() {
    }

    private UserJpaEntity(String nickname, String passwordHash, Instant createdAt) {
        this.nickname = nickname;
        this.passwordHash = passwordHash;
        this.createdAt = createdAt;
    }

    static UserJpaEntity from(User user) {
        return new UserJpaEntity(user.nickname(), user.passwordHash(), user.createdAt());
    }

    User toDomain() {
        return User.restore(id, nickname, passwordHash, createdAt);
    }
}
