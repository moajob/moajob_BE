package com.moajob.job.domain;

import java.time.Instant;
import java.util.List;

/**
 * 회원에게 추천된 공고 한 건. 공고 원본은 AI 쪽(DynamoDB)에 있고 BE는 저장하지 않는다.
 *
 * @param deadline   마감 시각. null이면 상시 채용
 * @param sourceUrl  원문 공고 주소. http(s)가 아니면 null(링크로 띄우면 안 되는 값)
 * @param fitScore   0~100 적합도
 * @param postedAt   공고를 처음 수집한 시각. 모르면 null
 */
public record RecommendedJob(
        String id,
        String title,
        String company,
        String location,
        String career,
        Instant deadline,
        String source,
        String sourceUrl,
        int fitScore,
        List<String> matchedSkills,
        List<String> missingSkills,
        boolean wishCompany,
        Instant postedAt) {

    public RecommendedJob {
        matchedSkills = matchedSkills == null ? List.of() : List.copyOf(matchedSkills);
        missingSkills = missingSkills == null ? List.of() : List.copyOf(missingSkills);
    }

    /** 수집기가 주는 마감(유닉스 초)을 해석한다. 0 이하는 상시 채용이다. */
    public static Instant deadlineFromEpochSeconds(long expiresAt) {
        return fromEpochSeconds(expiresAt);
    }

    /** 수집기의 유닉스 초 값. 0 이하는 "값 없음"이다. */
    public static Instant fromEpochSeconds(long epochSeconds) {
        return epochSeconds > 0 ? Instant.ofEpochSecond(epochSeconds) : null;
    }

    /** 수집된 url이 "javascript:"나 상대 경로일 수 있어, 화면에서 링크로 열어도 되는 값만 남긴다. */
    public static String safeSourceUrl(String url) {
        if (url == null) {
            return null;
        }
        String lower = url.trim().toLowerCase();
        return lower.startsWith("https://") || lower.startsWith("http://") ? url.trim() : null;
    }
}
