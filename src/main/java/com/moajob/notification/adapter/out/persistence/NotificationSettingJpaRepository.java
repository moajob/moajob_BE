package com.moajob.notification.adapter.out.persistence;

import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

interface NotificationSettingJpaRepository extends JpaRepository<NotificationSettingJpaEntity, Long> {

    List<NotificationSettingJpaEntity> findByEnabledTrueAndUserIdGreaterThanOrderByUserIdAsc(Long userId,
                                                                                          Pageable pageable);
}
