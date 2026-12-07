package com.moajob.resume.adapter.in.web;

import com.moajob.resume.application.port.in.ResumeTailoringQueryUseCase;
import com.moajob.resume.application.port.in.ResumeTailoringQueryUseCase.TailoringPage;
import com.moajob.resume.application.port.in.TailorResumeUseCase;
import com.moajob.resume.domain.ResumeTailoring;
import com.moajob.resume.domain.ResumeTailoring.ResumeChange;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/resumes/tailorings")
class ResumeController {

    private final TailorResumeUseCase tailorResumeUseCase;
    private final ResumeTailoringQueryUseCase queryUseCase;

    ResumeController(TailorResumeUseCase tailorResumeUseCase, ResumeTailoringQueryUseCase queryUseCase) {
        this.tailorResumeUseCase = tailorResumeUseCase;
        this.queryUseCase = queryUseCase;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    TailoringDetail tailor(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody TailorRequest request) {
        return TailoringDetail.from(tailorResumeUseCase.tailor(userId(jwt), request.jobId(), request.resumeText()));
    }

    @GetMapping
    TailoringList list(@AuthenticationPrincipal Jwt jwt,
                       @RequestParam(defaultValue = "0") @Min(0) int page,
                       @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return TailoringList.from(queryUseCase.list(userId(jwt), page, size));
    }

    @GetMapping("/{id}")
    TailoringDetail get(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return TailoringDetail.from(queryUseCase.get(userId(jwt), id));
    }

    private static Long userId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }

    record TailorRequest(
            @NotBlank @Size(max = 200) String jobId,
            // 비우면 저장된 내 이력서를 쓴다.
            @Size(max = TailorResumeUseCase.MAX_RESUME_LENGTH) String resumeText) {
    }

    /** 상세(본인만). unverifiedSkills가 비어 있지 않으면 FE가 경고를 띄운다. */
    record TailoringDetail(
            Long id,
            String jobId,
            String jobTitle,
            String company,
            String tailoredResume,
            List<ResumeChange> changes,
            List<String> emphasizedSkills,
            List<String> missingRequirements,
            List<String> unverifiedSkills,
            Instant createdAt) {

        static TailoringDetail from(ResumeTailoring t) {
            return new TailoringDetail(t.id(), t.jobId(), t.jobTitle(), t.company(), t.tailoredResume(), t.changes(),
                    t.emphasizedSkills(), t.missingRequirements(), t.unverifiedSkills(), t.createdAt());
        }
    }

    /** 목록에는 이력서 본문(tailoredResume, changes)을 내리지 않는다. 개인정보라 상세에서만 본다. */
    record TailoringSummary(Long id, String jobId, String jobTitle, String company, Instant createdAt) {

        static TailoringSummary from(ResumeTailoring t) {
            return new TailoringSummary(t.id(), t.jobId(), t.jobTitle(), t.company(), t.createdAt());
        }
    }

    record TailoringList(List<TailoringSummary> items, int page, int size, long totalElements) {

        static TailoringList from(TailoringPage p) {
            return new TailoringList(p.items().stream().map(TailoringSummary::from).toList(),
                    p.page(), p.size(), p.totalElements());
        }
    }
}
