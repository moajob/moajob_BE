package com.moajob.company.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class WishCompaniesTest {

    @Test
    void trims_drops_blanks_and_case_insensitive_duplicates_keeping_order() {
        WishCompanies wishes = new WishCompanies(Arrays.asList(" 토스 ", "당근", "", null, "TOSS", "toss", "토스"));

        assertThat(wishes.names()).containsExactly("토스", "당근", "TOSS");
    }

    @Test
    void more_than_ten_distinct_or_too_long_name_is_rejected() {
        List<String> eleven = new ArrayList<>(IntStream.range(0, 11).mapToObj(i -> "회사" + i).toList());

        assertThatThrownBy(() -> new WishCompanies(eleven)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new WishCompanies(List.of("가".repeat(51))))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(new WishCompanies(null).isEmpty()).isTrue();
    }
}
