package com.moajob.interest.domain;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;

/**
 * 회원이 저장한 관심 공고. 공고 원본은 AI 쪽에 있지만, 목록을 볼 때마다 AI를 부르지 않고
 * 마감 알림(F-06)도 BE에서 계산할 수 있도록 저장할 때 화면에 필요한 값만 복사해 둔다.
 *
 * @param deadline AI가 주는 마감일(한국 날짜 기준 "YYYY-MM-DD"). 시각이 없는 날짜라 BE가 시간대를 붙여 바꾸지 않는다. null이면 상시 채용
 */
public class InterestedJob {

    private final Long id;
    private final Long userId;
    private final String jobId;
    private final String title;
    private final String company;
    private final String location;
    private final String career;
    private final LocalDate deadline;
    private final String source;
    private final String sourceUrl;
    private final Instant createdAt;
    private InterestStatus status;
    private Instant statusChangedAt;

    private InterestedJob(Long id, Long userId, String jobId, String title, String company, String location,
                          String career, LocalDate deadline, String source, String sourceUrl, InterestStatus status,
                          Instant createdAt, Instant statusChangedAt) {
        this.id = id;
        this.userId = Objects.requireNonNull(userId, "userId");
        this.jobId = Objects.requireNonNull(jobId, "jobId");
        this.title = nullToEmpty(title);
        this.company = nullToEmpty(company);
        this.location = nullToEmpty(location);
        this.career = nullToEmpty(career);
        this.deadline = deadline;
        this.source = nullToEmpty(source);
        this.sourceUrl = safeSourceUrl(sourceUrl);
        this.status = Objects.requireNonNull(status, "status");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
        this.statusChangedAt = Objects.requireNonNull(statusChangedAt, "statusChangedAt");
    }

    /** 처음 저장하면 "관심" 상태다. */
    public static InterestedJob save(Long userId, String jobId, String title, String company, String location,
                                     String career, LocalDate deadline, String source, String sourceUrl, Instant now) {
        return new InterestedJob(null, userId, jobId, title, company, location, career, deadline, source, sourceUrl,
                InterestStatus.INTERESTED, now, now);
    }

    public static InterestedJob restore(Long id, Long userId, String jobId, String title, String company,
                                        String location, String career, LocalDate deadline, String source,
                                        String sourceUrl, InterestStatus status, Instant createdAt,
                                        Instant statusChangedAt) {
        return new InterestedJob(id, userId, jobId, title, company, location, career, deadline, source, sourceUrl,
                status, createdAt, statusChangedAt);
    }

    public void changeStatus(InterestStatus newStatus, Instant now) {
        Objects.requireNonNull(newStatus, "status");
        if (newStatus == status) {
            return;
        }
        this.status = newStatus;
        this.statusChangedAt = now;
    }

    // job 도메인의 RecommendedJob과 같은 규칙. 다른 도메인의 domain을 import하지 않는 규칙 때문에 따로 둔다.
    // 수집된 url이 "javascript:"나 상대 경로일 수 있어 화면에서 링크로 열어도 되는 값만 남긴다.
    static String safeSourceUrl(String url) {
        if (url == null) {
            return null;
        }
        String lower = url.trim().toLowerCase();
        return lower.startsWith("https://") || lower.startsWith("http://") ? url.trim() : null;
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    public Long id() { return id; }
    public Long userId() { return userId; }
    public String jobId() { return jobId; }
    public String title() { return title; }
    public String company() { return company; }
    public String location() { return location; }
    public String career() { return career; }
    public LocalDate deadline() { return deadline; }
    public String source() { return source; }
    public String sourceUrl() { return sourceUrl; }
    public InterestStatus status() { return status; }
    public Instant createdAt() { return createdAt; }
    public Instant statusChangedAt() { return statusChangedAt; }
}
