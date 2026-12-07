package com.moajob.ai.application.port.out;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

/** POST /ai/company 응답. 회사 개요 필드 중 계획과 함께 보관할 것만 받는다. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record AiCompanyPlan(
        String company,
        int readiness,
        List<AiCompanyOverview.TopSkill> topSkills,
        List<String> missingSkills,
        Plan plan) {

    public AiCompanyPlan {
        topSkills = topSkills == null ? List.of() : List.copyOf(topSkills);
        missingSkills = missingSkills == null ? List.of() : List.copyOf(missingSkills);
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Plan(
            String summary,
            List<Gap> gaps,
            List<Step> learningPlan,
            List<String> projectIdeas,
            List<String> resumeTips,
            List<String> portfolioTips) {
    }

    /** priority: high / medium / low */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Gap(String skill, String why, String priority) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Step(String title, String detail, int weeks) {
    }
}
