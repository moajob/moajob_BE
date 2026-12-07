package com.moajob.job.application.service;

import com.moajob.ai.application.port.out.AiProfile;
import com.moajob.ai.application.port.out.AiServerPort;
import com.moajob.global.error.BusinessException;
import com.moajob.global.error.ErrorCode;
import com.moajob.interest.application.port.in.FindSavedJobIdsUseCase;
import com.moajob.job.application.port.in.GetJobDetailUseCase;
import com.moajob.job.domain.JobPosting;
import com.moajob.job.domain.RecommendedJob;
import com.moajob.user.application.port.in.GetAiProfileUseCase;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.stereotype.Service;

@Service
public class JobDetailService implements GetJobDetailUseCase {

    /** AI /ai/recommend의 limit 상한. 이 안에서 같은 공고를 찾아 적합도를 붙인다. */
    static final int FIT_LOOKUP_LIMIT = 200;
    static final int MAX_JOB_ID_LENGTH = 200;

    private final AiServerPort aiServerPort;
    private final GetAiProfileUseCase getAiProfileUseCase;
    private final FindSavedJobIdsUseCase findSavedJobIdsUseCase;

    public JobDetailService(AiServerPort aiServerPort, GetAiProfileUseCase getAiProfileUseCase,
                            FindSavedJobIdsUseCase findSavedJobIdsUseCase) {
        this.aiServerPort = aiServerPort;
        this.getAiProfileUseCase = getAiProfileUseCase;
        this.findSavedJobIdsUseCase = findSavedJobIdsUseCase;
    }

    // AI 호출 동안 DB 연결을 붙잡지 않도록 트랜잭션을 걸지 않는다.
    @Override
    public JobDetail getJobDetail(Long userId, String jobId) {
        if (jobId == null || jobId.isBlank() || jobId.length() > MAX_JOB_ID_LENGTH) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST, "공고 id가 올바르지 않습니다.");
        }
        Map<String, Object> job = aiServerPort.getJob(jobId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "공고를 찾을 수 없습니다."));
        JobPosting posting = toPosting(jobId, job);

        // AI의 GET /jobs/{id}는 데모 프로필로 적합도를 계산해 준다. 그 값은 이 회원의 것이 아니라 버리고,
        // 목록과 같은 점수가 나오도록 이 회원의 추천 결과에서 같은 공고를 찾는다(추천은 1초 안쪽으로 빠르다).
        AiProfile profile = getAiProfileUseCase.getAiProfile(userId);
        RecommendedJob fit = aiServerPort.recommend(profile, FIT_LOOKUP_LIMIT).jobs().stream()
                .filter(j -> jobId.equals(j.id()))
                .findFirst()
                .map(JobRecommendationService::toDomain)
                .orElse(null);

        boolean saved = findSavedJobIdsUseCase.findSavedJobIds(userId, List.of(jobId)).contains(jobId);
        return new JobDetail(posting, fit, saved);
    }

    /** AI GET /jobs/{id} 응답(moajob_AI docs/API.md, 프론트 화면용 필드)을 읽는다. 빠진 값은 비운다. */
    static JobPosting toPosting(String jobId, Map<String, Object> job) {
        return new JobPosting(
                jobId,
                text(job, "title"),
                text(job, "company"),
                text(job, "location"),
                text(job, "career"),
                date(job.get("deadline")),
                text(job, "source"),
                text(job, "sourceUrl"),
                text(job, "jobType"),
                text(job, "education"),
                text(job, "salary"),
                list(job.get("skills")),
                text(job, "description"),
                list(job.get("requirements")),
                list(job.get("preferred")),
                date(job.get("postedAt")),
                date(job.get("collectedAt")));
    }

    private static String text(Map<String, Object> job, String key) {
        Object value = job.get(key);
        return value == null ? "" : value.toString();
    }

    private static List<String> list(Object value) {
        if (!(value instanceof List<?> items)) {
            return List.of();
        }
        return items.stream().filter(Objects::nonNull).map(Object::toString).toList();
    }

    /** AI는 날짜를 "YYYY-MM-DD"(한국 날짜) 또는 null로 준다. 모양이 다르면 모르는 값으로 둔다. */
    static LocalDate date(Object value) {
        if (value == null || value.toString().isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(value.toString().strip());
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}
