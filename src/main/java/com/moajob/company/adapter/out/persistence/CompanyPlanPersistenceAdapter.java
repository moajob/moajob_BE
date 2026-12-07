package com.moajob.company.adapter.out.persistence;

import com.moajob.company.application.port.out.CompanyPlanRepositoryPort;
import com.moajob.company.domain.CompanyPlan;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

@Component
class CompanyPlanPersistenceAdapter implements CompanyPlanRepositoryPort {

    private final CompanyPlanJpaRepository jpaRepository;

    CompanyPlanPersistenceAdapter(CompanyPlanJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public CompanyPlan save(CompanyPlan plan) {
        return jpaRepository.save(CompanyPlanJpaEntity.from(plan)).toDomain();
    }

    @Override
    public Optional<CompanyPlan> findById(Long id) {
        return jpaRepository.findById(id).map(CompanyPlanJpaEntity::toDomain);
    }

    @Override
    public List<CompanyPlan> findByUserId(Long userId, int page, int size) {
        return jpaRepository.findByUserIdOrderByCreatedAtDescIdDesc(userId, PageRequest.of(page, size)).stream()
                .map(CompanyPlanJpaEntity::toDomain)
                .toList();
    }

    @Override
    public long countByUserId(Long userId) {
        return jpaRepository.countByUserId(userId);
    }
}
