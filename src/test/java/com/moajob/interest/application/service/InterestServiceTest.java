package com.moajob.interest.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import com.moajob.ai.application.port.out.AiServerPort;
import com.moajob.global.error.BusinessException;
import com.moajob.global.error.ErrorCode;
import com.moajob.interest.application.port.in.InterestUseCase.SaveResult;
import com.moajob.interest.application.port.out.InterestRepositoryPort;
import com.moajob.interest.domain.InterestStatus;
import com.moajob.interest.domain.InterestedJob;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class InterestServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-07T00:00:00Z");

    private final AiServerPort ai = mock(AiServerPort.class);
    private final FakeRepository repository = new FakeRepository();
    private final InterestService service = new InterestService(ai, repository, Clock.fixed(NOW, ZoneOffset.UTC));

    // AI GET /jobs/{id}가 주는 화면용 모양(career, deadline "YYYY-MM-DD", sourceUrl)
    private static Map<String, Object> aiJob(String id, Object deadline) {
        Map<String, Object> job = new HashMap<>();
        job.put("id", id);
        job.put("title", "백엔드 개발자");
        job.put("company", "당근");
        job.put("location", "서울");
        job.put("career", "신입");
        job.put("deadline", deadline);
        job.put("source", "점핏");
        job.put("sourceUrl", "https://jumpit.example/1");
        job.put("fitScore", 77);
        return job;
    }

    @Test
    void save_copies_job_fields_and_second_save_is_a_no_op() {
        given(ai.getJob("jumpit#1")).willReturn(Optional.of(aiJob("jumpit#1", "2026-12-20")));

        SaveResult first = service.save(1L, "jumpit#1");
        SaveResult second = service.save(1L, "jumpit#1");

        assertThat(first.created()).isTrue();
        assertThat(first.interest().deadline()).isEqualTo(LocalDate.of(2026, 12, 20));
        assertThat(first.interest().career()).isEqualTo("신입");
        assertThat(first.interest().status()).isEqualTo(InterestStatus.INTERESTED);
        assertThat(second.created()).isFalse();
        verify(ai, times(1)).getJob("jumpit#1");
    }

    @Test
    void unknown_job_is_404() {
        given(ai.getJob("nope")).willReturn(Optional.empty());

        assertThatThrownBy(() -> service.save(1L, "nope"))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(ErrorCode.NOT_FOUND));
    }

    @Test
    void concurrent_duplicate_insert_returns_existing_as_not_created() {
        given(ai.getJob("jumpit#1")).willReturn(Optional.of(aiJob("jumpit#1", null)));
        repository.failNextInsertAsDuplicate = true;

        SaveResult result = service.save(1L, "jumpit#1");

        assertThat(result.created()).isFalse();
        assertThat(result.interest().jobId()).isEqualTo("jumpit#1");
    }

    @Test
    void deadline_null_or_odd_format_means_always_open() {
        assertThat(InterestService.parseDeadline(null)).isNull();
        assertThat(InterestService.parseDeadline("")).isNull();
        assertThat(InterestService.parseDeadline("상시")).isNull();
        assertThat(InterestService.parseDeadline("2026-12-20")).isEqualTo(LocalDate.of(2026, 12, 20));
    }

    @Test
    void change_status_of_unsaved_job_is_404() {
        assertThatThrownBy(() -> service.changeStatus(1L, "jumpit#1", InterestStatus.APPLIED))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(ErrorCode.NOT_FOUND));
    }

    @Test
    void change_status_and_filter_list_by_status_per_user() {
        given(ai.getJob(any())).willAnswer(inv -> Optional.of(aiJob(inv.getArgument(0), null)));
        service.save(1L, "a");
        service.save(1L, "b");
        service.save(2L, "a");

        InterestedJob changed = service.changeStatus(1L, "a", InterestStatus.APPLIED);

        assertThat(changed.status()).isEqualTo(InterestStatus.APPLIED);
        assertThat(service.list(1L, InterestStatus.APPLIED, 0, 20).items()).extracting(InterestedJob::jobId)
                .containsExactly("a");
        assertThat(service.list(1L, null, 0, 20).totalElements()).isEqualTo(2);
        assertThat(service.list(2L, InterestStatus.APPLIED, 0, 20).items()).isEmpty();
    }

    @Test
    void upcoming_excludes_applied_and_always_open_jobs() {
        given(ai.getJob("a")).willReturn(Optional.of(aiJob("a", "2026-12-10")));
        given(ai.getJob("b")).willReturn(Optional.of(aiJob("b", "2026-12-09")));
        given(ai.getJob("c")).willReturn(Optional.of(aiJob("c", null)));
        given(ai.getJob("d")).willReturn(Optional.of(aiJob("d", "2026-12-30")));
        service.save(1L, "a");
        service.save(1L, "b");
        service.save(1L, "c");
        service.save(1L, "d");
        service.changeStatus(1L, "a", InterestStatus.APPLIED);

        assertThat(service.findUpcoming(1L, LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 10)))
                .extracting(u -> u.jobId()).containsExactly("b");
    }

    @Test
    void saved_job_ids_skips_repository_for_empty_input() {
        InterestRepositoryPort mockRepo = mock(InterestRepositoryPort.class);
        InterestService s = new InterestService(ai, mockRepo, Clock.fixed(NOW, ZoneOffset.UTC));

        assertThat(s.findSavedJobIds(1L, List.of())).isEmpty();
        verify(mockRepo, never()).findSavedJobIds(any(), any());
    }

    private static class FakeRepository implements InterestRepositoryPort {

        private final List<InterestedJob> store = new ArrayList<>();
        boolean failNextInsertAsDuplicate;

        @Override
        public Optional<InterestedJob> find(Long userId, String jobId) {
            return store.stream().filter(j -> j.userId().equals(userId) && j.jobId().equals(jobId)).findFirst();
        }

        @Override
        public Optional<InterestedJob> insert(InterestedJob j) {
            InterestedJob saved = InterestedJob.restore((long) store.size() + 1, j.userId(), j.jobId(), j.title(),
                    j.company(), j.location(), j.career(), j.deadline(), j.source(), j.sourceUrl(), j.status(),
                    j.createdAt(), j.statusChangedAt());
            store.add(saved);
            if (failNextInsertAsDuplicate) { // 다른 요청이 먼저 넣은 상황을 흉내 낸다
                failNextInsertAsDuplicate = false;
                return Optional.empty();
            }
            return Optional.of(saved);
        }

        @Override
        public InterestedJob update(InterestedJob j) {
            return j;
        }

        @Override
        public void delete(Long userId, String jobId) {
            store.removeIf(j -> j.userId().equals(userId) && j.jobId().equals(jobId));
        }

        @Override
        public List<InterestedJob> findByUser(Long userId, InterestStatus status, int page, int size) {
            return store.stream().filter(j -> j.userId().equals(userId) && (status == null || j.status() == status))
                    .sorted(Comparator.comparing(InterestedJob::createdAt).reversed())
                    .skip((long) page * size).limit(size).toList();
        }

        @Override
        public long countByUser(Long userId, InterestStatus status) {
            return findByUser(userId, status, 0, Integer.MAX_VALUE).size();
        }

        @Override
        public List<InterestedJob> findUpcoming(Long userId, LocalDate from, LocalDate to) {
            return store.stream().filter(j -> j.userId().equals(userId) && j.status() != InterestStatus.APPLIED
                            && j.deadline() != null && !j.deadline().isBefore(from) && !j.deadline().isAfter(to))
                    .sorted(Comparator.comparing(InterestedJob::deadline)).toList();
        }

        @Override
        public Set<String> findSavedJobIds(Long userId, Collection<String> jobIds) {
            return store.stream().filter(j -> j.userId().equals(userId) && jobIds.contains(j.jobId()))
                    .map(InterestedJob::jobId).collect(Collectors.toSet());
        }
    }
}
