package com.moajob.ai.application.port.out;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

/**
 * POST /ai/recommend 응답(moajob_AI docs/API.md). 쓰는 필드만 받고 나머지 공고 필드는 무시한다.
 * AI 쪽에서 필드를 더해도 깨지지 않게 ignoreUnknown을 켠다.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record AiRecommendation(int count, List<Job> jobs) {

    public AiRecommendation {
        jobs = jobs == null ? List.of() : List.copyOf(jobs);
    }

    /** expiresAt은 유닉스 초, 0이면 상시 채용. postedAt은 처음 수집한 시각(유닉스 초, 없으면 0). score는 0~100. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Job(
            String id,
            String title,
            String company,
            String location,
            String experience,
            String url,
            String source,
            long expiresAt,
            int score,
            List<String> matchedSkills,
            List<String> missingSkills,
            boolean wishCompany,
            long postedAt) {

        public Job {
            matchedSkills = matchedSkills == null ? List.of() : List.copyOf(matchedSkills);
            missingSkills = missingSkills == null ? List.of() : List.copyOf(missingSkills);
        }
    }
}
