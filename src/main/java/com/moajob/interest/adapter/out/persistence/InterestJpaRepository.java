package com.moajob.interest.adapter.out.persistence;

import com.moajob.interest.domain.InterestStatus;
import java.time.LocalDate;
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

    @Query("select i from InterestJpaEntity i where i.userId = :userId and i.status <> :excluded"
            + " and i.deadline between :from and :to order by i.deadline asc, i.id asc")
    List<InterestJpaEntity> findUpcoming(@Param("userId") Long userId, @Param("excluded") InterestStatus excluded,
                                         @Param("from") LocalDate from, @Param("to") LocalDate to);

    @Modifying
    @Query("delete from InterestJpaEntity i where i.userId = :userId and i.jobId = :jobId")
    int deleteByUserIdAndJobId(@Param("userId") Long userId, @Param("jobId") String jobId);
}
