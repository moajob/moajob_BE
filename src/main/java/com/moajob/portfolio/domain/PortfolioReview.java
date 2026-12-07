package com.moajob.portfolio.domain;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * 포트폴리오 피드백 한 건. 만들 때 Claude를 불러 수십 초 걸리므로 저장해 두고 다시 볼 때는 읽기만 한다.
 * 근거(evidence)에 포트폴리오 내용이 인용되므로 본인만 볼 수 있다. 원본 포트폴리오 글은 여기 저장하지 않는다.
 *
 * @param jobId  목표 공고(선택). 없으면 null
 * @param source GitHub 주소로 읽었을 때 "아이디/저장소", 아니면 null
 */
public record PortfolioReview(
        Long id,
        Long userId,
        String jobId,
        String jobTitle,
        String company,
        String source,
        Scores scores,
        List<String> strengths,
        List<String> improvements,
        List<Suggestion> suggestions,
        Instant createdAt) {

    public PortfolioReview {
        Objects.requireNonNull(userId, "userId");
        Objects.requireNonNull(scores, "scores");
        Objects.requireNonNull(createdAt, "createdAt");
        strengths = strengths == null ? List.of() : List.copyOf(strengths);
        improvements = improvements == null ? List.of() : List.copyOf(improvements);
        suggestions = suggestions == null ? List.of() : List.copyOf(suggestions);
    }

    public boolean isOwnedBy(Long requesterId) {
        return userId.equals(requesterId);
    }

    /** 기획안의 평가 항목 네 가지. 각 1~5점. */
    public record Scores(Score projectDescription, Score techRationale, Score problemSolving, Score documentation) {

        /** 목록에서 한눈에 보도록 네 항목 평균(소수 첫째 자리). 빠진 항목은 빼고 계산한다. */
        public double average() {
            List<Score> all = java.util.stream.Stream.of(projectDescription, techRationale, problemSolving, documentation)
                    .filter(Objects::nonNull)
                    .toList();
            if (all.isEmpty()) {
                return 0;
            }
            double avg = all.stream().mapToInt(Score::score).average().orElse(0);
            return Math.round(avg * 10) / 10.0;
        }
    }

    public record Score(int score, String evidence) {
    }

    public record Suggestion(String target, String suggestion) {
    }
}
