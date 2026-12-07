package com.moajob.job.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.moajob.ai.application.port.out.AiProfile;
import com.moajob.ai.application.port.out.AiRecommendation;
import com.moajob.ai.application.port.out.AiServerPort;
import com.moajob.global.error.BusinessException;
import com.moajob.global.error.ErrorCode;
import com.moajob.interest.application.port.in.FindSavedJobIdsUseCase;
import com.moajob.job.application.port.in.GetJobDetailUseCase.JobDetail;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class JobDetailServiceTest {

    private final AiProfile profile = new AiProfile("환희", List.of("Java"), 0, List.of(), List.of(), List.of());
    private final AiServerPort ai = mock(AiServerPort.class);
    // 회원 1이 jumpit#1을 저장해 둔 상태
    private final FindSavedJobIdsUseCase savedJobs = (userId, jobIds) ->
            userId == 1L && jobIds.contains("jumpit#1") ? Set.of("jumpit#1") : Set.of();
    private final JobDetailService service = new JobDetailService(ai, userId -> profile, savedJobs);

    /** moajob_AI GET /jobs/{id} 응답 모양(프론트 화면용 필드). 적합도는 AI의 데모 프로필 기준이다. */
    private static Map<String, Object> aiJob() {
        Map<String, Object> job = new HashMap<>();
        job.put("id", "jumpit#1");
        job.put("company", "당근");
        job.put("title", "백엔드 개발자");
        job.put("fitScore", 12);
        job.put("matchedSkills", List.of("Python"));
        job.put("location", "서울");
        job.put("career", "신입");
        job.put("deadline", "2026-12-20");
        job.put("source", "점핏");
        job.put("sourceUrl", "https://jumpit.example/1");
        job.put("jobType", "정규직");
        job.put("skills", Arrays.asList("Java", null, "Kotlin"));
        job.put("description", "본문");
        job.put("requirements", List.of("Spring 경험"));
        job.put("preferred", null);
        job.put("postedAt", "2026-12-01");
        job.put("collectedAt", "not-a-date");
        return job;
    }

    private static AiRecommendation.Job recommended(String id, int score) {
        return new AiRecommendation.Job(id, "백엔드 개발자", "당근", "서울", "신입", "https://jumpit.example/1", "점핏",
                1797242956L, score, List.of("Java"), List.of("Kotlin"), true, 1796600000L);
    }

    @Test
    void detail_takes_body_from_ai_and_fit_from_my_recommendations_not_demo_profile() {
        given(ai.getJob("jumpit#1")).willReturn(Optional.of(aiJob()));
        given(ai.recommend(profile, JobDetailService.FIT_LOOKUP_LIMIT))
                .willReturn(new AiRecommendation(2, List.of(recommended("other#9", 99), recommended("jumpit#1", 85))));

        JobDetail detail = service.getJobDetail(1L, "jumpit#1");

        assertThat(detail.posting().title()).isEqualTo("백엔드 개발자");
        assertThat(detail.posting().deadline()).isEqualTo(LocalDate.of(2026, 12, 20));
        assertThat(detail.posting().skills()).containsExactly("Java", "Kotlin");
        assertThat(detail.posting().preferred()).isEmpty();
        assertThat(detail.posting().postedAt()).isEqualTo(LocalDate.of(2026, 12, 1));
        assertThat(detail.posting().collectedAt()).isNull();
        assertThat(detail.posting().education()).isEmpty();
        assertThat(detail.fit().fitScore()).isEqualTo(85);
        assertThat(detail.fit().matchedSkills()).containsExactly("Java");
        assertThat(detail.fit().wishCompany()).isTrue();
        assertThat(detail.fit().postedAt()).isEqualTo(Instant.ofEpochSecond(1796600000L));
        assertThat(detail.saved()).isTrue();
    }

    @Test
    void job_outside_my_recommendations_has_no_fit() {
        given(ai.getJob("jumpit#1")).willReturn(Optional.of(aiJob()));
        given(ai.recommend(profile, JobDetailService.FIT_LOOKUP_LIMIT))
                .willReturn(new AiRecommendation(1, List.of(recommended("other#9", 99))));

        JobDetail detail = service.getJobDetail(2L, "jumpit#1");

        assertThat(detail.fit()).isNull();
        assertThat(detail.saved()).isFalse();
    }

    @Test
    void unknown_job_is_not_found_and_skips_recommendation() {
        given(ai.getJob("nope#1")).willReturn(Optional.empty());

        assertThatThrownBy(() -> service.getJobDetail(1L, "nope#1"))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(ErrorCode.NOT_FOUND));
        verify(ai, never()).recommend(any(), anyInt());
    }

    @Test
    void blank_or_too_long_id_never_reaches_ai() {
        assertThatThrownBy(() -> service.getJobDetail(1L, " ")).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> service.getJobDetail(1L, "x".repeat(201))).isInstanceOf(BusinessException.class);
        verify(ai, never()).getJob(anyString());
    }
}
