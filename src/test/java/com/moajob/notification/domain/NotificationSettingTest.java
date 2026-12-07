package com.moajob.notification.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class NotificationSettingTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 7);

    @Test
    void default_is_off_with_d3_and_d1() {
        NotificationSetting s = NotificationSetting.defaultFor(1L);

        assertThat(s.enabled()).isFalse();
        assertThat(s.email()).isNull();
        assertThat(s.daysBefore()).containsExactly(3, 1);
    }

    @Test
    void enabling_requires_a_valid_email() {
        assertThatThrownBy(() -> new NotificationSetting(1L, " ", true, List.of(3)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new NotificationSetting(1L, "not-an-email", false, List.of(3)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(new NotificationSetting(1L, " me@example.com ", true, List.of(3)).email())
                .isEqualTo("me@example.com");
    }

    @Test
    void days_are_deduplicated_sorted_and_bounded() {
        assertThat(new NotificationSetting(1L, null, false, List.of(1, 3, 1, 0)).daysBefore()).containsExactly(3, 1, 0);
        assertThatThrownBy(() -> new NotificationSetting(1L, null, false, List.of(15)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new NotificationSetting(1L, null, false, List.of(-1)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new NotificationSetting(1L, null, false, List.of(1, 2, 3, 4, 5, 6)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void due_only_on_configured_days_and_never_for_always_open() {
        NotificationSetting s = new NotificationSetting(1L, "me@example.com", true, List.of(3, 1));

        assertThat(s.dueDaysBefore(TODAY.plusDays(3), TODAY)).isEqualTo(3);
        assertThat(s.dueDaysBefore(TODAY.plusDays(1), TODAY)).isEqualTo(1);
        assertThat(s.dueDaysBefore(TODAY.plusDays(2), TODAY)).isEqualTo(-1);
        assertThat(s.dueDaysBefore(TODAY.minusDays(1), TODAY)).isEqualTo(-1);
        assertThat(s.dueDaysBefore(null, TODAY)).isEqualTo(-1);
        assertThat(s.lookAheadUntil(TODAY)).isEqualTo(TODAY.plusDays(3));
    }
}
