package com.moajob.notification.adapter.out.persistence;

import com.moajob.notification.application.port.out.NotificationLogRepositoryPort;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
class NotificationLogPersistenceAdapter implements NotificationLogRepositoryPort {

    private final NotificationLogJpaRepository jpaRepository;
    private final Clock clock;

    NotificationLogPersistenceAdapter(NotificationLogJpaRepository jpaRepository, Clock clock) {
        this.jpaRepository = jpaRepository;
        this.clock = clock;
    }

    @Override
    public boolean isSent(Long userId, String jobId, LocalDate deadline, int daysBefore) {
        return jpaRepository.isSent(userId, jobId, deadline, daysBefore);
    }

    // 서비스는 메일 발송 때문에 트랜잭션을 열지 않으므로 한 회원의 기록을 여기서 한 번에 넣는다.
    @Override
    @Transactional
    public void markSent(Long userId, Collection<SentAlert> alerts) {
        Instant now = clock.instant();
        jpaRepository.saveAll(alerts.stream()
                .map(a -> new NotificationLogJpaEntity(userId, a.jobId(), a.deadline(), a.daysBefore(), now))
                .toList());
    }
}
