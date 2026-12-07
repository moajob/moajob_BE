package com.moajob.user.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.moajob.global.error.BusinessException;
import com.moajob.global.error.ErrorCode;
import com.moajob.user.domain.User;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;

@DataJpaTest
@Import(UserPersistenceAdapter.class)
class UserPersistenceAdapterTest {

    private static final Instant NOW = Instant.parse("2026-12-07T00:00:00Z");

    @Autowired
    UserPersistenceAdapter adapter;

    @Test
    void save_assigns_id_and_round_trips_to_domain() {
        User saved = adapter.save(User.create("환희", "hash", NOW));

        assertThat(saved.id()).isNotNull();
        assertThat(saved.nickname()).isEqualTo("환희");
        assertThat(saved.createdAt()).isEqualTo(NOW);
        assertThat(adapter.existsByNickname("환희")).isTrue();
        assertThat(adapter.existsByNickname("없는사람")).isFalse();
    }

    @Autowired
    org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager em;

    @Autowired
    UserJpaRepository jpaRepository;

    @Test
    void profile_update_changes_the_same_row_and_survives_reload() {
        User saved = adapter.save(User.create("환희", "hash", NOW));
        assertThat(saved.profile()).isEqualTo(com.moajob.user.domain.Profile.empty());

        com.moajob.user.domain.Profile profile = new com.moajob.user.domain.Profile(
                java.util.List.of("Java", "Spring Boot"), 3, java.util.List.of("백엔드"), java.util.List.of("서울", "경기"));
        saved.changeProfile(profile);
        adapter.save(saved);
        em.flush();
        em.clear(); // 1차 캐시를 비워 실제 DB에서 다시 읽게 한다

        assertThat(jpaRepository.count()).isEqualTo(1);
        assertThat(adapter.findById(saved.id()).orElseThrow().profile()).isEqualTo(profile);
    }

    @Test
    void unique_constraint_violation_becomes_duplicate_nickname() {
        adapter.save(User.create("환희", "hash", NOW));

        // 서비스의 사전 확인을 지나친 동시 가입 상황을 흉내 낸다.
        assertThatThrownBy(() -> adapter.save(User.create("환희", "hash2", NOW)))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(ErrorCode.DUPLICATE_NICKNAME));
    }
}
