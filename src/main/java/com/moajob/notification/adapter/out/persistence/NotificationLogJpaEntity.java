package com.moajob.notification.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.time.LocalDate;

/** 보낸 알림 한 건. 같은 알림은 한 번만 남는다(유니크 제약). */
@Entity
@Table(name = "notification_logs", uniqueConstraints = @UniqueConstraint(name = "uk_notification_logs",
        columnNames = {"user_id", "job_id", "deadline", "days_before"}))
class NotificationLogJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "job_id", nullable = false, length = 200)
    private String jobId;

    @Column(name = "deadline", nullable = false)
    private LocalDate deadline;

    @Column(name = "days_before", nullable = false)
    private int daysBefore;

    @Column(name = "sent_at", nullable = false)
    private Instant sentAt;

    protected NotificationLogJpaEntity() {
    }

    NotificationLogJpaEntity(Long userId, String jobId, LocalDate deadline, int daysBefore, Instant sentAt) {
        this.userId = userId;
        this.jobId = jobId;
        this.deadline = deadline;
        this.daysBefore = daysBefore;
        this.sentAt = sentAt;
    }
}
