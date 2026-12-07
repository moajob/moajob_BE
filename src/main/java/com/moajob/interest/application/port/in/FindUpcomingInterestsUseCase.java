package com.moajob.interest.application.port.in;

import java.time.LocalDate;
import java.util.List;

/**
 * 마감 알림(F-06)이 쓴다. 지원 완료(APPLIED)가 아니고, 마감일이 [from, to] 안에 있는 관심 공고.
 * 상시 채용(마감일 없음)은 들어오지 않는다.
 */
public interface FindUpcomingInterestsUseCase {

    List<UpcomingInterest> findUpcoming(Long userId, LocalDate from, LocalDate to);

    /** deadline은 한국 날짜 기준 마감일. */
    record UpcomingInterest(String jobId, String title, String company, LocalDate deadline, String sourceUrl) {
    }
}
