package com.moajob.resume.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.moajob.ai.application.port.out.AiProfile;
import com.moajob.ai.application.port.out.AiServerPort;
import com.moajob.ai.application.port.out.AiTailoredResume;
import com.moajob.global.error.BusinessException;
import com.moajob.global.error.ErrorCode;
import com.moajob.resume.application.port.in.ResumeTailoringQueryUseCase.TailoringPage;
import com.moajob.resume.application.port.out.MyResumeRepositoryPort;
import com.moajob.resume.application.port.out.ResumeTailoringRepositoryPort;
import com.moajob.resume.domain.MyResume;
import com.moajob.resume.domain.ResumeTailoring;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class ResumeTailoringServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-07T00:00:00Z");
    private static final Map<String, Object> JOB = Map.of("id", "jumpit#1", "title", "백엔드 개발자", "company", "당근");

    private final AiProfile profile = new AiProfile("환희", List.of("Java"), 1, List.of(), List.of(), List.of());
    private final AiServerPort ai = mock(AiServerPort.class);
    private final FakeRepository repository = new FakeRepository();
    private final MyResumeRepositoryPort myResumes = mock(MyResumeRepositoryPort.class);
    private final ResumeTailoringService service = new ResumeTailoringService(userId -> profile, ai, repository,
            myResumes, Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void tailors_with_job_and_profile_and_stores_result_with_unverified_skills_untouched() {
        given(ai.getJob("jumpit#1")).willReturn(Optional.of(JOB));
        given(ai.tailorResume(JOB, profile, "이력서")).willReturn(new AiTailoredResume("# 수정본",
                List.of(new AiTailoredResume.Change("프로젝트", "원문", "수정문", "이유")),
                List.of("Java"), List.of("Kubernetes"), List.of("Kafka")));

        ResumeTailoring saved = service.tailor(1L, "jumpit#1", "이력서");

        assertThat(saved.id()).isNotNull();
        assertThat(saved.jobTitle()).isEqualTo("백엔드 개발자");
        assertThat(saved.company()).isEqualTo("당근");
        assertThat(saved.tailoredResume()).isEqualTo("# 수정본");
        assertThat(saved.changes().get(0).after()).isEqualTo("수정문");
        assertThat(saved.unverifiedSkills()).containsExactly("Kafka");
        assertThat(saved.createdAt()).isEqualTo(NOW);
    }

    @Test
    void without_resume_text_uses_my_stored_resume() {
        given(myResumes.findByUserId(1L)).willReturn(Optional.of(new MyResume(1L, "a.pdf", "저장된 이력서", false, NOW)));
        given(ai.getJob("jumpit#1")).willReturn(Optional.of(JOB));
        given(ai.tailorResume(JOB, profile, "저장된 이력서"))
                .willReturn(new AiTailoredResume("# 수정본", null, null, null, null));

        assertThat(service.tailor(1L, "jumpit#1", "  ").tailoredResume()).isEqualTo("# 수정본");
    }

    @Test
    void without_resume_text_and_no_stored_resume_is_400_before_calling_ai() {
        given(myResumes.findByUserId(1L)).willReturn(Optional.empty());

        assertThatThrownBy(() -> service.tailor(1L, "jumpit#1", null))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(ErrorCode.INVALID_REQUEST));
        verify(ai, never()).getJob(any());
        verify(ai, never()).tailorResume(any(), any(), any());
    }

    @Test
    void unknown_job_is_404_and_llm_is_not_called() {
        given(ai.getJob("nope")).willReturn(Optional.empty());

        assertThatThrownBy(() -> service.tailor(1L, "nope", "이력서"))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(ErrorCode.NOT_FOUND));
        verify(ai, never()).tailorResume(any(), any(), any());
    }

    @Test
    void someone_elses_tailoring_is_not_found() {
        ResumeTailoring mine = repository.save(tailoring(1L, NOW));

        assertThat(service.get(1L, mine.id()).id()).isEqualTo(mine.id());
        assertThatThrownBy(() -> service.get(2L, mine.id()))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(ErrorCode.NOT_FOUND));
    }

    @Test
    void list_returns_only_my_items_newest_first_with_total() {
        repository.save(tailoring(1L, NOW.minusSeconds(20)));
        ResumeTailoring newest = repository.save(tailoring(1L, NOW));
        repository.save(tailoring(2L, NOW));

        TailoringPage page = service.list(1L, 0, 1);

        assertThat(page.items()).extracting(ResumeTailoring::id).containsExactly(newest.id());
        assertThat(page.totalElements()).isEqualTo(2);
    }

    private static ResumeTailoring tailoring(Long userId, Instant at) {
        return new ResumeTailoring(null, userId, "jumpit#1", "t", "c", "body", List.of(), List.of(), List.of(),
                List.of(), at);
    }

    private static class FakeRepository implements ResumeTailoringRepositoryPort {

        private final List<ResumeTailoring> store = new ArrayList<>();

        @Override
        public ResumeTailoring save(ResumeTailoring t) {
            ResumeTailoring saved = new ResumeTailoring((long) store.size() + 1, t.userId(), t.jobId(), t.jobTitle(),
                    t.company(), t.tailoredResume(), t.changes(), t.emphasizedSkills(), t.missingRequirements(),
                    t.unverifiedSkills(), t.createdAt());
            store.add(saved);
            return saved;
        }

        @Override
        public Optional<ResumeTailoring> findById(Long id) {
            return store.stream().filter(t -> t.id().equals(id)).findFirst();
        }

        @Override
        public List<ResumeTailoring> findByUserId(Long userId, int page, int size) {
            return store.stream().filter(t -> t.userId().equals(userId))
                    .sorted(Comparator.comparing(ResumeTailoring::createdAt).reversed())
                    .skip((long) page * size).limit(size).toList();
        }

        @Override
        public long countByUserId(Long userId) {
            return store.stream().filter(t -> t.userId().equals(userId)).count();
        }
    }
}
