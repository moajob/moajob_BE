package com.moajob.resume.adapter.out.persistence;

import com.moajob.resume.application.port.out.ResumeTailoringRepositoryPort;
import com.moajob.resume.domain.ResumeTailoring;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

@Component
class ResumeTailoringPersistenceAdapter implements ResumeTailoringRepositoryPort {

    private final ResumeTailoringJpaRepository jpaRepository;

    ResumeTailoringPersistenceAdapter(ResumeTailoringJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public ResumeTailoring save(ResumeTailoring tailoring) {
        return jpaRepository.save(ResumeTailoringJpaEntity.from(tailoring)).toDomain();
    }

    @Override
    public Optional<ResumeTailoring> findById(Long id) {
        return jpaRepository.findById(id).map(ResumeTailoringJpaEntity::toDomain);
    }

    @Override
    public List<ResumeTailoring> findByUserId(Long userId, int page, int size) {
        return jpaRepository.findByUserIdOrderByCreatedAtDescIdDesc(userId, PageRequest.of(page, size)).stream()
                .map(ResumeTailoringJpaEntity::toDomain)
                .toList();
    }

    @Override
    public long countByUserId(Long userId) {
        return jpaRepository.countByUserId(userId);
    }
}
