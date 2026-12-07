package com.moajob.interest.adapter.out.persistence;

import com.moajob.interest.application.port.out.InterestRepositoryPort;
import com.moajob.interest.domain.InterestStatus;
import com.moajob.interest.domain.InterestedJob;
import java.time.LocalDate;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

@Component
class InterestPersistenceAdapter implements InterestRepositoryPort {

    private final InterestJpaRepository jpaRepository;

    InterestPersistenceAdapter(InterestJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Optional<InterestedJob> find(Long userId, String jobId) {
        return jpaRepository.findByUserIdAndJobId(userId, jobId).map(InterestJpaEntity::toDomain);
    }

    // 이 메서드에는 트랜잭션을 걸지 않는다. saveAndFlush가 자기 트랜잭션에서 실패해야
    // 서비스가 이어서 기존 건을 새 트랜잭션으로 읽을 수 있다.
    @Override
    public Optional<InterestedJob> insert(InterestedJob interest) {
        try {
            return Optional.of(jpaRepository.saveAndFlush(InterestJpaEntity.from(interest)).toDomain());
        } catch (DataIntegrityViolationException e) {
            return Optional.empty();
        }
    }

    @Override
    public InterestedJob update(InterestedJob interest) {
        InterestJpaEntity entity = jpaRepository.findByUserIdAndJobId(interest.userId(), interest.jobId())
                .orElseThrow(() -> new IllegalStateException("interest to update does not exist"));
        entity.updateStatus(interest);
        return entity.toDomain();
    }

    @Override
    public void delete(Long userId, String jobId) {
        jpaRepository.deleteByUserIdAndJobId(userId, jobId);
    }

    @Override
    public List<InterestedJob> findByUser(Long userId, InterestStatus status, int page, int size) {
        PageRequest pageable = PageRequest.of(page, size);
        List<InterestJpaEntity> rows = status == null
                ? jpaRepository.findByUserIdOrderByCreatedAtDescIdDesc(userId, pageable)
                : jpaRepository.findByUserIdAndStatusOrderByCreatedAtDescIdDesc(userId, status, pageable);
        return rows.stream().map(InterestJpaEntity::toDomain).toList();
    }

    @Override
    public long countByUser(Long userId, InterestStatus status) {
        return status == null ? jpaRepository.countByUserId(userId) : jpaRepository.countByUserIdAndStatus(userId, status);
    }

    @Override
    public List<InterestedJob> findUpcoming(Long userId, LocalDate from, LocalDate to) {
        return jpaRepository.findUpcoming(userId, InterestStatus.APPLIED, from, to).stream()
                .map(InterestJpaEntity::toDomain)
                .toList();
    }

    @Override
    public Set<String> findSavedJobIds(Long userId, Collection<String> jobIds) {
        return new HashSet<>(jpaRepository.findJobIds(userId, jobIds));
    }
}
