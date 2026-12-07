package com.moajob.job.application.port.in;

import com.moajob.job.domain.JobPosting;
import com.moajob.job.domain.RecommendedJob;

/** F-02 공고 상세. 없는 공고면 NOT_FOUND. */
public interface GetJobDetailUseCase {

    JobDetail getJobDetail(Long userId, String jobId);

    /**
     * @param fit   이 회원의 맞춤 추천에서 찾은 같은 공고(적합도·일치 기술·희망 기업). 마감됐거나 추천 범위 밖이면 null
     * @param saved 관심 공고로 저장했는지(F-08)
     */
    record JobDetail(JobPosting posting, RecommendedJob fit, boolean saved) {
    }
}
