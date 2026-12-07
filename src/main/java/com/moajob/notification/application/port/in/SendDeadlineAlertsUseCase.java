package com.moajob.notification.application.port.in;

/** F-06 오늘 보낼 마감 알림 메일을 모두 보낸다. 스케줄러가 하루 한 번 부른다. 같은 알림은 두 번 보내지 않는다. */
public interface SendDeadlineAlertsUseCase {

    /** @return 보낸 메일 수 */
    int sendDueAlerts();
}
