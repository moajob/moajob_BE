package com.moajob.portfolio.adapter.in.web;

import com.moajob.portfolio.application.port.in.PortfolioReviewUseCase;
import com.moajob.portfolio.application.port.in.PortfolioReviewUseCase.ReviewCommand;
import com.moajob.portfolio.application.port.in.PortfolioReviewUseCase.ReviewPage;
import com.moajob.portfolio.domain.PortfolioReview;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/portfolios/reviews")
class PortfolioReviewController {

    private final PortfolioReviewUseCase reviewUseCase;

    PortfolioReviewController(PortfolioReviewUseCase reviewUseCase) {
        this.reviewUseCase = reviewUseCase;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    ReviewDetail review(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ReviewRequest request) {
        return ReviewDetail.from(reviewUseCase.review(userId(jwt),
                new ReviewCommand(request.portfolioText(), request.portfolioUrl(), request.jobId())));
    }

    @GetMapping
    ReviewList list(@AuthenticationPrincipal Jwt jwt,
                    @RequestParam(defaultValue = "0") @Min(0) int page,
                    @RequestParam(defaultValue = "20") @Min(1) @Max(PortfolioReviewUseCase.MAX_PAGE_SIZE) int size) {
        return ReviewList.from(reviewUseCase.list(userId(jwt), page, size));
    }

    @GetMapping("/{id}")
    ReviewDetail get(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return ReviewDetail.from(reviewUseCase.get(userId(jwt), id));
    }

    private static Long userId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }

    /**
     * 모두 선택. portfolioText·portfolioUrl이 둘 다 비면 올려 둔 내 포트폴리오를 쓴다.
     * AI는 공개 GitHub 주소만 읽을 수 있어, 다른 주소는 AI까지 보내지 않고 여기서 400으로 막는다.
     */
    record ReviewRequest(
            @Size(max = PortfolioReviewUseCase.MAX_TEXT_LENGTH) String portfolioText,
            @Size(max = 300)
            @Pattern(regexp = "^(\\s*|https?://(www\\.)?github\\.com/\\S+)$",
                    message = "공개 GitHub 주소(https://github.com/아이디/저장소)만 쓸 수 있습니다.")
            String portfolioUrl,
            @Size(max = 200) String jobId) {
    }

    record ReviewDetail(
            Long id,
            String jobId,
            String jobTitle,
            String company,
            String source,
            PortfolioReview.Scores scores,
            double averageScore,
            List<String> strengths,
            List<String> improvements,
            List<PortfolioReview.Suggestion> suggestions,
            Instant createdAt) {

        static ReviewDetail from(PortfolioReview r) {
            return new ReviewDetail(r.id(), r.jobId(), r.jobTitle(), r.company(), r.source(), r.scores(),
                    r.scores().average(), r.strengths(), r.improvements(), r.suggestions(), r.createdAt());
        }
    }

    /** 목록에는 근거·제안(포트폴리오 내용이 인용됨)을 내리지 않는다. */
    record ReviewSummary(Long id, String jobTitle, String company, String source, double averageScore,
                         Instant createdAt) {

        static ReviewSummary from(PortfolioReview r) {
            return new ReviewSummary(r.id(), r.jobTitle(), r.company(), r.source(), r.scores().average(),
                    r.createdAt());
        }
    }

    record ReviewList(List<ReviewSummary> items, int page, int size, long totalElements) {

        static ReviewList from(ReviewPage p) {
            return new ReviewList(p.items().stream().map(ReviewSummary::from).toList(), p.page(), p.size(),
                    p.totalElements());
        }
    }
}
