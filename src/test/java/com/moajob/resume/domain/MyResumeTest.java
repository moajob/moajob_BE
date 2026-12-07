package com.moajob.resume.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class MyResumeTest {

    private static final Instant NOW = Instant.parse("2026-12-07T00:00:00Z");

    @Test
    void filename_keeps_only_the_last_path_part_and_is_capped() {
        assertThat(new MyResume(1L, "C:\\fakepath\\이력서.pdf", "글", false, NOW).filename()).isEqualTo("이력서.pdf");
        assertThat(new MyResume(1L, "../../etc/이력서.pdf", "글", false, NOW).filename()).isEqualTo("이력서.pdf");
        assertThat(new MyResume(1L, "  ", "글", false, NOW).filename()).isEqualTo("resume");
        assertThat(new MyResume(1L, "a".repeat(500) + ".pdf", "글", false, NOW).filename())
                .hasSize(MyResume.MAX_FILENAME_LENGTH);
    }

    @Test
    void blank_text_is_rejected() {
        assertThatThrownBy(() -> new MyResume(1L, "a.pdf", "  ", false, NOW))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
