package com.moajob.resume.adapter.out.persistence;

import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

interface ResumeTailoringJpaRepository extends JpaRepository<ResumeTailoringJpaEntity, Long> {

    List<ResumeTailoringJpaEntity> findByUserIdOrderByCreatedAtDescIdDesc(Long userId, Pageable pageable);

    long countByUserId(Long userId);
}
