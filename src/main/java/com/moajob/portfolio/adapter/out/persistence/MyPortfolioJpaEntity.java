package com.moajob.portfolio.adapter.out.persistence;

import com.moajob.portfolio.domain.MyPortfolio;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** 회원당 한 행이라 user_id를 그대로 기본 키로 쓴다. */
@Entity
@Table(name = "my_portfolios")
class MyPortfolioJpaEntity {

    // AI가 30,000자까지 잘라 주지만 여러 바이트 문자를 생각해 넉넉히 둔다.
    private static final int TEXT_LENGTH = 100_000;

    @Id
    @Column(name = "user_id")
    private Long userId;

    @Column(name = "filename", nullable = false, length = MyPortfolio.MAX_FILENAME_LENGTH)
    private String filename;

    @Column(name = "text", nullable = false, length = TEXT_LENGTH)
    private String text;

    @Column(name = "truncated", nullable = false)
    private boolean truncated;

    @Column(name = "uploaded_at", nullable = false)
    private Instant uploadedAt;

    protected MyPortfolioJpaEntity() {
    }

    static MyPortfolioJpaEntity from(MyPortfolio portfolio) {
        MyPortfolioJpaEntity e = new MyPortfolioJpaEntity();
        e.userId = portfolio.userId();
        e.replaceWith(portfolio);
        return e;
    }

    void replaceWith(MyPortfolio portfolio) {
        this.filename = portfolio.filename();
        this.text = portfolio.text();
        this.truncated = portfolio.truncated();
        this.uploadedAt = portfolio.uploadedAt();
    }

    MyPortfolio toDomain() {
        return new MyPortfolio(userId, filename, text, truncated, uploadedAt);
    }
}
