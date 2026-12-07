package com.moajob.notification.adapter.out.persistence;

import com.moajob.notification.domain.NotificationSetting;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/** 회원당 한 행(user_id가 기본 키). D-n은 최대 5개라 "3,1"처럼 한 칸에 둔다. */
@Entity
@Table(name = "notification_settings", indexes = @Index(name = "idx_notification_settings_enabled", columnList = "enabled, user_id"))
class NotificationSettingJpaEntity {

    @Id
    @Column(name = "user_id")
    private Long userId;

    @Column(name = "email", length = NotificationSetting.MAX_EMAIL_LENGTH)
    private String email;

    @Column(name = "enabled", nullable = false)
    private boolean enabled;

    @Column(name = "days_before", nullable = false, length = 50)
    private String daysBefore;

    protected NotificationSettingJpaEntity() {
    }

    NotificationSettingJpaEntity(Long userId) {
        this.userId = userId;
    }

    void replaceWith(NotificationSetting s) {
        this.email = s.email();
        this.enabled = s.enabled();
        this.daysBefore = s.daysBefore().stream().map(String::valueOf).collect(Collectors.joining(","));
    }

    NotificationSetting toDomain() {
        List<Integer> days = Arrays.stream(daysBefore.split(",")).map(String::strip).filter(v -> !v.isEmpty())
                .map(Integer::valueOf).toList();
        return new NotificationSetting(userId, email, enabled, days);
    }
}
