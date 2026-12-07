package com.moajob.company.application.port.out;

import com.moajob.company.domain.CompanyPlan;
import java.util.List;
import java.util.Optional;

public interface CompanyPlanRepositoryPort {

    CompanyPlan save(CompanyPlan plan);

    Optional<CompanyPlan> findById(Long id);

    /** 최신순. page는 0부터. */
    List<CompanyPlan> findByUserId(Long userId, int page, int size);

    long countByUserId(Long userId);
}
