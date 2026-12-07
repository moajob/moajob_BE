package com.moajob.job.domain;

import java.time.LocalDate;
import java.util.List;

/**
 * 공고 한 건의 본문(F-02 공고 상세). 원본은 AI 쪽(DynamoDB)에 있고 BE는 저장하지 않는다.
 * 회원마다 다른 값(적합도, 저장 여부)은 여기 두지 않는다.
 *
 * @param deadline    마감일(한국 날짜). null이면 상시 채용
 * @param sourceUrl   원문 주소. http(s)가 아니면 null
 * @param description 본문. 출처가 목록만 주는 공고(점핏 등)는 빈 문자열
 * @param postedAt    처음 수집한 날(한국 날짜)
 * @param collectedAt 마지막으로 수집해 확인한 날(한국 날짜)
 */
public record JobPosting(
        String id,
        String title,
        String company,
        String location,
        String career,
        LocalDate deadline,
        String source,
        String sourceUrl,
        String jobType,
        String education,
        String salary,
        List<String> skills,
        String description,
        List<String> requirements,
        List<String> preferred,
        LocalDate postedAt,
        LocalDate collectedAt) {

    public JobPosting {
        sourceUrl = RecommendedJob.safeSourceUrl(sourceUrl);
        skills = skills == null ? List.of() : List.copyOf(skills);
        requirements = requirements == null ? List.of() : List.copyOf(requirements);
        preferred = preferred == null ? List.of() : List.copyOf(preferred);
    }
}
