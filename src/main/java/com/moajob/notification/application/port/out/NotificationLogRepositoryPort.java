package com.moajob.notification.application.port.out;

import java.time.LocalDate;
import java.util.Collection;

/** 보낸 알림 기록. 같은 (회원, 공고, 마감일, D-n) 알림을 두 번 보내지 않으려고 남긴다. */
public interface NotificationLogRepositoryPort {

    boolean isSent(Long userId, String jobId, LocalDate deadline, int daysBefore);

    void markSent(Long userId, Collection<SentAlert> alerts);

    record SentAlert(String jobId, LocalDate deadline, int daysBefore) {
    }
}
