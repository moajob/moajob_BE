package com.moajob.interest.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class InterestedJobTest {

    private static final Instant NOW = Instant.parse("2026-12-07T00:00:00Z");

    @Test
    void new_interest_starts_as_interested_and_status_can_move_any_way() {
        InterestedJob job = InterestedJob.save(1L, "jumpit#1", "백엔드", "당근", null, null, null, "점핏",
                "javascript:alert(1)", NOW);

        assertThat(job.status()).isEqualTo(InterestStatus.INTERESTED);
        assertThat(job.sourceUrl()).isNull();
        assertThat(job.location()).isEmpty();

        job.changeStatus(InterestStatus.APPLIED, NOW.plusSeconds(10));
        job.changeStatus(InterestStatus.PREPARING, NOW.plusSeconds(20));
        assertThat(job.status()).isEqualTo(InterestStatus.PREPARING);
        assertThat(job.statusChangedAt()).isEqualTo(NOW.plusSeconds(20));
    }

    @Test
    void same_status_does_not_touch_changed_time() {
        InterestedJob job = InterestedJob.save(1L, "j", "t", "c", "", "", null, "", "https://x", NOW);

        job.changeStatus(InterestStatus.INTERESTED, NOW.plusSeconds(10));

        assertThat(job.statusChangedAt()).isEqualTo(NOW);
    }
}
