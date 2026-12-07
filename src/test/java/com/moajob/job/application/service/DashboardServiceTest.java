package com.moajob.job.application.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.moajob.company.application.port.in.GetReadinessSummariesUseCase.ReadinessSummary;
import com.moajob.job.application.port.in.GetDashboardUseCase.Dashboard;
import com.moajob.job.application.port.in.GetDashboardUseCase.TargetCompany;
import com.moajob.job.application.port.in.GetRecommendationsUseCase.Recommendations;
import com.moajob.job.domain.RecommendedJob;
import com.moajob.user.application.port.in.GetMyInfoUseCase.MyInfo;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class DashboardServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-07T00:00:00Z");

    private final List<RecommendedJob> jobs = new ArrayList<>();
    private final List<ReadinessSummary> summaries = new ArrayList<>();
    private int requestedLimit;
    private final DashboardService service = new DashboardService(
            userId -> new MyInfo(userId, "환희"),
            (userId, limit) -> {
                requestedLimit = limit;
                return new Recommendations(NOW, List.copyOf(jobs), Set.of("b"));
            },
            userId -> List.copyOf(summaries));

    private static RecommendedJob job(String id, int score, Duration deadlineIn, Duration postedAgo) {
        return new RecommendedJob(id, "t", "c", "서울", "신입",
                deadlineIn == null ? null : NOW.plus(deadlineIn), "점핏", null, score, List.of(), List.of(), false,
                postedAgo == null ? null : NOW.minus(postedAgo));
    }

    @Test
    void builds_cards_from_recommendations_in_order() {
        jobs.add(job("a", 95, null, Duration.ofHours(3)));            // 상시 채용, 새 공고
        jobs.add(job("b", 90, Duration.ofDays(6), Duration.ofDays(2)));
        jobs.add(job("c", 80, Duration.ofDays(1), Duration.ofHours(23)));  // 새 공고
        jobs.add(job("d", 70, Duration.ofDays(8), null));              // 7일 넘게 남음
        jobs.add(job("e", 60, Duration.ofDays(3), Duration.ofDays(30)));
        jobs.add(job("f", 50, Duration.ofDays(2), null));
        jobs.add(job("g", 40, Duration.ofDays(5), null));
        summaries.add(new ReadinessSummary("당근", 2, 64));

        Dashboard d = service.getDashboard(1L);

        assertThat(requestedLimit).isEqualTo(100);
        assertThat(d.userName()).isEqualTo("환희");
        assertThat(d.todayJobs()).extracting(RecommendedJob::id).containsExactly("a", "b", "c", "d");
        // 7일 안에 마감되는 것만, 마감 가까운 순으로 4개
        assertThat(d.closingJobs()).extracting(RecommendedJob::id).containsExactly("c", "f", "e", "g");
        assertThat(d.newJobCount()).isEqualTo(2);
        assertThat(d.savedJobIds()).containsExactly("b");
        assertThat(d.targetCompanies()).containsExactly(new TargetCompany("당근", 2, 64));
    }

    @Test
    void empty_recommendations_and_no_wishes_give_empty_dashboard() {
        Dashboard d = service.getDashboard(1L);

        assertThat(d.todayJobs()).isEmpty();
        assertThat(d.closingJobs()).isEmpty();
        assertThat(d.newJobCount()).isZero();
        assertThat(d.targetCompanies()).isEmpty();
    }
}
