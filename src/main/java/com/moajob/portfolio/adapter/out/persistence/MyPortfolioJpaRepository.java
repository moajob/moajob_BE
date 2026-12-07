package com.moajob.portfolio.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

interface MyPortfolioJpaRepository extends JpaRepository<MyPortfolioJpaEntity, Long> {
}
