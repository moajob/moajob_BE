package com.moajob.job.application.port.in;

import com.moajob.job.domain.RecommendedJob;
import java.time.Instant;
import java.util.List;
import java.util.Set;

/** F-03 로그인 회원의 프로필로 맞춤 공고를 고른다. 희망 기업 공고가 위로 온다. */
public interface GetRecommendationsUseCase {

    int MAX_LIMIT = 100;

    Recommendations getRecommendations(Long userId, int limit);

    /** baseDate: 추천을 계산한 시각. 공고는 하루 한 번(03:00 KST) 수집되므로 화면에 기준 시각으로 보여 준다. */
    /** savedJobIds: jobs 중 회원이 관심 공고로 저장한 것(F-08). 저장 여부는 회원마다 달라 공고 자체가 아니라 여기에 둔다. */
    record Recommendations(Instant baseDate, List<RecommendedJob> jobs, Set<String> savedJobIds) {
    }
}
