package com.moajob.ai.application.port.out;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/**
 * POST /ai/portfolio 응답(moajob_AI docs/API.md). 점수는 1~5(AI가 범위를 맞춰 준다).
 * source: portfolioUrl로 읽었을 때 "아이디/저장소", 아니면 null.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record AiPortfolioReview(
        Scores scores,
        List<String> strengths,
        List<String> improvements,
        List<Suggestion> suggestions,
        String source) {

    public AiPortfolioReview {
        strengths = strengths == null ? List.of() : List.copyOf(strengths);
        improvements = improvements == null ? List.of() : List.copyOf(improvements);
        suggestions = suggestions == null ? List.of() : List.copyOf(suggestions);
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Scores(
            @JsonProperty("project_description") Score projectDescription,
            @JsonProperty("tech_rationale") Score techRationale,
            @JsonProperty("problem_solving") Score problemSolving,
            @JsonProperty("documentation") Score documentation) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Score(int score, String evidence) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Suggestion(String target, String suggestion) {
    }
}
