package com.moajob.job.application.port.in;

import com.moajob.job.domain.RecommendedJob;
import java.util.List;
import java.util.Set;

/** 메인 대시보드(FE 화면 A23). 맞춤 추천·희망 기업 준비도를 한 번에 모아 준다. */
public interface GetDashboardUseCase {

    Dashboard getDashboard(Long userId);

    /**
     * @param newJobCount     맞춤 추천 공고 중 최근 24시간 안에 새로 수집된 것의 수
     * @param todayJobs       적합도 높은 순 상위 공고
     * @param closingJobs     7일 안에 마감되는 추천 공고, 마감 가까운 순
     * @param savedJobIds     todayJobs·closingJobs 중 관심 공고로 저장한 것
     * @param targetCompanies 희망 기업 카드(우선순위 순). 희망 기업이 없으면 빈 목록
     */
    record Dashboard(
            String userName,
            int newJobCount,
            List<RecommendedJob> todayJobs,
            List<RecommendedJob> closingJobs,
            Set<String> savedJobIds,
            List<TargetCompany> targetCompanies) {
    }

    record TargetCompany(String name, int newPostings, int readiness) {
    }
}
