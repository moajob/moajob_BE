package com.moajob.portfolio.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.moajob.portfolio.domain.PortfolioReview.Score;
import com.moajob.portfolio.domain.PortfolioReview.Scores;
import org.junit.jupiter.api.Test;

class PortfolioReviewTest {

    @Test
    void average_is_rounded_to_one_decimal_and_skips_missing_items() {
        assertThat(new Scores(new Score(4, ""), new Score(3, ""), new Score(2, ""), new Score(4, "")).average())
                .isEqualTo(3.3);
        assertThat(new Scores(new Score(5, ""), null, new Score(4, ""), null).average()).isEqualTo(4.5);
        assertThat(new Scores(null, null, null, null).average()).isZero();
    }

    @Test
    void my_portfolio_filename_keeps_last_path_part() {
        assertThat(MyPortfolio.cleanFilename("C:\\fakepath\\포트폴리오.pdf")).isEqualTo("포트폴리오.pdf");
        assertThat(MyPortfolio.cleanFilename(" ")).isEqualTo("portfolio");
    }
}
