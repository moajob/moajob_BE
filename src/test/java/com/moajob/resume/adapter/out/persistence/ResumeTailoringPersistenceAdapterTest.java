package com.moajob.resume.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.moajob.resume.domain.ResumeTailoring;
import com.moajob.resume.domain.ResumeTailoring.ResumeChange;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.context.annotation.Import;

@DataJpaTest
@Import(ResumeTailoringPersistenceAdapter.class)
class ResumeTailoringPersistenceAdapterTest {

    private static final Instant NOW = Instant.parse("2026-12-07T00:00:00Z");

    @Autowired
    ResumeTailoringPersistenceAdapter adapter;

    @Autowired
    TestEntityManager em;

    @Test
    void long_resume_and_json_lists_round_trip_through_the_database() {
        String longResume = "가".repeat(30_000); // 이력서 최대 길이 수준의 본문도 잘리지 않아야 한다
        ResumeTailoring saved = adapter.save(new ResumeTailoring(null, 1L, "jumpit#1", "백엔드", "당근", longResume,
                List.of(new ResumeChange("프로젝트", "원문 \"따옴표\"", "수정문", "이유")),
                List.of("Java"), List.of("Kubernetes"), List.of("Kafka"), NOW));
        em.flush();
        em.clear();

        ResumeTailoring loaded = adapter.findById(saved.id()).orElseThrow();

        assertThat(loaded.tailoredResume()).hasSize(30_000);
        assertThat(loaded.changes()).containsExactly(new ResumeChange("프로젝트", "원문 \"따옴표\"", "수정문", "이유"));
        assertThat(loaded.unverifiedSkills()).containsExactly("Kafka");
        assertThat(loaded.createdAt()).isEqualTo(NOW);
    }

    @Test
    void list_is_per_user_newest_first_and_paged() {
        ResumeTailoring old = adapter.save(item(1L, NOW.minusSeconds(60)));
        ResumeTailoring mid = adapter.save(item(1L, NOW.minusSeconds(30)));
        ResumeTailoring newest = adapter.save(item(1L, NOW));
        adapter.save(item(2L, NOW));

        assertThat(adapter.findByUserId(1L, 0, 2)).extracting(ResumeTailoring::id)
                .containsExactly(newest.id(), mid.id());
        assertThat(adapter.findByUserId(1L, 1, 2)).extracting(ResumeTailoring::id).containsExactly(old.id());
        assertThat(adapter.countByUserId(1L)).isEqualTo(3);
    }

    private static ResumeTailoring item(Long userId, Instant at) {
        return new ResumeTailoring(null, userId, "jumpit#1", "t", "c", "body", List.of(), List.of(), List.of(),
                List.of(), at);
    }
}
