package com.moajob.portfolio.adapter.out.persistence;

import com.moajob.portfolio.application.port.out.PortfolioReviewRepositoryPort;
import com.moajob.portfolio.domain.PortfolioReview;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

@Component
class PortfolioReviewPersistenceAdapter implements PortfolioReviewRepositoryPort {

    private final PortfolioReviewJpaRepository jpaRepository;

    PortfolioReviewPersistenceAdapter(PortfolioReviewJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public PortfolioReview save(PortfolioReview review) {
        return jpaRepository.save(PortfolioReviewJpaEntity.from(review)).toDomain();
    }

    @Override
    public Optional<PortfolioReview> findById(Long id) {
        return jpaRepository.findById(id).map(PortfolioReviewJpaEntity::toDomain);
    }

    @Override
    public List<PortfolioReview> findByUserId(Long userId, int page, int size) {
        return jpaRepository.findByUserIdOrderByCreatedAtDescIdDesc(userId, PageRequest.of(page, size)).stream()
                .map(PortfolioReviewJpaEntity::toDomain)
                .toList();
    }

    @Override
    public long countByUserId(Long userId) {
        return jpaRepository.countByUserId(userId);
    }
}
