package com.moajob.global.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * F-06 마감 알림 설정(application.yml의 moajob.notification).
 *
 * @param mailFrom            보내는 사람 주소. 비어 있으면 메일을 보내지 않는다
 * @param frontendBaseUrl     메일 안 "이력서 수정 바로가기" 링크의 앞부분(FE 주소)
 * @param recommendationLimit 맞춤 추천 공고 중 알림 후보로 볼 개수
 */
@ConfigurationProperties("moajob.notification")
public record NotificationProperties(
        boolean schedulerEnabled,
        String cron,
        String mailFrom,
        String frontendBaseUrl,
        int recommendationLimit) {

    public NotificationProperties {
        mailFrom = mailFrom == null ? "" : mailFrom.strip();
        frontendBaseUrl = frontendBaseUrl == null ? "" : frontendBaseUrl.strip().replaceAll("/+$", "");
        if (recommendationLimit < 0 || recommendationLimit > 100) {
            throw new IllegalArgumentException("moajob.notification.recommendation-limit must be 0..100");
        }
    }
}
