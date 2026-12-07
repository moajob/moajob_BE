package com.moajob.interest.adapter.in.web;

import com.moajob.interest.application.port.in.InterestUseCase;
import com.moajob.interest.application.port.in.InterestUseCase.InterestPage;
import com.moajob.interest.application.port.in.InterestUseCase.SaveResult;
import com.moajob.interest.domain.InterestStatus;
import com.moajob.interest.domain.InterestedJob;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * 공고 id로 다룬다. 추천 목록에서 바로 저장·해제하려면 FE가 아는 값이 공고 id뿐이기 때문이다.
 * 공고 id에 '#'이 들어 있어 FE는 경로에 넣을 때 encodeURIComponent로 %23을 만들어야 한다.
 */
@RestController
@RequestMapping("/api/interests")
class InterestController {

    private final InterestUseCase interestUseCase;

    InterestController(InterestUseCase interestUseCase) {
        this.interestUseCase = interestUseCase;
    }

    /** 새로 저장하면 201, 이미 저장돼 있으면 200. 어느 쪽이든 결과는 저장된 상태다. */
    @PutMapping("/{jobId}")
    ResponseEntity<InterestResponse> save(@AuthenticationPrincipal Jwt jwt, @PathVariable @Size(max = 200) String jobId) {
        SaveResult result = interestUseCase.save(userId(jwt), jobId);
        return ResponseEntity.status(result.created() ? HttpStatus.CREATED : HttpStatus.OK)
                .body(InterestResponse.from(result.interest()));
    }

    @DeleteMapping("/{jobId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void remove(@AuthenticationPrincipal Jwt jwt, @PathVariable @Size(max = 200) String jobId) {
        interestUseCase.remove(userId(jwt), jobId);
    }

    @PatchMapping("/{jobId}")
    InterestResponse changeStatus(@AuthenticationPrincipal Jwt jwt, @PathVariable @Size(max = 200) String jobId,
                                  @Valid @RequestBody StatusRequest request) {
        return InterestResponse.from(interestUseCase.changeStatus(userId(jwt), jobId, request.status()));
    }

    @GetMapping
    InterestList list(@AuthenticationPrincipal Jwt jwt,
                      @RequestParam(required = false) InterestStatus status,
                      @RequestParam(defaultValue = "0") @Min(0) int page,
                      @RequestParam(defaultValue = "20") @Min(1) @Max(InterestUseCase.MAX_PAGE_SIZE) int size) {
        return InterestList.from(interestUseCase.list(userId(jwt), status, page, size));
    }

    private static Long userId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }

    record StatusRequest(@NotNull InterestStatus status) {
    }

    record InterestResponse(
            String jobId,
            String title,
            String company,
            String location,
            String career,
            LocalDate deadline,
            String source,
            String sourceUrl,
            InterestStatus status,
            Instant savedAt,
            Instant statusChangedAt) {

        static InterestResponse from(InterestedJob j) {
            return new InterestResponse(j.jobId(), j.title(), j.company(), j.location(), j.career(), j.deadline(),
                    j.source(), j.sourceUrl(), j.status(), j.createdAt(), j.statusChangedAt());
        }
    }

    record InterestList(List<InterestResponse> items, int page, int size, long totalElements) {

        static InterestList from(InterestPage p) {
            return new InterestList(p.items().stream().map(InterestResponse::from).toList(), p.page(), p.size(),
                    p.totalElements());
        }
    }
}
