package com.moajob.interest.application.port.in;

import com.moajob.interest.domain.InterestStatus;
import com.moajob.interest.domain.InterestedJob;
import java.util.List;

/** F-08 관심 공고. 회원당 공고 하나에 한 건이라 jobId로 다룬다. userId는 토큰에서만 받는다. */
public interface InterestUseCase {

    int MAX_PAGE_SIZE = 100;

    /** 이미 저장돼 있으면 그대로 돌려준다(같은 버튼을 두 번 눌러도 결과가 같다). 없는 공고면 NOT_FOUND. */
    SaveResult save(Long userId, String jobId);

    /** 없어도 오류 없이 끝난다. */
    void remove(Long userId, String jobId);

    /** 저장하지 않은 공고면 NOT_FOUND. */
    InterestedJob changeStatus(Long userId, String jobId, InterestStatus status);

    /** status가 null이면 전체. 최신 저장순. */
    InterestPage list(Long userId, InterestStatus status, int page, int size);

    record SaveResult(InterestedJob interest, boolean created) {
    }

    record InterestPage(List<InterestedJob> items, int page, int size, long totalElements) {
    }
}
