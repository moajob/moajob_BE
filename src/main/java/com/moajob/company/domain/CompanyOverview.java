package com.moajob.company.domain;

import java.util.List;

/**
 * 희망 기업 한 곳의 준비도(대시보드 카드). 공고 통계는 AI가 수집한 공고 기준이다.
 *
 * @param readiness 0~100. 그 회사 공고에서 자주 요구하는 기술을 내가 얼마나 갖췄는지
 */
public record CompanyOverview(
        String company,
        int postingCount,
        int openPostings,
        int newPostings,
        int readiness,
        List<TopSkill> topSkills,
        List<String> missingSkills,
        List<SampleJob> sampleJobs) {

    public CompanyOverview {
        topSkills = topSkills == null ? List.of() : List.copyOf(topSkills);
        missingSkills = missingSkills == null ? List.of() : List.copyOf(missingSkills);
        sampleJobs = sampleJobs == null ? List.of() : List.copyOf(sampleJobs);
    }

    /** ratio: 그 회사 공고 중 이 기술을 요구한 비율(0~1). have: 내 프로필에 있는지. */
    public record TopSkill(String name, int count, double ratio, boolean have) {
    }

    /** url은 http(s)가 아니면 null(화면에서 링크로 열면 안 되는 값). */
    public record SampleJob(String id, String title, String url) {

        public SampleJob {
            url = safeUrl(url);
        }

        // job·interest 도메인과 같은 규칙. 다른 도메인의 domain을 import하지 않는 규칙 때문에 따로 둔다.
        private static String safeUrl(String url) {
            if (url == null) {
                return null;
            }
            String lower = url.trim().toLowerCase();
            return lower.startsWith("https://") || lower.startsWith("http://") ? url.trim() : null;
        }
    }
}
