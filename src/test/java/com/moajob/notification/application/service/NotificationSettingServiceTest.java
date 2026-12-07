package com.moajob.notification.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.moajob.global.error.BusinessException;
import com.moajob.global.error.ErrorCode;
import com.moajob.notification.application.port.out.NotificationSettingRepositoryPort;
import com.moajob.notification.domain.NotificationSetting;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class NotificationSettingServiceTest {

    private final Map<Long, NotificationSetting> store = new HashMap<>();
    private final NotificationSettingService service = new NotificationSettingService(
            new NotificationSettingRepositoryPort() {
                @Override
                public Optional<NotificationSetting> find(Long userId) {
                    return Optional.ofNullable(store.get(userId));
                }

                @Override
                public NotificationSetting save(NotificationSetting s) {
                    store.put(s.userId(), s);
                    return s;
                }

                @Override
                public List<NotificationSetting> findEnabledAfter(Long afterUserId, int limit) {
                    return List.of();
                }
            });

    @Test
    void get_returns_default_until_saved() {
        assertThat(service.get(1L).enabled()).isFalse();

        service.update(1L, "me@example.com", true, List.of(1, 3));

        assertThat(service.get(1L).daysBefore()).containsExactly(3, 1);
        assertThat(service.get(1L).enabled()).isTrue();
    }

    @Test
    void enabling_without_email_is_400_with_clear_message() {
        assertThatThrownBy(() -> service.update(1L, null, true, List.of(3)))
                .isInstanceOfSatisfying(BusinessException.class, e -> {
                    assertThat(e.errorCode()).isEqualTo(ErrorCode.INVALID_REQUEST);
                    assertThat(e.getMessage()).isEqualTo("알림을 켜려면 메일 주소를 입력해 주세요.");
                });
        assertThatThrownBy(() -> service.update(1L, "bad", false, List.of(3)))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(ErrorCode.INVALID_REQUEST));
    }
}
