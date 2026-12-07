package com.moajob.company.application.service;

import com.moajob.company.application.port.in.GetReadinessSummariesUseCase;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import com.moajob.ai.application.port.out.AiCompanyOverview;
import com.moajob.ai.application.port.out.AiCompanyPlan;
import com.moajob.ai.application.port.out.AiCompanyReadiness;
import com.moajob.ai.application.port.out.AiProfile;
import com.moajob.ai.application.port.out.AiServerPort;
import com.moajob.company.application.port.out.CompanyPlanRepositoryPort;
import com.moajob.company.domain.CompanyOverview;
import com.moajob.company.domain.CompanyPlan;
import com.moajob.global.error.BusinessException;
import com.moajob.global.error.ErrorCode;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class CompanyInsightServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-07T00:00:00Z");

    private final AiProfile profile = new AiProfile("환희", List.of("Java"), 0, List.of(), List.of(), List.of("당근"));
    private final Map<Long, List<String>> wishes = new HashMap<>();
    private final Map<Long, String> resumes = new HashMap<>();
    private final Map<Long, String> portfolios = new HashMap<>();
    private final AiServerPort ai = mock(AiServerPort.class);
    private final FakePlans plans = new FakePlans();
    private final CompanyInsightService service = new CompanyInsightService(
            userId -> profile,
            userId -> wishes.getOrDefault(userId, List.of()),
            userId -> Optional.ofNullable(resumes.get(userId)),
            userId -> Optional.ofNullable(portfolios.get(userId)),
            ai, plans, Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void readiness_without_wishes_does_not_call_ai() {
        assertThat(service.getReadiness(1L)).isEmpty();
        verify(ai, never()).companyReadiness(anyList(), any());
    }

    @Test
    void readiness_sends_my_wishes_and_maps_cards() {
        wishes.put(1L, List.of("당근", "토스"));
        given(ai.companyReadiness(List.of("당근", "토스"), profile)).willReturn(new AiCompanyReadiness(List.of(
                new AiCompanyOverview("당근", 12, 9, 2, 64,
                        List.of(new AiCompanyOverview.TopSkill("AWS", 8, 0.67, true)), List.of("Kotlin"),
                        List.of(new AiCompanyOverview.SampleJob("gh#daangn#1", "백엔드", "javascript:x"))),
                new AiCompanyOverview("토스", 0, 0, 0, 0, null, null, null))));

        List<CompanyOverview> cards = service.getReadiness(1L);

        assertThat(cards).extracting(CompanyOverview::company).containsExactly("당근", "토스");
        assertThat(cards.get(0).readiness()).isEqualTo(64);
        assertThat(cards.get(0).topSkills().get(0).have()).isTrue();
        assertThat(cards.get(0).sampleJobs().get(0).url()).isNull();
        assertThat(cards.get(1).topSkills()).isEmpty();
    }

    @Test
    void readiness_summaries_keep_wish_order_with_name_new_postings_and_readiness() {
        wishes.put(1L, List.of("당근", "토스"));
        given(ai.companyReadiness(List.of("당근", "토스"), profile)).willReturn(new AiCompanyReadiness(List.of(
                new AiCompanyOverview("당근", 12, 9, 2, 64, null, null, null),
                new AiCompanyOverview("토스", 0, 0, 0, 0, null, null, null))));

        assertThat(service.getReadinessSummaries(1L)).containsExactly(
                new GetReadinessSummariesUseCase.ReadinessSummary("당근", 2, 64),
                new GetReadinessSummariesUseCase.ReadinessSummary("토스", 0, 0));
    }

    @Test
    void readiness_summaries_without_wishes_are_empty() {
        assertThat(service.getReadinessSummaries(1L)).isEmpty();
        verify(ai, never()).companyReadiness(anyList(), any());
    }

    @Test
    void plan_uses_my_stored_resume_and_portfolio_and_is_saved() {
        resumes.put(1L, "내 이력서");
        portfolios.put(1L, "내 포트폴리오");
        given(ai.companyPlan("당근", profile, "내 이력서", "내 포트폴리오")).willReturn(aiPlan());

        CompanyPlan saved = service.createPlan(1L, "  당근 ");

        assertThat(saved.id()).isNotNull();
        assertThat(saved.company()).isEqualTo("당근");
        assertThat(saved.readiness()).isEqualTo(64);
        assertThat(saved.plan().gaps().get(0).priority()).isEqualTo("high");
        assertThat(saved.plan().learningPlan().get(0).weeks()).isEqualTo(2);
        assertThat(saved.plan().portfolioTips()).isEmpty();
        assertThat(saved.createdAt()).isEqualTo(NOW);
    }

    @Test
    void plan_without_resume_sends_null_and_blank_company_is_400_before_ai() {
        given(ai.companyPlan("토스", profile, null, null)).willReturn(aiPlan());
        assertThat(service.createPlan(1L, "토스")).isNotNull();

        assertThatThrownBy(() -> service.createPlan(1L, "   "))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(ErrorCode.INVALID_REQUEST));
        verify(ai, times(1)).companyPlan(any(), any(), any(), any()); // 빈 이름은 AI까지 가지 않았다
    }

    @Test
    void someone_elses_plan_is_not_found() {
        given(ai.companyPlan(any(), any(), any(), any())).willReturn(aiPlan());
        CompanyPlan mine = service.createPlan(1L, "당근");

        assertThat(service.get(1L, mine.id()).company()).isEqualTo("당근");
        assertThatThrownBy(() -> service.get(2L, mine.id()))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(ErrorCode.NOT_FOUND));
        assertThat(service.list(2L, 0, 20).totalElements()).isZero();
        assertThat(service.list(1L, 0, 20).items()).hasSize(1);
    }

    private static AiCompanyPlan aiPlan() {
        return new AiCompanyPlan("당근", 64, List.of(new AiCompanyOverview.TopSkill("AWS", 8, 0.67, true)),
                List.of("Kotlin"), new AiCompanyPlan.Plan("요약",
                List.of(new AiCompanyPlan.Gap("Kotlin", "대부분 요구", "high")),
                List.of(new AiCompanyPlan.Step("Kotlin 기초", "내용", 2)),
                List.of("아이디어"), List.of("이력서 팁"), null));
    }

    private static class FakePlans implements CompanyPlanRepositoryPort {

        private final List<CompanyPlan> store = new ArrayList<>();

        @Override
        public CompanyPlan save(CompanyPlan p) {
            CompanyPlan saved = new CompanyPlan((long) store.size() + 1, p.userId(), p.company(), p.readiness(),
                    p.topSkills(), p.missingSkills(), p.plan(), p.createdAt());
            store.add(saved);
            return saved;
        }

        @Override
        public Optional<CompanyPlan> findById(Long id) {
            return store.stream().filter(p -> p.id().equals(id)).findFirst();
        }

        @Override
        public List<CompanyPlan> findByUserId(Long userId, int page, int size) {
            return store.stream().filter(p -> p.userId().equals(userId)).skip((long) page * size).limit(size).toList();
        }

        @Override
        public long countByUserId(Long userId) {
            return store.stream().filter(p -> p.userId().equals(userId)).count();
        }
    }
}
