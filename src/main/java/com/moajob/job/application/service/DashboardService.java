package com.moajob.job.application.service;

import com.moajob.company.application.port.in.GetReadinessSummariesUseCase;
import com.moajob.job.application.port.in.GetDashboardUseCase;
import com.moajob.job.application.port.in.GetRecommendationsUseCase;
import com.moajob.job.application.port.in.GetRecommendationsUseCase.Recommendations;
import com.moajob.job.domain.RecommendedJob;
import com.moajob.user.application.port.in.GetMyInfoUseCase;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class DashboardService implements GetDashboardUseCase {

    /** 마감 임박·새 공고 계산에 쓰는 추천 범위. 추천 API의 상한과 같다. */
    static final int RECOMMENDATION_LIMIT = GetRecommendationsUseCase.MAX_LIMIT;
    static final int CARD_COUNT = 4;
    static final Duration CLOSING_WITHIN = Duration.ofDays(7);
    static final Duration NEW_WITHIN = Duration.ofDays(1);

    private final GetMyInfoUseCase getMyInfoUseCase;
    private final GetRecommendationsUseCase getRecommendationsUseCase;
    private final GetReadinessSummariesUseCase getReadinessSummariesUseCase;

    public DashboardService(GetMyInfoUseCase getMyInfoUseCase, GetRecommendationsUseCase getRecommendationsUseCase,
                            GetReadinessSummariesUseCase getReadinessSummariesUseCase) {
        this.getMyInfoUseCase = getMyInfoUseCase;
        this.getRecommendationsUseCase = getRecommendationsUseCase;
        this.getReadinessSummariesUseCase = getReadinessSummariesUseCase;
    }

    // AI 호출(추천, 준비도) 동안 DB 연결을 붙잡지 않도록 트랜잭션을 걸지 않는다.
    @Override
    public Dashboard getDashboard(Long userId) {
        String userName = getMyInfoUseCase.getMyInfo(userId).nickname();
        Recommendations recs = getRecommendationsUseCase.getRecommendations(userId, RECOMMENDATION_LIMIT);
        // 기준 시각은 추천을 계산한 시각이다. 서비스가 Clock을 따로 들고 있지 않아도 테스트에서 고정된다.
        Instant now = recs.baseDate();
        List<RecommendedJob> jobs = recs.jobs();

        List<RecommendedJob> today = jobs.stream().limit(CARD_COUNT).toList();
        List<RecommendedJob> closing = jobs.stream()
                .filter(j -> j.deadline() != null)
                .filter(j -> !j.deadline().isBefore(now) && !j.deadline().isAfter(now.plus(CLOSING_WITHIN)))
                .sorted(Comparator.comparing(RecommendedJob::deadline))
                .limit(CARD_COUNT)
                .toList();
        int newJobCount = (int) jobs.stream()
                .filter(j -> j.postedAt() != null && !j.postedAt().isBefore(now.minus(NEW_WITHIN)))
                .count();

        List<TargetCompany> targets = getReadinessSummariesUseCase.getReadinessSummaries(userId).stream()
                .map(s -> new TargetCompany(s.company(), s.newPostings(), s.readiness()))
                .toList();

        return new Dashboard(userName, newJobCount, today, closing, recs.savedJobIds(), targets);
    }
}
