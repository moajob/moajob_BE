package com.moajob.notification.adapter.out.persistence;

import java.time.LocalDate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface NotificationLogJpaRepository extends JpaRepository<NotificationLogJpaEntity, Long> {

    // 메서드 이름으로 만들면 "...AndDaysBefore"의 Before를 날짜 비교 키워드로 읽어 버려 쿼리를 직접 적는다.
    @Query("select count(l) > 0 from NotificationLogJpaEntity l where l.userId = :userId and l.jobId = :jobId"
            + " and l.deadline = :deadline and l.daysBefore = :daysBefore")
    boolean isSent(@Param("userId") Long userId, @Param("jobId") String jobId,
                   @Param("deadline") LocalDate deadline, @Param("daysBefore") int daysBefore);
}
