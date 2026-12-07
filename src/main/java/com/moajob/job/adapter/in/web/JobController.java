package com.moajob.job.adapter.in.web;

import com.moajob.job.application.port.in.GetRecommendationsUseCase;
import com.moajob.job.application.port.in.GetRecommendationsUseCase.Recommendations;
import com.moajob.job.domain.RecommendedJob;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.Instant;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/jobs")
class JobController {

    private final GetRecommendationsUseCase getRecommendationsUseCase;

    JobController(GetRecommendationsUseCase getRecommendationsUseCase) {
        this.getRecommendationsUseCase = getRecommendationsUseCase;
    }

    @GetMapping("/recommendations")
    RecommendationResponse recommendations(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "20") @Min(1) @Max(GetRecommendationsUseCase.MAX_LIMIT) int limit) {
        Long userId = Long.valueOf(jwt.getSubject());
        return RecommendationResponse.from(getRecommendationsUseCase.getRecommendations(userId, limit));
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
}
