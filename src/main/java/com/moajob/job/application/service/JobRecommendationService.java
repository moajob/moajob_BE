package com.moajob.job.application.service;

import com.moajob.ai.application.port.out.AiProfile;
import com.moajob.ai.application.port.out.AiRecommendation;
import com.moajob.ai.application.port.out.AiServerPort;
import com.moajob.interest.application.port.in.FindSavedJobIdsUseCase;
import com.moajob.job.application.port.in.GetRecommendationsUseCase;
import com.moajob.job.application.port.in.GetRecommendedDeadlinesUseCase;
import com.moajob.job.domain.RecommendedJob;
import com.moajob.user.application.port.in.GetAiProfileUseCase;
import java.time.Clock;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;

@Service
public class JobRecommendationService implements GetRecommendationsUseCase, GetRecommendedDeadlinesUseCase {

    private final GetAiProfileUseCase getAiProfileUseCase;
    private final AiServerPort aiServerPort;
    private final FindSavedJobIdsUseCase findSavedJobIdsUseCase;
    private final Clock clock;

    public JobRecommendationService(GetAiProfileUseCase getAiProfileUseCase, AiServerPort aiServerPort,
                                    FindSavedJobIdsUseCase findSavedJobIdsUseCase, Clock clock) {
        this.getAiProfileUseCase = getAiProfileUseCase;
        this.aiServerPort = aiServerPort;
        this.findSavedJobIdsUseCase = findSavedJobIdsUseCase;
        this.clock = clock;
    }

    // @Transactional을 걸지 않는다. 프로필 조회는 user 쪽에서 짧게 끝나고, AI 호출 동안 DB 연결을 붙잡지 않기 위해서다.
    @Override
    public Recommendations getRecommendations(Long userId, int limit) {
        if (limit < 1 || limit > MAX_LIMIT) {
            throw new IllegalArgumentException("limit must be 1.." + MAX_LIMIT);
        }
        AiProfile profile = getAiProfileUseCase.getAiProfile(userId);
        AiRecommendation result = aiServerPort.recommend(profile, limit);
        List<RecommendedJob> jobs = result.jobs().stream().map(JobRecommendationService::toDomain).toList();
        Set<String> saved = findSavedJobIdsUseCase.findSavedJobIds(userId, jobs.stream().map(RecommendedJob::id).toList());
        return new Recommendations(clock.instant(), jobs, saved);
    }

    @Override
    public List<JobDeadline> getRecommendedDeadlines(Long userId, int limit) {
        return getRecommendations(userId, limit).jobs().stream()
                .filter(j -> j.deadline() != null)
                .map(j -> new JobDeadline(j.id(), j.title(), j.company(), j.deadline(), j.sourceUrl()))
                .toList();
    }

    /** 공고 상세(JobDetailService)도 같은 변환을 쓴다. */
    static RecommendedJob toDomain(AiRecommendation.Job job) {
        return new RecommendedJob(
                job.id(),
                job.title(),
                job.company(),
                job.location(),
                job.experience(),
                RecommendedJob.deadlineFromEpochSeconds(job.expiresAt()),
                job.source(),
                RecommendedJob.safeSourceUrl(job.url()),
                job.score(),
                job.matchedSkills(),
                job.missingSkills(),
                job.wishCompany(),
                RecommendedJob.fromEpochSeconds(job.postedAt()));
    }
}
