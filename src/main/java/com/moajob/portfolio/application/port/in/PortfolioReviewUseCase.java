package com.moajob.portfolio.application.port.in;

import com.moajob.portfolio.domain.PortfolioReview;
import java.util.List;

/**
 * F-05 포트폴리오 피드백. 만들기는 Claude를 불러 수십 초 걸린다(응답 방식 결정 전이라 동기로 기다린다).
 */
public interface PortfolioReviewUseCase {

    int MAX_TEXT_LENGTH = 30_000;
    int MAX_PAGE_SIZE = 100;

    /**
     * portfolioText·portfolioUrl이 둘 다 비어 있으면 올려 둔 내 포트폴리오를 쓴다. 그것도 없으면 INVALID_REQUEST.
     * jobId를 주면 그 공고 기준으로 평가한다(없는 공고면 NOT_FOUND).
     */
    PortfolioReview review(Long userId, ReviewCommand command);

    ReviewPage list(Long userId, int page, int size);

    /** 없거나 남의 것이면 NOT_FOUND. */
    PortfolioReview get(Long userId, Long reviewId);

    record ReviewCommand(String portfolioText, String portfolioUrl, String jobId) {
    }

    record ReviewPage(List<PortfolioReview> items, int page, int size, long totalElements) {
    }
}
