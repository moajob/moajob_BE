package com.moajob.ai.application.port.out;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

/** /ai/companies 응답의 회사 한 곳(moajob_AI docs/API.md, company.py company_overview). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record AiCompanyOverview(
        String company,
        int postingCount,
        int openPostings,
        int newPostings,
        int readiness,
        List<TopSkill> topSkills,
        List<String> missingSkills,
        List<SampleJob> sampleJobs) {

    public AiCompanyOverview {
        topSkills = topSkills == null ? List.of() : List.copyOf(topSkills);
        missingSkills = missingSkills == null ? List.of() : List.copyOf(missingSkills);
        sampleJobs = sampleJobs == null ? List.of() : List.copyOf(sampleJobs);
    }

    /** ratio: 그 회사 공고 중 이 기술을 요구한 비율(0~1). have: 내 프로필에 있는지. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record TopSkill(String name, int count, double ratio, boolean have) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record SampleJob(String id, String title, String url) {
    }
}
