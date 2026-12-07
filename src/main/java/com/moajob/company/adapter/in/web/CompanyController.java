package com.moajob.company.adapter.in.web;

import com.moajob.company.application.port.in.CompanyPlanUseCase;
import com.moajob.company.application.port.in.CompanyPlanUseCase.PlanPage;
import com.moajob.company.application.port.in.CompanyReadinessUseCase;
import com.moajob.company.application.port.in.GetWishCompaniesUseCase;
import com.moajob.company.application.port.in.WishCompanyUseCase;
import com.moajob.company.domain.CompanyOverview;
import com.moajob.company.domain.CompanyOverview.TopSkill;
import com.moajob.company.domain.CompanyPlan;
import com.moajob.company.domain.WishCompanies;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/companies")
class CompanyController {

    private final GetWishCompaniesUseCase getWishCompaniesUseCase;
    private final WishCompanyUseCase wishCompanyUseCase;
    private final CompanyReadinessUseCase readinessUseCase;
    private final CompanyPlanUseCase planUseCase;

    CompanyController(GetWishCompaniesUseCase getWishCompaniesUseCase, WishCompanyUseCase wishCompanyUseCase,
                      CompanyReadinessUseCase readinessUseCase, CompanyPlanUseCase planUseCase) {
        this.getWishCompaniesUseCase = getWishCompaniesUseCase;
        this.wishCompanyUseCase = wishCompanyUseCase;
        this.readinessUseCase = readinessUseCase;
        this.planUseCase = planUseCase;
    }

    @GetMapping("/wishes")
    WishCompaniesBody getWishes(@AuthenticationPrincipal Jwt jwt) {
        return new WishCompaniesBody(getWishCompaniesUseCase.getWishCompanies(userId(jwt)));
    }

    /** 목록을 통째로 바꾼다. 순서가 우선순위다. 빈 목록이면 모두 지운다. */
    @PutMapping("/wishes")
    WishCompaniesBody replaceWishes(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody WishCompaniesBody body) {
        return new WishCompaniesBody(wishCompanyUseCase.replaceWishCompanies(userId(jwt), body.companies()));
    }

    @GetMapping("/readiness")
    ReadinessResponse readiness(@AuthenticationPrincipal Jwt jwt) {
        return new ReadinessResponse(readinessUseCase.getReadiness(userId(jwt)));
    }

    @PostMapping("/plans")
    @ResponseStatus(HttpStatus.CREATED)
    PlanDetail createPlan(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody PlanRequest request) {
        return PlanDetail.from(planUseCase.createPlan(userId(jwt), request.company()));
    }

    @GetMapping("/plans")
    PlanList listPlans(@AuthenticationPrincipal Jwt jwt,
                       @RequestParam(defaultValue = "0") @Min(0) int page,
                       @RequestParam(defaultValue = "20") @Min(1) @Max(CompanyPlanUseCase.MAX_PAGE_SIZE) int size) {
        return PlanList.from(planUseCase.list(userId(jwt), page, size));
    }

    @GetMapping("/plans/{id}")
    PlanDetail getPlan(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return PlanDetail.from(planUseCase.get(userId(jwt), id));
    }

    private static Long userId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }

    record WishCompaniesBody(
            @NotNull
            @Size(max = WishCompanies.MAX_COMPANIES)
            List<@NotBlank @Size(max = WishCompanies.MAX_NAME_LENGTH) String> companies) {
    }

    record ReadinessResponse(List<CompanyOverview> companies) {
    }

    record PlanRequest(@NotBlank @Size(max = WishCompanies.MAX_NAME_LENGTH) String company) {
    }

    record PlanDetail(
            Long id,
            String company,
            int readiness,
            List<TopSkill> topSkills,
            List<String> missingSkills,
            CompanyPlan.Plan plan,
            Instant createdAt) {

        static PlanDetail from(CompanyPlan p) {
            return new PlanDetail(p.id(), p.company(), p.readiness(), p.topSkills(), p.missingSkills(), p.plan(),
                    p.createdAt());
        }
    }

    record PlanSummary(Long id, String company, int readiness, Instant createdAt) {

        static PlanSummary from(CompanyPlan p) {
            return new PlanSummary(p.id(), p.company(), p.readiness(), p.createdAt());
        }
    }

    record PlanList(List<PlanSummary> items, int page, int size, long totalElements) {

        static PlanList from(PlanPage p) {
            return new PlanList(p.items().stream().map(PlanSummary::from).toList(), p.page(), p.size(),
                    p.totalElements());
        }
    }
}
