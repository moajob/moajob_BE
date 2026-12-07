package com.moajob.notification.application.port.out;

import com.moajob.notification.domain.NotificationSetting;
import java.util.List;
import java.util.Optional;

public interface NotificationSettingRepositoryPort {

    Optional<NotificationSetting> find(Long userId);

    NotificationSetting save(NotificationSetting setting);

    /** 알림을 켠 회원을 userId 순으로 afterUserId 다음부터 limit명. 회원이 많아도 나눠 읽으려는 것이다. */
    List<NotificationSetting> findEnabledAfter(Long afterUserId, int limit);
}
