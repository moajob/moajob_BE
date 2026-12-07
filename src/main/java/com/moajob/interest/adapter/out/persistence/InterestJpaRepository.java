package com.moajob.interest.adapter.out.persistence;

import com.moajob.interest.domain.InterestStatus;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface InterestJpaRepository extends JpaRepository<InterestJpaEntity, Long> {

    Optional<InterestJpaEntity> findByUserIdAndJobId(Long userId, String jobId);

    List<InterestJpaEntity> findByUserIdOrderByCreatedAtDescIdDesc(Long userId, Pageable pageable);

    List<InterestJpaEntity> findByUserIdAndStatusOrderByCreatedAtDescIdDesc(Long userId, InterestStatus status,
                                                                            Pageable pageable);

    long countByUserId(Long userId);

    long countByUserIdAndStatus(Long userId, InterestStatus status);

    @Query("select i.jobId from InterestJpaEntity i where i.userId = :userId and i.jobId in :jobIds")
    List<String> findJobIds(@Param("userId") Long userId, @Param("jobIds") Collection<String> jobIds);

    @Modifying
    @Query("delete from InterestJpaEntity i where i.userId = :userId and i.jobId = :jobId")
    int deleteByUserIdAndJobId(@Param("userId") Long userId, @Param("jobId") String jobId);
}
