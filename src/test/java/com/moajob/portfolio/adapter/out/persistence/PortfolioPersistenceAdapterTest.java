package com.moajob.portfolio.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.moajob.portfolio.domain.MyPortfolio;
import com.moajob.portfolio.domain.PortfolioReview;
import com.moajob.portfolio.domain.PortfolioReview.Score;
import com.moajob.portfolio.domain.PortfolioReview.Scores;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.context.annotation.Import;

@DataJpaTest
@Import({MyPortfolioPersistenceAdapter.class, PortfolioReviewPersistenceAdapter.class})
class PortfolioPersistenceAdapterTest {

    private static final Instant NOW = Instant.parse("2026-12-07T00:00:00Z");

    @Autowired
    MyPortfolioPersistenceAdapter myPortfolios;

    @Autowired
    PortfolioReviewPersistenceAdapter reviews;

    @Autowired
    MyPortfolioJpaRepository myPortfolioRepository;

    @Autowired
    TestEntityManager em;

    @Test
    void my_portfolio_is_one_row_per_user_and_long_text_survives() {
        myPortfolios.save(new MyPortfolio(1L, "a.pdf", "옛 글", false, NOW));
        myPortfolios.save(new MyPortfolio(1L, "b.pdf", "가".repeat(30_000), true, NOW));
        em.flush();
        em.clear();

        assertThat(myPortfolios.findByUserId(1L).orElseThrow().text()).hasSize(30_000);
        assertThat(myPortfolioRepository.count()).isEqualTo(1);
        myPortfolios.deleteByUserId(1L);
        myPortfolios.deleteByUserId(1L);
        assertThat(myPortfolios.findByUserId(1L)).isEmpty();
    }

    @Test
    void review_round_trips_scores_json_and_lists_newest_first() {
        Scores scores = new Scores(new Score(4, "근거 \"인용\""), new Score(3, "b"), null, new Score(4, "d"));
        PortfolioReview old = reviews.save(new PortfolioReview(null, 1L, null, null, null, "me/app", scores,
                List.of("강점"), List.of(), List.of(new PortfolioReview.Suggestion("README", "추가")),
                NOW.minusSeconds(30)));
        PortfolioReview newest = reviews.save(new PortfolioReview(null, 1L, "jumpit#1", "백엔드", "당근", null, scores,
                List.of(), List.of("개선"), List.of(), NOW));
        reviews.save(new PortfolioReview(null, 2L, null, null, null, null, scores, null, null, null, NOW));
        em.flush();
        em.clear();

        PortfolioReview loaded = reviews.findById(old.id()).orElseThrow();
        assertThat(loaded.scores()).isEqualTo(scores);
        assertThat(loaded.suggestions()).containsExactly(new PortfolioReview.Suggestion("README", "추가"));
        assertThat(reviews.findByUserId(1L, 0, 10)).extracting(PortfolioReview::id)
                .containsExactly(newest.id(), old.id());
        assertThat(reviews.countByUserId(1L)).isEqualTo(2);
    }
}
