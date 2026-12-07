package com.moajob.job.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class RecommendedJobTest {

    @Test
    void zero_expiry_means_always_open() {
        assertThat(RecommendedJob.deadlineFromEpochSeconds(0)).isNull();
        assertThat(RecommendedJob.deadlineFromEpochSeconds(-1)).isNull();
    }

    @Test
    void positive_expiry_is_unix_seconds() {
        assertThat(RecommendedJob.deadlineFromEpochSeconds(1797242956L))
                .isEqualTo(Instant.ofEpochSecond(1797242956L));
    }

    @Test
    void only_http_urls_are_kept_as_links() {
        assertThat(RecommendedJob.safeSourceUrl("https://jumpit.example/1")).isEqualTo("https://jumpit.example/1");
        assertThat(RecommendedJob.safeSourceUrl(" HTTP://a.example ")).isEqualTo("HTTP://a.example");
        assertThat(RecommendedJob.safeSourceUrl("javascript:alert(1)")).isNull();
        assertThat(RecommendedJob.safeSourceUrl("/jobs/1")).isNull();
        assertThat(RecommendedJob.safeSourceUrl(null)).isNull();
    }
}
