package com.moajob.portfolio.application.service;

import com.moajob.ai.application.port.out.AiPortfolioReview;
import com.moajob.ai.application.port.out.AiServerPort;
import com.moajob.global.error.BusinessException;
import com.moajob.global.error.ErrorCode;
import com.moajob.portfolio.application.port.in.PortfolioReviewUseCase;
import com.moajob.portfolio.application.port.out.MyPortfolioRepositoryPort;
import com.moajob.portfolio.application.port.out.PortfolioReviewRepositoryPort;
import com.moajob.portfolio.domain.MyPortfolio;
import com.moajob.portfolio.domain.PortfolioReview;
import java.time.Clock;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PortfolioReviewService implements PortfolioReviewUseCase {

    private final AiServerPort aiServerPort;
    private final MyPortfolioRepositoryPort myPortfolioRepository;
    private final PortfolioReviewRepositoryPort reviewRepository;
    private final Clock clock;

    public PortfolioReviewService(AiServerPort aiServerPort, MyPortfolioRepositoryPort myPortfolioRepository,
                                  PortfolioReviewRepositoryPort reviewRepository, Clock clock) {
        this.aiServerPort = aiServerPort;
        this.myPortfolioRepository = myPortfolioRepository;
        this.reviewRepository = reviewRepository;
        this.clock = clock;
    }

    // Claude 호출이 수십 초 걸리므로 트랜잭션을 걸지 않는다. 저장만 짧게 한다.
    // 비싼 AI 호출 전에 입력·공고를 먼저 확인한다.
    @Override
    public PortfolioReview review(Long userId, ReviewCommand command) {
        String text = blankToNull(command.portfolioText());
        String url = blankToNull(command.portfolioUrl());
        if (text != null && text.length() > MAX_TEXT_LENGTH) {
            throw new IllegalArgumentException("portfolioText must be at most " + MAX_TEXT_LENGTH + " chars");
        }
        if (text == null && url == null) {
            text = myPortfolioRepository.findByUserId(userId)
                    .map(MyPortfolio::text)
                    .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_REQUEST,
                            "포트폴리오를 먼저 올리거나 portfolioText·portfolioUrl을 보내 주세요."));
        }
        String jobId = blankToNull(command.jobId());
        Map<String, Object> job = jobId == null ? null : aiServerPort.getJob(jobId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "공고를 찾을 수 없습니다."));

        AiPortfolioReview result = aiServerPort.reviewPortfolio(text, url, job);

        AiPortfolioReview.Scores s = result.scores();
        return reviewRepository.save(new PortfolioReview(
                null,
                userId,
                jobId,
                job == null ? null : str(job.get("title")),
                job == null ? null : str(job.get("company")),
                blankToNull(result.source()),
                new PortfolioReview.Scores(score(s.projectDescription()), score(s.techRationale()),
                        score(s.problemSolving()), score(s.documentation())),
                result.strengths(),
                result.improvements(),
                result.suggestions().stream()
                        .map(x -> new PortfolioReview.Suggestion(x.target(), x.suggestion()))
                        .toList(),
                clock.instant()));
    }

    @Override
    @Transactional(readOnly = true)
    public ReviewPage list(Long userId, int page, int size) {
        if (page < 0 || size < 1 || size > MAX_PAGE_SIZE) {
            throw new IllegalArgumentException("page >= 0, size 1.." + MAX_PAGE_SIZE);
        }
        return new ReviewPage(reviewRepository.findByUserId(userId, page, size), page, size,
                reviewRepository.countByUserId(userId));
    }

    @Override
    @Transactional(readOnly = true)
    public PortfolioReview get(Long userId, Long reviewId) {
        // 남의 피드백이면 403이 아니라 404로 답해, 그 id가 있다는 사실도 알려 주지 않는다.
        return reviewRepository.findById(reviewId)
                .filter(r -> r.isOwnedBy(userId))
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "포트폴리오 피드백을 찾을 수 없습니다."));
    }

    private static PortfolioReview.Score score(AiPortfolioReview.Score s) {
        return s == null ? null : new PortfolioReview.Score(s.score(), s.evidence());
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }

    private static String str(Object value) {
        return value == null ? "" : value.toString();
    }
}
