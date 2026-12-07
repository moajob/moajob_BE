package com.moajob.job.adapter.in.web;

import com.moajob.job.application.port.in.GetJobDetailUseCase;
import com.moajob.job.application.port.in.GetJobDetailUseCase.JobDetail;
import com.moajob.job.application.port.in.GetRecommendationsUseCase;
import com.moajob.job.application.port.in.GetRecommendationsUseCase.Recommendations;
import com.moajob.job.domain.JobPosting;
import com.moajob.job.domain.RecommendedJob;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/jobs")
class JobController {

    private final GetRecommendationsUseCase getRecommendationsUseCase;
    private final GetJobDetailUseCase getJobDetailUseCase;

    JobController(GetRecommendationsUseCase getRecommendationsUseCase, GetJobDetailUseCase getJobDetailUseCase) {
        this.getRecommendationsUseCase = getRecommendationsUseCase;
        this.getJobDetailUseCase = getJobDetailUseCase;
    }

    @GetMapping("/recommendations")
    RecommendationResponse recommendations(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "20") @Min(1) @Max(GetRecommendationsUseCase.MAX_LIMIT) int limit) {
        Long userId = Long.valueOf(jwt.getSubject());
        return RecommendationResponse.from(getRecommendationsUseCase.getRecommendations(userId, limit));
    }

    /** 공고 id에 '#'이 있어 FE는 encodeURIComponent로 넣는다(jumpit#1 → jumpit%231). */
    @GetMapping("/{jobId}")
    JobDetailResponse detail(@AuthenticationPrincipal Jwt jwt, @PathVariable @Size(max = 200) String jobId) {
        return JobDetailResponse.from(getJobDetailUseCase.getJobDetail(Long.valueOf(jwt.getSubject()), jobId));
    }

    /** 필드 이름은 FE(moajob_FE src/api/dto.ts)의 RecommendationDto·JobDto에 맞췄다. */
    record RecommendationResponse(Instant baseDate, List<JobResponse> jobs) {

        static RecommendationResponse from(Recommendations r) {
            return new RecommendationResponse(r.baseDate(), r.jobs().stream()
                    .map(j -> JobResponse.from(j, r.savedJobIds().contains(j.id())))
                    .toList());
        }
    }

    record JobResponse(
            String id,
            String company,
            String title,
            int fitScore,
            List<String> matchedSkills,
            List<String> missingSkills,
            String location,
            String career,
            Instant deadline,
            String source,
            String sourceUrl,
            boolean wishCompany,
            boolean saved) {

        static JobResponse from(RecommendedJob j, boolean saved) {
            return new JobResponse(j.id(), j.company(), j.title(), j.fitScore(), j.matchedSkills(),
                    j.missingSkills(), j.location(), j.career(), j.deadline(), j.source(), j.sourceUrl(),
                    j.wishCompany(), saved);
        }
    }

    /**
     * FE의 JobDetailDto에 맞췄다. fitScore가 null이면 이 회원의 추천 범위 밖(마감 등)이라 적합도를 모른다는 뜻이다.
     * deadline·postedAt·collectedAt은 한국 날짜(YYYY-MM-DD)다. 추천 목록의 deadline(UTC 시각)과 형식이 다르다.
     */
    record JobDetailResponse(
            String id,
            String company,
            String title,
            Integer fitScore,
            List<String> matchedSkills,
            List<String> missingSkills,
            String location,
            String career,
            LocalDate deadline,
            String source,
            String sourceUrl,
            boolean wishCompany,
            boolean saved,
            String jobType,
            String education,
            String salary,
            List<String> skills,
            String description,
            List<String> requirements,
            List<String> preferred,
            LocalDate postedAt,
            LocalDate collectedAt) {

        static JobDetailResponse from(JobDetail d) {
            JobPosting p = d.posting();
            RecommendedJob fit = d.fit();
            return new JobDetailResponse(p.id(), p.company(), p.title(),
                    fit == null ? null : fit.fitScore(),
                    fit == null ? List.of() : fit.matchedSkills(),
                    fit == null ? List.of() : fit.missingSkills(),
                    p.location(), p.career(), p.deadline(), p.source(), p.sourceUrl(),
                    fit != null && fit.wishCompany(), d.saved(),
                    p.jobType(), p.education(), p.salary(), p.skills(), p.description(), p.requirements(),
                    p.preferred(), p.postedAt(), p.collectedAt());
        }
    }
}
