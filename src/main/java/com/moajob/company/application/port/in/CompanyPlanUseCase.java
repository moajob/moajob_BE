package com.moajob.company.application.port.in;

import com.moajob.company.domain.CompanyPlan;
import java.util.List;

/**
 * F-07 희망 기업 맞춤 준비 계획. 만들기는 Claude를 불러 20~40초 걸린다(응답 방식 결정 전이라 동기로 기다린다).
 * 올려 둔 내 이력서·포트폴리오가 있으면 함께 보낸다.
 */
public interface CompanyPlanUseCase {

    int MAX_PAGE_SIZE = 100;

    CompanyPlan createPlan(Long userId, String company);

    PlanPage list(Long userId, int page, int size);

    /** 없거나 남의 것이면 NOT_FOUND. */
    CompanyPlan get(Long userId, Long planId);

    record PlanPage(List<CompanyPlan> items, int page, int size, long totalElements) {
    }
}
