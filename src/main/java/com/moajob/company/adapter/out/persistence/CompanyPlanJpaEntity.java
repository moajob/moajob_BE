package com.moajob.company.adapter.out.persistence;

import com.moajob.company.domain.CompanyOverview.TopSkill;
import com.moajob.company.domain.CompanyPlan;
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

@Entity
@Table(name = "company_plans", indexes = @Index(name = "idx_company_plans_user", columnList = "user_id, created_at"))
class CompanyPlanJpaEntity {

    // 계획 본문(요약·학습 단계·팁)은 길다. 큰 length를 주면 Hibernate가 DB에 맞는 긴 문자열 타입을 고른다.
    private static final int LONG_TEXT = 100_000;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "company", nullable = false, length = 50)
    private String company;

    @Column(name = "readiness", nullable = false)
    private int readiness;

    @Convert(converter = JsonColumns.TopSkillList.class)
    @Column(name = "top_skills", length = 5000)
    private List<TopSkill> topSkills;

    @Convert(converter = JsonColumns.StringList.class)
    @Column(name = "missing_skills", length = 2000)
    private List<String> missingSkills;

    @Convert(converter = JsonColumns.PlanBody.class)
    @Column(name = "plan", nullable = false, length = LONG_TEXT)
    private CompanyPlan.Plan plan;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected CompanyPlanJpaEntity() {
    }

    static CompanyPlanJpaEntity from(CompanyPlan p) {
        CompanyPlanJpaEntity e = new CompanyPlanJpaEntity();
        e.userId = p.userId();
        e.company = p.company();
        e.readiness = p.readiness();
        e.topSkills = p.topSkills();
        e.missingSkills = p.missingSkills();
        e.plan = p.plan();
        e.createdAt = p.createdAt();
        return e;
    }

    CompanyPlan toDomain() {
        return new CompanyPlan(id, userId, company, readiness, topSkills, missingSkills, plan, createdAt);
    }
}
