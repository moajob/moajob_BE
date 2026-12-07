package com.moajob.user.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class UserTest {

    private final Instant now = Instant.parse("2026-12-07T00:00:00Z");

    @Test
    void new_user_has_no_id_until_saved() {
        User user = User.create("환희", "hash", now);

        assertThat(user.id()).isNull();
        assertThat(user.nickname()).isEqualTo("환희");
        assertThat(user.createdAt()).isEqualTo(now);
    }

    @Test
    void blank_nickname_is_rejected() {
        assertThatThrownBy(() -> User.create(" ", "hash", now))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void new_user_starts_with_empty_profile_and_can_change_it() {
        User user = User.create("환희", "hash", now);
        assertThat(user.profile()).isEqualTo(Profile.empty());

        Profile profile = new Profile(java.util.List.of("Java"), 1, java.util.List.of("백엔드"), java.util.List.of("서울"));
        user.changeProfile(profile);

        assertThat(user.profile()).isEqualTo(profile);
    }

    @Test
    void restored_user_requires_id() {
        assertThatThrownBy(() -> User.restore(null, "환희", "hash", now, Profile.empty()))
                .isInstanceOf(NullPointerException.class);
    }
}
