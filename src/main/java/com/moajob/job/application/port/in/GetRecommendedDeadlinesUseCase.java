package com.moajob.job.application.port.in;

import java.time.Instant;
import java.util.List;

/**
 * 마감 알림(F-06)이 쓴다. 맞춤 추천 공고 중 마감 시각이 있는 것(상시 채용 제외).
 * 다른 도메인이 job의 domain을 import하지 않도록 이 포트 전용 record로 돌려준다.
 */
public interface GetRecommendedDeadlinesUseCase {

    List<JobDeadline> getRecommendedDeadlines(Long userId, int limit);

    record JobDeadline(String jobId, String title, String company, Instant deadline, String sourceUrl) {
    }
}
