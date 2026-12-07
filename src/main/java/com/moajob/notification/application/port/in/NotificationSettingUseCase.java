package com.moajob.notification.application.port.in;

import com.moajob.notification.domain.NotificationSetting;
import java.util.List;

/** F-06 내 마감 알림 설정. 설정한 적이 없으면 기본값(꺼짐, D-3·D-1). */
public interface NotificationSettingUseCase {

    NotificationSetting get(Long userId);

    /** 알림을 켜려면 메일 주소가 있어야 한다(없으면 INVALID_REQUEST). */
    NotificationSetting update(Long userId, String email, boolean enabled, List<Integer> daysBefore);
}
