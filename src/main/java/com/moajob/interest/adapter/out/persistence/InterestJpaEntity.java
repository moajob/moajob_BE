package com.moajob.interest.adapter.out.persistence;

import com.moajob.interest.domain.InterestStatus;
import com.moajob.interest.domain.InterestedJob;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.time.LocalDate;

/** 회원·공고 쌍은 하나뿐이다(유니크 제약). 회원은 id로만 참조한다. */
@Entity
@Table(name = "interests",
        uniqueConstraints = @UniqueConstraint(name = "uk_interests_user_job", columnNames = {"user_id", "job_id"}),
        indexes = @Index(name = "idx_interests_user_created", columnList = "user_id, created_at"))
class InterestJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "job_id", nullable = false, length = 200)
    private String jobId;

    @Column(name = "title", nullable = false, length = 500)
    private String title;

    @Column(name = "company", nullable = false, length = 200)
    private String company;

    @Column(name = "location", nullable = false, length = 200)
    private String location;

    @Column(name = "career", nullable = false, length = 200)
    private String career;

    @Column(name = "deadline")
    private LocalDate deadline;

    @Column(name = "source", nullable = false, length = 100)
    private String source;

    @Column(name = "source_url", length = 2000)
    private String sourceUrl;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private InterestStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "status_changed_at", nullable = false)
    private Instant statusChangedAt;

    protected InterestJpaEntity() {
    }

    static InterestJpaEntity from(InterestedJob j) {
        InterestJpaEntity e = new InterestJpaEntity();
        e.userId = j.userId();
        e.jobId = j.jobId();
        e.title = cut(j.title(), 500);
        e.company = cut(j.company(), 200);
        e.location = cut(j.location(), 200);
        e.career = cut(j.career(), 200);
        e.deadline = j.deadline();
        e.source = cut(j.source(), 100);
        e.sourceUrl = j.sourceUrl() != null && j.sourceUrl().length() > 2000 ? null : j.sourceUrl();
        e.status = j.status();
        e.createdAt = j.createdAt();
        e.statusChangedAt = j.statusChangedAt();
        return e;
    }

    /** 공고 내용은 저장 때 복사한 값 그대로 두고, 상태만 바뀐다. */
    void updateStatus(InterestedJob j) {
        this.status = j.status();
        this.statusChangedAt = j.statusChangedAt();
    }

    InterestedJob toDomain() {
        return InterestedJob.restore(id, userId, jobId, title, company, location, career, deadline, source, sourceUrl,
                status, createdAt, statusChangedAt);
    }

    // 수집한 값이 칸보다 길어 저장이 통째로 실패하지 않도록 자른다. 잘린 url은 열면 안 되므로 위에서 버린다.
    private static String cut(String value, int max) {
        return value.length() > max ? value.substring(0, max) : value;
    }
}
