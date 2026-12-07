package com.moajob.resume.adapter.out.persistence;

import com.moajob.resume.domain.ResumeTailoring;
import com.moajob.resume.domain.ResumeTailoring.ResumeChange;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.List;

/** 회원은 id로만 참조한다(다른 도메인 엔티티와 연관관계를 맺지 않는다). */
@Entity
@Table(name = "resume_tailorings", indexes = @Index(name = "idx_resume_tailorings_user", columnList = "user_id, created_at"))
class ResumeTailoringJpaEntity {

    // 수정된 이력서·변경 내역은 길다. 큰 length를 주면 Hibernate가 DB마다 맞는 긴 문자열 타입(text 등)을 고른다.
    private static final int LONG_TEXT = 200_000;
    private static final int LIST_TEXT = 20_000;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "job_id", nullable = false, length = 200)
    private String jobId;

    @Column(name = "job_title", length = 500)
    private String jobTitle;

    @Column(name = "company", length = 200)
    private String company;

    @Column(name = "tailored_resume", nullable = false, length = LONG_TEXT)
    private String tailoredResume;

    @Convert(converter = JsonColumnConverters.ChangeList.class)
    @Column(name = "changes", length = LONG_TEXT)
    private List<ResumeChange> changes;

    @Convert(converter = JsonColumnConverters.StringList.class)
    @Column(name = "emphasized_skills", length = LIST_TEXT)
    private List<String> emphasizedSkills;

    @Convert(converter = JsonColumnConverters.StringList.class)
    @Column(name = "missing_requirements", length = LIST_TEXT)
    private List<String> missingRequirements;

    @Convert(converter = JsonColumnConverters.StringList.class)
    @Column(name = "unverified_skills", length = LIST_TEXT)
    private List<String> unverifiedSkills;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected ResumeTailoringJpaEntity() {
    }

    static ResumeTailoringJpaEntity from(ResumeTailoring t) {
        ResumeTailoringJpaEntity e = new ResumeTailoringJpaEntity();
        e.userId = t.userId();
        e.jobId = t.jobId();
        e.jobTitle = t.jobTitle();
        e.company = t.company();
        e.tailoredResume = t.tailoredResume();
        e.changes = t.changes();
        e.emphasizedSkills = t.emphasizedSkills();
        e.missingRequirements = t.missingRequirements();
        e.unverifiedSkills = t.unverifiedSkills();
        e.createdAt = t.createdAt();
        return e;
    }

    ResumeTailoring toDomain() {
        return new ResumeTailoring(id, userId, jobId, jobTitle, company, tailoredResume, changes,
                emphasizedSkills, missingRequirements, unverifiedSkills, createdAt);
    }
}
