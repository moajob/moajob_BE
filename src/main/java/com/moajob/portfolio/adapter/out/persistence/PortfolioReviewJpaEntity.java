package com.moajob.portfolio.adapter.out.persistence;

import com.moajob.portfolio.domain.PortfolioReview;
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
@Table(name = "portfolio_reviews", indexes = @Index(name = "idx_portfolio_reviews_user", columnList = "user_id, created_at"))
class PortfolioReviewJpaEntity {

    // 근거·제안 문장이 길 수 있다. 큰 length를 주면 Hibernate가 DB에 맞는 긴 문자열 타입을 고른다.
    private static final int LONG_TEXT = 100_000;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "job_id", length = 200)
    private String jobId;

    @Column(name = "job_title", length = 500)
    private String jobTitle;

    @Column(name = "company", length = 200)
    private String company;

    @Column(name = "source", length = 300)
    private String source;

    @Column(name = "average_score", nullable = false)
    private double averageScore;

    @Convert(converter = JsonColumns.ScoresJson.class)
    @Column(name = "scores", nullable = false, length = 20_000)
    private PortfolioReview.Scores scores;

    @Convert(converter = JsonColumns.StringList.class)
    @Column(name = "strengths", length = LONG_TEXT)
    private List<String> strengths;

    @Convert(converter = JsonColumns.StringList.class)
    @Column(name = "improvements", length = LONG_TEXT)
    private List<String> improvements;

    @Convert(converter = JsonColumns.SuggestionList.class)
    @Column(name = "suggestions", length = LONG_TEXT)
    private List<PortfolioReview.Suggestion> suggestions;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected PortfolioReviewJpaEntity() {
    }

    static PortfolioReviewJpaEntity from(PortfolioReview r) {
        PortfolioReviewJpaEntity e = new PortfolioReviewJpaEntity();
        e.userId = r.userId();
        e.jobId = r.jobId();
        e.jobTitle = r.jobTitle();
        e.company = r.company();
        e.source = r.source();
        // 목록에서 본문(JSON)을 풀지 않고도 보여 줄 수 있게, 또 나중에 정렬할 수 있게 따로 둔다.
        e.averageScore = r.scores().average();
        e.scores = r.scores();
        e.strengths = r.strengths();
        e.improvements = r.improvements();
        e.suggestions = r.suggestions();
        e.createdAt = r.createdAt();
        return e;
    }

    PortfolioReview toDomain() {
        return new PortfolioReview(id, userId, jobId, jobTitle, company, source, scores, strengths, improvements,
                suggestions, createdAt);
    }
}
