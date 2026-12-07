package com.moajob.portfolio.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.moajob.ai.application.port.out.AiPortfolioReview;
import com.moajob.ai.application.port.out.AiServerPort;
import com.moajob.global.error.BusinessException;
import com.moajob.global.error.ErrorCode;
import com.moajob.portfolio.application.port.in.PortfolioReviewUseCase.ReviewCommand;
import com.moajob.portfolio.application.port.out.MyPortfolioRepositoryPort;
import com.moajob.portfolio.application.port.out.PortfolioReviewRepositoryPort;
import com.moajob.portfolio.domain.MyPortfolio;
import com.moajob.portfolio.domain.PortfolioReview;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class PortfolioReviewServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-07T00:00:00Z");
    private static final Map<String, Object> JOB = Map.of("id", "jumpit#1", "title", "백엔드 개발자", "company", "당근");

    private final AiServerPort ai = mock(AiServerPort.class);
    private final MyPortfolioRepositoryPort myPortfolios = mock(MyPortfolioRepositoryPort.class);
    private final FakeReviews reviews = new FakeReviews();
    private final PortfolioReviewService service =
            new PortfolioReviewService(ai, myPortfolios, reviews, Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void text_with_target_job_is_reviewed_and_saved() {
        given(ai.getJob("jumpit#1")).willReturn(Optional.of(JOB));
        given(ai.reviewPortfolio("포트폴리오 본문", null, JOB)).willReturn(aiReview(null));

        PortfolioReview saved = service.review(1L, new ReviewCommand(" 포트폴리오 본문 ", "", "jumpit#1"));

        assertThat(saved.id()).isNotNull();
        assertThat(saved.jobTitle()).isEqualTo("백엔드 개발자");
        assertThat(saved.scores().problemSolving().score()).isEqualTo(2);
        assertThat(saved.suggestions().get(0).target()).isEqualTo("README");
        assertThat(saved.createdAt()).isEqualTo(NOW);
    }

    @Test
    void github_url_only_keeps_source_and_has_no_job() {
        given(ai.reviewPortfolio(null, "https://github.com/me/app", null)).willReturn(aiReview("me/app"));

        PortfolioReview saved = service.review(1L, new ReviewCommand(null, "https://github.com/me/app", null));

        assertThat(saved.source()).isEqualTo("me/app");
        assertThat(saved.jobId()).isNull();
        verify(ai, never()).getJob(any());
    }

    @Test
    void nothing_given_uses_my_stored_portfolio_or_400_before_ai() {
        given(myPortfolios.findByUserId(1L)).willReturn(Optional.of(new MyPortfolio(1L, "p.pdf", "저장본", false, NOW)));
        given(ai.reviewPortfolio("저장본", null, null)).willReturn(aiReview(null));
        assertThat(service.review(1L, new ReviewCommand(null, " ", null))).isNotNull();

        given(myPortfolios.findByUserId(2L)).willReturn(Optional.empty());
        assertThatThrownBy(() -> service.review(2L, new ReviewCommand(null, null, null)))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(ErrorCode.INVALID_REQUEST));
    }

    @Test
    void unknown_job_is_404_and_llm_is_not_called() {
        given(ai.getJob("nope")).willReturn(Optional.empty());

        assertThatThrownBy(() -> service.review(1L, new ReviewCommand("글", null, "nope")))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(ErrorCode.NOT_FOUND));
        verify(ai, never()).reviewPortfolio(any(), any(), any());
    }

    @Test
    void someone_elses_review_is_not_found() {
        given(ai.reviewPortfolio(any(), any(), any())).willReturn(aiReview(null));
        PortfolioReview mine = service.review(1L, new ReviewCommand("글", null, null));

        assertThat(service.get(1L, mine.id()).id()).isEqualTo(mine.id());
        assertThatThrownBy(() -> service.get(2L, mine.id()))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(ErrorCode.NOT_FOUND));
        assertThat(service.list(1L, 0, 20).totalElements()).isEqualTo(1);
        assertThat(service.list(2L, 0, 20).items()).isEmpty();
    }

    private static AiPortfolioReview aiReview(String source) {
        return new AiPortfolioReview(new AiPortfolioReview.Scores(
                new AiPortfolioReview.Score(4, "설명 근거"), new AiPortfolioReview.Score(3, "기술 근거"),
                new AiPortfolioReview.Score(2, "문제 해결 근거"), new AiPortfolioReview.Score(4, "문서 근거")),
                List.of("강점"), List.of("개선점"),
                List.of(new AiPortfolioReview.Suggestion("README", "실행 방법 추가")), source);
    }

    private static class FakeReviews implements PortfolioReviewRepositoryPort {

        private final List<PortfolioReview> store = new ArrayList<>();

        @Override
        public PortfolioReview save(PortfolioReview r) {
            PortfolioReview saved = new PortfolioReview((long) store.size() + 1, r.userId(), r.jobId(), r.jobTitle(),
                    r.company(), r.source(), r.scores(), r.strengths(), r.improvements(), r.suggestions(),
                    r.createdAt());
            store.add(saved);
            return saved;
        }

        @Override
        public Optional<PortfolioReview> findById(Long id) {
            return store.stream().filter(r -> r.id().equals(id)).findFirst();
        }

        @Override
        public List<PortfolioReview> findByUserId(Long userId, int page, int size) {
            return store.stream().filter(r -> r.userId().equals(userId)).skip((long) page * size).limit(size).toList();
        }

        @Override
        public long countByUserId(Long userId) {
            return store.stream().filter(r -> r.userId().equals(userId)).count();
        }
    }
}
