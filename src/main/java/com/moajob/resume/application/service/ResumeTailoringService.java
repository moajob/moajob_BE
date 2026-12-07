package com.moajob.resume.application.service;

import com.moajob.ai.application.port.out.AiProfile;
import com.moajob.ai.application.port.out.AiServerPort;
import com.moajob.ai.application.port.out.AiTailoredResume;
import com.moajob.global.error.BusinessException;
import com.moajob.global.error.ErrorCode;
import com.moajob.resume.application.port.in.ResumeTailoringQueryUseCase;
import com.moajob.resume.application.port.in.TailorResumeUseCase;
import com.moajob.resume.application.port.out.MyResumeRepositoryPort;
import com.moajob.resume.application.port.out.ResumeTailoringRepositoryPort;
import com.moajob.resume.domain.MyResume;
import com.moajob.resume.domain.ResumeTailoring;
import com.moajob.resume.domain.ResumeTailoring.ResumeChange;
import com.moajob.user.application.port.in.GetAiProfileUseCase;
import java.time.Clock;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ResumeTailoringService implements TailorResumeUseCase, ResumeTailoringQueryUseCase {

    private static final int MAX_PAGE_SIZE = 100;

    private final GetAiProfileUseCase getAiProfileUseCase;
    private final AiServerPort aiServerPort;
    private final ResumeTailoringRepositoryPort repository;
    private final MyResumeRepositoryPort myResumeRepository;
    private final Clock clock;

    public ResumeTailoringService(GetAiProfileUseCase getAiProfileUseCase, AiServerPort aiServerPort,
                                  ResumeTailoringRepositoryPort repository, MyResumeRepositoryPort myResumeRepository,
                                  Clock clock) {
        this.getAiProfileUseCase = getAiProfileUseCase;
        this.aiServerPort = aiServerPort;
        this.repository = repository;
        this.myResumeRepository = myResumeRepository;
        this.clock = clock;
    }

    // @Transactional을 걸지 않는다. AI 호출이 수십 초 걸리는 동안 DB 연결을 붙잡지 않도록, 저장만 짧게 한다.
    @Override
    public ResumeTailoring tailor(Long userId, String jobId, String resumeText) {
        String text = resolveResumeText(userId, resumeText);
        Map<String, Object> job = aiServerPort.getJob(jobId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "공고를 찾을 수 없습니다."));
        AiProfile profile = getAiProfileUseCase.getAiProfile(userId);

        AiTailoredResume result = aiServerPort.tailorResume(job, profile, text);

        return repository.save(new ResumeTailoring(
                null,
                userId,
                jobId,
                text(job.get("title")),
                text(job.get("company")),
                result.tailoredResume(),
                result.changes().stream()
                        .map(c -> new ResumeChange(c.section(), c.before(), c.after(), c.reason()))
                        .toList(),
                result.emphasizedSkills(),
                result.missingRequirements(),
                result.unverifiedSkills(),
                clock.instant()));
    }

    @Override
    @Transactional(readOnly = true)
    public TailoringPage list(Long userId, int page, int size) {
        if (page < 0 || size < 1 || size > MAX_PAGE_SIZE) {
            throw new IllegalArgumentException("page >= 0, size 1.." + MAX_PAGE_SIZE);
        }
        return new TailoringPage(repository.findByUserId(userId, page, size), page, size,
                repository.countByUserId(userId));
    }

    @Override
    @Transactional(readOnly = true)
    public ResumeTailoring get(Long userId, Long tailoringId) {
        // 남의 기록이면 403이 아니라 404로 답해, 그 id의 기록이 있다는 사실도 알려 주지 않는다.
        return repository.findById(tailoringId)
                .filter(t -> t.isOwnedBy(userId))
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "이력서 수정 기록을 찾을 수 없습니다."));
    }

    /** 이번 요청에 글을 직접 보냈으면 그것을, 아니면 저장된 내 이력서를 쓴다. 비싼 AI 호출 전에 확인한다. */
    private String resolveResumeText(Long userId, String resumeText) {
        if (resumeText != null && !resumeText.isBlank()) {
            if (resumeText.length() > MAX_RESUME_LENGTH) {
                throw new IllegalArgumentException("resumeText must be at most " + MAX_RESUME_LENGTH + " chars");
            }
            return resumeText;
        }
        return myResumeRepository.findByUserId(userId)
                .map(MyResume::text)
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_REQUEST,
                        "이력서를 먼저 올리거나 resumeText를 보내 주세요."));
    }

    private static String text(Object value) {
        return value == null ? "" : value.toString();
    }
}
