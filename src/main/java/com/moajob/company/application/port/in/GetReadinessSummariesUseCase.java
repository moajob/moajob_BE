package com.moajob.company.application.port.in;

import java.util.List;

/**
 * 다른 도메인(대시보드)이 희망 기업 카드를 그릴 때 쓴다. company의 domain을 import하지 않도록 이 포트 전용 record로 준다.
 * 희망 기업이 없으면 AI를 부르지 않고 빈 목록. 순서는 희망 기업 우선순위 그대로다.
 */
public interface GetReadinessSummariesUseCase {

    List<ReadinessSummary> getReadinessSummaries(Long userId);

    /** newPostings: 최근 7일 공고 수, readiness: 0~100 */
    record ReadinessSummary(String company, int newPostings, int readiness) {
    }
}
