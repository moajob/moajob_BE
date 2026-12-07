package com.moajob.interest.application.port.out;

import com.moajob.interest.domain.InterestStatus;
import com.moajob.interest.domain.InterestedJob;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface InterestRepositoryPort {

    Optional<InterestedJob> find(Long userId, String jobId);

    /** 새로 넣는다. 동시에 같은 공고가 먼저 들어가 (회원, 공고)가 겹치면 빈 값을 돌려준다. */
    Optional<InterestedJob> insert(InterestedJob interest);

    /** 이미 있는 건의 상태를 고친다. */
    InterestedJob update(InterestedJob interest);

    void delete(Long userId, String jobId);

    /** 최신 저장순. status가 null이면 전체. page는 0부터. */
    List<InterestedJob> findByUser(Long userId, InterestStatus status, int page, int size);

    long countByUser(Long userId, InterestStatus status);

    Set<String> findSavedJobIds(Long userId, Collection<String> jobIds);

    /** 지원 완료가 아니고 마감일이 [from, to] 안에 있는 것. 마감일 순. */
    List<InterestedJob> findUpcoming(Long userId, LocalDate from, LocalDate to);
}
