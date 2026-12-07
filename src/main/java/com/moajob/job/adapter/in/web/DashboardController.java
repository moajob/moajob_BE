package com.moajob.job.adapter.in.web;

import com.moajob.job.adapter.in.web.JobController.JobResponse;
import com.moajob.job.application.port.in.GetDashboardUseCase;
import com.moajob.job.application.port.in.GetDashboardUseCase.Dashboard;
import com.moajob.job.application.port.in.GetDashboardUseCase.TargetCompany;
import com.moajob.job.domain.RecommendedJob;
import java.util.List;
import java.util.Set;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class DashboardController {

    private final GetDashboardUseCase getDashboardUseCase;

    DashboardController(GetDashboardUseCase getDashboardUseCase) {
        this.getDashboardUseCase = getDashboardUseCase;
    }

    @GetMapping("/api/dashboard")
    DashboardResponse dashboard(@AuthenticationPrincipal Jwt jwt) {
        return DashboardResponse.from(getDashboardUseCase.getDashboard(Long.valueOf(jwt.getSubject())));
    }

    /** 필드 이름은 FE(moajob_FE src/api/dto.ts)의 DashboardDto에 맞췄다. 공고 카드는 추천 목록과 같은 모양이다. */
    record DashboardResponse(
            String userName,
            int newJobCount,
            List<JobResponse> todayJobs,
            List<JobResponse> closingJobs,
            List<TargetCompanyResponse> targetCompanies) {

        static DashboardResponse from(Dashboard d) {
            return new DashboardResponse(d.userName(), d.newJobCount(),
                    cards(d.todayJobs(), d.savedJobIds()), cards(d.closingJobs(), d.savedJobIds()),
                    d.targetCompanies().stream().map(TargetCompanyResponse::from).toList());
        }

        private static List<JobResponse> cards(List<RecommendedJob> jobs, Set<String> saved) {
            return jobs.stream().map(j -> JobResponse.from(j, saved.contains(j.id()))).toList();
        }
    }

    /** 희망 기업에는 따로 id가 없어 FE의 id 자리에 회사 이름을 넣는다(회원별 목록 안에서 이름은 겹치지 않는다). */
    record TargetCompanyResponse(String id, String name, int newPostings, int readiness) {

        static TargetCompanyResponse from(TargetCompany c) {
            return new TargetCompanyResponse(c.name(), c.name(), c.newPostings(), c.readiness());
        }
    }
}
