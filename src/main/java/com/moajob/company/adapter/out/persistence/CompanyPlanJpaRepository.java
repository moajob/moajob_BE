package com.moajob.company.adapter.out.persistence;

import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

interface CompanyPlanJpaRepository extends JpaRepository<CompanyPlanJpaEntity, Long> {

    List<CompanyPlanJpaEntity> findByUserIdOrderByCreatedAtDescIdDesc(Long userId, Pageable pageable);

    long countByUserId(Long userId);
}
