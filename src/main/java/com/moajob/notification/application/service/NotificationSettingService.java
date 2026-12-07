package com.moajob.notification.application.service;

import com.moajob.global.error.BusinessException;
import com.moajob.global.error.ErrorCode;
import com.moajob.notification.application.port.in.NotificationSettingUseCase;
import com.moajob.notification.application.port.out.NotificationSettingRepositoryPort;
import com.moajob.notification.domain.NotificationSetting;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationSettingService implements NotificationSettingUseCase {

    private final NotificationSettingRepositoryPort repository;

    public NotificationSettingService(NotificationSettingRepositoryPort repository) {
        this.repository = repository;
    }

    @Override
    @Transactional(readOnly = true)
    public NotificationSetting get(Long userId) {
        return repository.find(userId).orElseGet(() -> NotificationSetting.defaultFor(userId));
    }

    @Override
    @Transactional
    public NotificationSetting update(Long userId, String email, boolean enabled, List<Integer> daysBefore) {
        NotificationSetting setting;
        try {
            setting = new NotificationSetting(userId, email, enabled, daysBefore);
        } catch (IllegalArgumentException e) {
            // 컨트롤러 검증을 지나도 "켜기 + 메일 없음" 같은 조합 규칙은 도메인에서 걸린다. 사용자에게는 400으로 알린다.
            throw new BusinessException(ErrorCode.INVALID_REQUEST,
                    enabled && (email == null || email.isBlank())
                            ? "알림을 켜려면 메일 주소를 입력해 주세요."
                            : "알림 설정 값이 올바르지 않습니다.");
        }
        return repository.save(setting);
    }
}
