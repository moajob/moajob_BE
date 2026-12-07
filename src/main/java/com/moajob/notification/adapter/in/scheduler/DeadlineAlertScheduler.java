package com.moajob.notification.adapter.in.scheduler;

import com.moajob.notification.application.port.in.SendDeadlineAlertsUseCase;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 하루 한 번 마감 알림을 보낸다. 시각은 한국 기준으로 해석한다(서버 시간대와 상관없이 오전 9시).
 * 스케줄은 SchedulingConfig가 켜져 있을 때만 돈다.
 */
@Component
class DeadlineAlertScheduler {

    private final SendDeadlineAlertsUseCase sendDeadlineAlertsUseCase;

    DeadlineAlertScheduler(SendDeadlineAlertsUseCase sendDeadlineAlertsUseCase) {
        this.sendDeadlineAlertsUseCase = sendDeadlineAlertsUseCase;
    }

    @Scheduled(cron = "${moajob.notification.cron}", zone = "Asia/Seoul")
    void run() {
        sendDeadlineAlertsUseCase.sendDueAlerts();
    }
}
