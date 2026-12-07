package com.moajob.portfolio.application.port.out;

import com.moajob.portfolio.domain.PortfolioReview;
import java.util.List;
import java.util.Optional;

public interface PortfolioReviewRepositoryPort {

    PortfolioReview save(PortfolioReview review);

    Optional<PortfolioReview> findById(Long id);

    /** 최신순. page는 0부터. */
    List<PortfolioReview> findByUserId(Long userId, int page, int size);

    long countByUserId(Long userId);
}
