package com.moajob.notification.adapter.out.persistence;

import com.moajob.notification.application.port.out.NotificationSettingRepositoryPort;
import com.moajob.notification.domain.NotificationSetting;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

@Component
class NotificationSettingPersistenceAdapter implements NotificationSettingRepositoryPort {

    private final NotificationSettingJpaRepository jpaRepository;

    NotificationSettingPersistenceAdapter(NotificationSettingJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Optional<NotificationSetting> find(Long userId) {
        return jpaRepository.findById(userId).map(NotificationSettingJpaEntity::toDomain);
    }

    // 서비스 트랜잭션 안에서 불린다. 있으면 고치고(변경 감지), 없으면 새로 넣는다.
    @Override
    public NotificationSetting save(NotificationSetting setting) {
        NotificationSettingJpaEntity entity = jpaRepository.findById(setting.userId())
                .orElseGet(() -> new NotificationSettingJpaEntity(setting.userId()));
        entity.replaceWith(setting);
        return jpaRepository.save(entity).toDomain();
    }

    @Override
    public List<NotificationSetting> findEnabledAfter(Long afterUserId, int limit) {
        return jpaRepository.findByEnabledTrueAndUserIdGreaterThanOrderByUserIdAsc(afterUserId,
                        PageRequest.of(0, limit)).stream()
                .map(NotificationSettingJpaEntity::toDomain)
                .toList();
    }
}
