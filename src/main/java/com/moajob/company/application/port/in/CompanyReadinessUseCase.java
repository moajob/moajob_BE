package com.moajob.company.application.port.in;

import com.moajob.company.domain.CompanyOverview;
import java.util.List;

/** F-07 내 희망 기업별 준비도. 희망 기업이 없으면 AI를 부르지 않고 빈 목록. */
public interface CompanyReadinessUseCase {

    List<CompanyOverview> getReadiness(Long userId);
}
