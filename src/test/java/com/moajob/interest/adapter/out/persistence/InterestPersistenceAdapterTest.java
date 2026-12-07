package com.moajob.interest.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.moajob.interest.domain.InterestStatus;
import com.moajob.interest.domain.InterestedJob;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@DataJpaTest
@Import(InterestPersistenceAdapter.class)
class InterestPersistenceAdapterTest {

    private static final Instant NOW = Instant.parse("2026-12-07T00:00:00Z");

    @Autowired
    InterestPersistenceAdapter adapter;

    @Autowired
    InterestJpaRepository jpaRepository;

    @Autowired
    TestEntityManager em;

    private static InterestedJob job(Long userId, String jobId, Instant at) {
        return InterestedJob.save(userId, jobId, "백엔드", "당근", "서울", "신입", LocalDate.of(2026, 12, 20), "점핏",
                "https://jumpit.example/1", at);
    }

    @Test
    void insert_round_trips_and_status_update_persists() {
        adapter.insert(job(1L, "jumpit#1", NOW)).orElseThrow();
        em.flush();
        em.clear();

        InterestedJob loaded = adapter.find(1L, "jumpit#1").orElseThrow();
        assertThat(loaded.deadline()).isEqualTo(LocalDate.of(2026, 12, 20));
        loaded.changeStatus(InterestStatus.PREPARING, NOW.plusSeconds(5));
        adapter.update(loaded);
        em.flush();
        em.clear();

        assertThat(adapter.find(1L, "jumpit#1").orElseThrow().status()).isEqualTo(InterestStatus.PREPARING);
        assertThat(jpaRepository.count()).isEqualTo(1);
    }

    @Test
    void list_filters_by_user_and_status_newest_first_and_finds_saved_ids() {
        adapter.insert(job(1L, "a", NOW.minusSeconds(20)));
        adapter.insert(job(1L, "b", NOW));
        adapter.insert(job(2L, "c", NOW));
        InterestedJob a = adapter.find(1L, "a").orElseThrow();
        a.changeStatus(InterestStatus.APPLIED, NOW);
        adapter.update(a);
        em.flush();

        assertThat(adapter.findByUser(1L, null, 0, 10)).extracting(InterestedJob::jobId).containsExactly("b", "a");
        assertThat(adapter.findByUser(1L, InterestStatus.APPLIED, 0, 10)).extracting(InterestedJob::jobId)
                .containsExactly("a");
        assertThat(adapter.countByUser(1L, InterestStatus.INTERESTED)).isEqualTo(1);
        assertThat(adapter.findSavedJobIds(1L, List.of("a", "c", "zzz"))).containsExactly("a");
    }

    @Test
    void upcoming_query_filters_status_range_and_user_ordered_by_deadline() {
        adapter.insert(InterestedJob.save(1L, "late", "t", "c", "", "", LocalDate.of(2026, 12, 10), "", null, NOW));
        adapter.insert(InterestedJob.save(1L, "soon", "t", "c", "", "", LocalDate.of(2026, 12, 8), "", null, NOW));
        adapter.insert(InterestedJob.save(1L, "open", "t", "c", "", "", null, "", null, NOW));
        adapter.insert(InterestedJob.save(1L, "far", "t", "c", "", "", LocalDate.of(2026, 12, 31), "", null, NOW));
        adapter.insert(InterestedJob.save(1L, "done", "t", "c", "", "", LocalDate.of(2026, 12, 9), "", null, NOW));
        adapter.insert(InterestedJob.save(2L, "other", "t", "c", "", "", LocalDate.of(2026, 12, 9), "", null, NOW));
        InterestedJob done = adapter.find(1L, "done").orElseThrow();
        done.changeStatus(InterestStatus.APPLIED, NOW);
        adapter.update(done);
        em.flush();

        assertThat(adapter.findUpcoming(1L, LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 10)))
                .extracting(InterestedJob::jobId).containsExactly("soon", "late");
    }

    @Test
    void delete_removes_only_my_row() {
        adapter.insert(job(1L, "a", NOW));
        adapter.insert(job(2L, "a", NOW));

        adapter.delete(1L, "a");
        adapter.delete(1L, "a");
        em.clear();

        assertThat(adapter.find(1L, "a")).isEmpty();
        assertThat(adapter.find(2L, "a")).isPresent();
    }

    // 유니크 제약 위반은 트랜잭션을 깨뜨리므로 테스트 트랜잭션 밖에서 확인한다.
    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void duplicate_insert_returns_empty_instead_of_throwing() {
        try {
            assertThat(adapter.insert(job(9L, "dup", NOW))).isPresent();
            assertThat(adapter.insert(job(9L, "dup", NOW))).isEmpty();
            assertThat(adapter.find(9L, "dup")).isPresent();
        } finally {
            jpaRepository.deleteAll();
        }
    }
}
