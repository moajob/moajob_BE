package com.moajob.user.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class ProfileTest {

    @Test
    void trims_drops_blanks_and_removes_case_insensitive_duplicates_keeping_first() {
        Profile p = new Profile(Arrays.asList(" Java ", "java", "", null, "Spring"), 1, null, List.of("서울"));

        assertThat(p.skills()).containsExactly("Java", "Spring");
        assertThat(p.desiredRoles()).isEmpty();
        assertThat(p.locations()).containsExactly("서울");
    }

    @Test
    void years_must_be_between_0_and_50() {
        assertThatThrownBy(() -> new Profile(List.of(), -1, List.of(), List.of()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Profile(List.of(), 51, List.of(), List.of()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void too_many_or_too_long_items_are_rejected() {
        List<String> many = new ArrayList<>(IntStream.rangeClosed(1, 31).mapToObj(i -> "s" + i).toList());
        assertThatThrownBy(() -> new Profile(many, 0, List.of(), List.of()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Profile(List.of("x".repeat(51)), 0, List.of(), List.of()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void lists_are_immutable() {
        Profile p = new Profile(new ArrayList<>(List.of("Java")), 0, List.of(), List.of());

        assertThatThrownBy(() -> p.skills().add("Go")).isInstanceOf(UnsupportedOperationException.class);
    }
}
