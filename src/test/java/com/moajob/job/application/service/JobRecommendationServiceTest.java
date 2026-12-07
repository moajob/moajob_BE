package com.moajob.job.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.moajob.ai.application.port.out.AiProfile;
import com.moajob.ai.application.port.out.AiRecommendation;
import com.moajob.ai.application.port.out.AiServerPort;
import com.moajob.interest.application.port.in.FindSavedJobIdsUseCase;
import com.moajob.job.application.port.in.GetRecommendationsUseCase.Recommendations;
import com.moajob.job.domain.RecommendedJob;
import com.moajob.user.application.port.in.GetAiProfileUseCase;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class JobRecommendationServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-07T00:00:00Z");

    private final AiProfile profile = new AiProfile("환희", List.of("Java"), 0, List.of(), List.of(), List.of());
    private final GetAiProfileUseCase profiles = userId -> profile;
    private final AiServerPort ai = mock(AiServerPort.class);
    // 회원 1이 jumpit#1만 저장해 둔 상태. 넘어온 공고 id 중 저장한 것만 돌려준다.
    private final FindSavedJobIdsUseCase savedJobs = (userId, jobIds) ->
            userId == 1L && jobIds.contains("jumpit#1") ? Set.of("jumpit#1") : Set.of();
    private final JobRecommendationService service =
            new JobRecommendationService(profiles, ai, savedJobs, Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void sends_member_profile_and_maps_ai_jobs_to_domain() {
        AiRecommendation.Job aiJob = new AiRecommendation.Job("jumpit#1", "백엔드", "당근", "서울", "신입",
                "https://jumpit.example/1", "점핏", 1797242956L, 90, List.of("Java"), List.of("Kotlin"), true, 1796600000L);
        AiRecommendation.Job alwaysOpen = new AiRecommendation.Job("gh#x#2", "t", "c", null, null,
                "javascript:x", "s", 0, 40, null, null, false, 0);
        given(ai.recommend(profile, 20)).willReturn(new AiRecommendation(2, List.of(aiJob, alwaysOpen)));

        Recommendations result = service.getRecommendations(1L, 20);

        assertThat(result.baseDate()).isEqualTo(NOW);
        RecommendedJob first = result.jobs().get(0);
        assertThat(first.fitScore()).isEqualTo(90);
        assertThat(first.career()).isEqualTo("신입");
        assertThat(first.deadline()).isEqualTo(Instant.ofEpochSecond(1797242956L));
        assertThat(first.wishCompany()).isTrue();
        assertThat(first.postedAt()).isEqualTo(Instant.ofEpochSecond(1796600000L));
        RecommendedJob second = result.jobs().get(1);
        assertThat(second.deadline()).isNull();
        assertThat(second.sourceUrl()).isNull();
        assertThat(second.matchedSkills()).isEmpty();
        assertThat(second.postedAt()).isNull();
        assertThat(result.savedJobIds()).containsExactly("jumpit#1");
    }

    @Test
    void invalid_limit_never_reaches_ai_server() {
        assertThatThrownBy(() -> service.getRecommendations(1L, 0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.getRecommendations(1L, 101)).isInstanceOf(IllegalArgumentException.class);

        verify(ai, never()).recommend(any(), anyInt());
    }
}
