package com.moajob.portfolio.adapter.out.persistence;

import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

interface PortfolioReviewJpaRepository extends JpaRepository<PortfolioReviewJpaEntity, Long> {

    List<PortfolioReviewJpaEntity> findByUserIdOrderByCreatedAtDescIdDesc(Long userId, Pageable pageable);

    long countByUserId(Long userId);
}
