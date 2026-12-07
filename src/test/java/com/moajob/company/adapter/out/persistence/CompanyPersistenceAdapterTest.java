package com.moajob.company.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.moajob.company.domain.CompanyOverview.TopSkill;
import com.moajob.company.domain.CompanyPlan;
import com.moajob.company.domain.WishCompanies;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.context.annotation.Import;

@DataJpaTest
@Import({WishCompanyPersistenceAdapter.class, CompanyPlanPersistenceAdapter.class})
class CompanyPersistenceAdapterTest {

    private static final Instant NOW = Instant.parse("2026-12-07T00:00:00Z");

    @Autowired
    WishCompanyPersistenceAdapter wishes;

    @Autowired
    CompanyPlanPersistenceAdapter plans;

    @Autowired
    WishCompaniesJpaRepository wishRepository;

    @Autowired
    TestEntityManager em;

    @Test
    void wishes_are_empty_until_saved_then_replaced_in_one_row_keeping_order() {
        assertThat(wishes.find(1L).isEmpty()).isTrue();

        wishes.save(1L, new WishCompanies(List.of("당근", "토스")));
        em.flush();
        em.clear();
        wishes.save(1L, new WishCompanies(List.of("쿠팡", "당근")));
        em.flush();
        em.clear();

        assertThat(wishes.find(1L).names()).containsExactly("쿠팡", "당근");
        assertThat(wishRepository.count()).isEqualTo(1);
    }

    @Test
    void plan_round_trips_nested_json_and_lists_newest_first_per_user() {
        CompanyPlan.Plan body = new CompanyPlan.Plan("요약 \"따옴표\"",
                List.of(new CompanyPlan.Gap("Kotlin", "대부분 요구", "high")),
                List.of(new CompanyPlan.Step("Kotlin 기초", "내용", 2)),
                List.of("아이디어"), List.of("이력서 팁"), List.of());
        CompanyPlan old = plans.save(new CompanyPlan(null, 1L, "당근", 50, List.of(), List.of(), body,
                NOW.minusSeconds(60)));
        CompanyPlan newest = plans.save(new CompanyPlan(null, 1L, "토스", 64,
                List.of(new TopSkill("AWS", 8, 0.67, true)), List.of("Kotlin"), body, NOW));
        plans.save(new CompanyPlan(null, 2L, "쿠팡", 10, List.of(), List.of(), body, NOW));
        em.flush();
        em.clear();

        CompanyPlan loaded = plans.findById(newest.id()).orElseThrow();
        assertThat(loaded.plan()).isEqualTo(body);
        assertThat(loaded.topSkills()).containsExactly(new TopSkill("AWS", 8, 0.67, true));
        assertThat(plans.findByUserId(1L, 0, 10)).extracting(CompanyPlan::id).containsExactly(newest.id(), old.id());
        assertThat(plans.countByUserId(1L)).isEqualTo(2);
    }
}
