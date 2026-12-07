package com.moajob.notification.domain;

import java.time.LocalDate;

/**
 * 메일 한 통에 들어가는 마감 임박 공고 한 건.
 *
 * @param deadline   한국 날짜 기준 마감일
 * @param daysBefore 마감까지 남은 날(D-n의 n)
 * @param saved      관심 공고로 저장한 공고면 true, 맞춤 추천에서 온 것이면 false
 */
public record DeadlineAlert(String jobId, String title, String company, LocalDate deadline, int daysBefore,
                            String sourceUrl, boolean saved) {
}
