package com.moajob.notification.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.moajob.global.config.ClockConfig;
import com.moajob.notification.application.port.out.NotificationLogRepositoryPort.SentAlert;
import com.moajob.notification.domain.NotificationSetting;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.context.annotation.Import;

@DataJpaTest
@Import({NotificationSettingPersistenceAdapter.class, NotificationLogPersistenceAdapter.class, ClockConfig.class})
class NotificationPersistenceAdapterTest {

    @Autowired
    NotificationSettingPersistenceAdapter settings;

    @Autowired
    NotificationLogPersistenceAdapter logs;

    @Autowired
    TestEntityManager em;

    @Test
    void setting_round_trip_update_and_enabled_paging_by_user_id() {
        settings.save(new NotificationSetting(3L, "c@example.com", true, List.of(1, 3)));
        settings.save(new NotificationSetting(1L, "a@example.com", true, List.of(3)));
        settings.save(new NotificationSetting(2L, null, false, List.of(3, 1)));
        settings.save(new NotificationSetting(1L, "a2@example.com", true, List.of(7, 0)));
        em.flush();
        em.clear();

        NotificationSetting one = settings.find(1L).orElseThrow();
        assertThat(one.email()).isEqualTo("a2@example.com");
        assertThat(one.daysBefore()).containsExactly(7, 0);
        assertThat(settings.find(3L).orElseThrow().daysBefore()).containsExactly(3, 1);
        assertThat(settings.findEnabledAfter(0L, 1)).extracting(NotificationSetting::userId).containsExactly(1L);
        assertThat(settings.findEnabledAfter(1L, 10)).extracting(NotificationSetting::userId).containsExactly(3L);
    }

    @Test
    void sent_log_is_matched_by_user_job_deadline_and_day() {
        LocalDate deadline = LocalDate.of(2026, 12, 10);
        logs.markSent(1L, List.of(new SentAlert("jumpit#1", deadline, 3)));
        em.flush();

        assertThat(logs.isSent(1L, "jumpit#1", deadline, 3)).isTrue();
        assertThat(logs.isSent(1L, "jumpit#1", deadline, 1)).isFalse();
        assertThat(logs.isSent(1L, "jumpit#1", deadline.plusDays(7), 3)).isFalse(); // 마감일이 미뤄진 공고
        assertThat(logs.isSent(2L, "jumpit#1", deadline, 3)).isFalse();
    }
}
