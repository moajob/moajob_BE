package com.moajob.company.domain;

import com.moajob.company.domain.CompanyOverview.TopSkill;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * 희망 기업 하나에 맞춘 준비 계획 한 건. 만들 때 Claude를 불러 20~40초 걸리므로 저장해 두고 다시 볼 때는 읽기만 한다.
 * 개인 맞춤 결과라 본인만 볼 수 있다.
 */
public record CompanyPlan(
        Long id,
        Long userId,
        String company,
        int readiness,
        List<TopSkill> topSkills,
        List<String> missingSkills,
        Plan plan,
        Instant createdAt) {

    public CompanyPlan {
        Objects.requireNonNull(userId, "userId");
        Objects.requireNonNull(company, "company");
        Objects.requireNonNull(plan, "plan");
        Objects.requireNonNull(createdAt, "createdAt");
        topSkills = topSkills == null ? List.of() : List.copyOf(topSkills);
        missingSkills = missingSkills == null ? List.of() : List.copyOf(missingSkills);
    }

    public boolean isOwnedBy(Long requesterId) {
        return userId.equals(requesterId);
    }

    public record Plan(
            String summary,
            List<Gap> gaps,
            List<Step> learningPlan,
            List<String> projectIdeas,
            List<String> resumeTips,
            List<String> portfolioTips) {

        public Plan {
            summary = summary == null ? "" : summary;
            gaps = gaps == null ? List.of() : List.copyOf(gaps);
            learningPlan = learningPlan == null ? List.of() : List.copyOf(learningPlan);
            projectIdeas = projectIdeas == null ? List.of() : List.copyOf(projectIdeas);
            resumeTips = resumeTips == null ? List.of() : List.copyOf(resumeTips);
            portfolioTips = portfolioTips == null ? List.of() : List.copyOf(portfolioTips);
        }
    }

    /** 부족한 역량. priority: high / medium / low */
    public record Gap(String skill, String why, String priority) {
    }

    /** 학습 단계. weeks: 예상 주 수 */
    public record Step(String title, String detail, int weeks) {
    }
}
