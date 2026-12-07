package com.moajob.notification.application.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.moajob.global.config.NotificationProperties;
import com.moajob.interest.application.port.in.FindUpcomingInterestsUseCase.UpcomingInterest;
import com.moajob.job.application.port.in.GetRecommendedDeadlinesUseCase.JobDeadline;
import com.moajob.notification.application.port.out.EmailSenderPort;
import com.moajob.notification.application.port.out.NotificationLogRepositoryPort;
import com.moajob.notification.application.port.out.NotificationSettingRepositoryPort;
import com.moajob.notification.domain.NotificationSetting;
import com.moajob.user.application.port.in.GetMyInfoUseCase.MyInfo;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class DeadlineAlertServiceTest {

    // UTC로는 12월 6일 15:30이지만 한국은 12월 7일 00:30이다. 기준일은 한국 날짜(12-07)여야 한다.
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-06T15:30:00Z"), ZoneOffset.UTC);
    private static final LocalDate TODAY_KST = LocalDate.of(2026, 12, 7);

    private final List<NotificationSetting> settings = new ArrayList<>();
    private final Map<Long, List<UpcomingInterest>> interests = new HashMap<>();
    private final Map<Long, Set<String>> savedJobIds = new HashMap<>();
    private final Map<Long, List<JobDeadline>> recommended = new HashMap<>();
    private final Set<Long> recommendationFails = new HashSet<>();
    private final Set<String> sentLog = new HashSet<>();
    private final List<String[]> outbox = new ArrayList<>();
    private boolean mailAvailable = true;
    private String failMailTo;

    private final DeadlineAlertService service = new DeadlineAlertService(
            new FakeSettings(), new FakeLog(),
            (userId, from, to) -> interests.getOrDefault(userId, List.of()).stream()
                    .filter(i -> !i.deadline().isBefore(from) && !i.deadline().isAfter(to)).toList(),
            (userId, jobIds) -> jobIds.stream().filter(savedJobIds.getOrDefault(userId, Set.of())::contains)
                    .collect(Collectors.toSet()),
            (userId, limit) -> {
                if (recommendationFails.contains(userId)) {
                    throw new IllegalStateException("AI down");
                }
                return recommended.getOrDefault(userId, List.of());
            },
            userId -> new MyInfo(userId, "회원" + userId),
            new FakeMail(),
            new NotificationProperties(false, "", "noreply@moajob.test", "https://moajob.example", 20),
            CLOCK);

    @Test
    void sends_one_mail_with_interest_d3_and_recommended_d1_using_korean_date() {
        settings.add(new NotificationSetting(1L, "a@example.com", true, List.of(3, 1)));
        interests.put(1L, List.of(
                new UpcomingInterest("i3", "관심3", "당근", TODAY_KST.plusDays(3), null),
                new UpcomingInterest("i2", "관심2", "당근", TODAY_KST.plusDays(2), null)));
        // 12-08T14:59:59Z = 한국 12-08 23:59:59 → 한국 날짜로 D-1. UTC 날짜로만 세면 D-2가 되어 빠진다.
        recommended.put(1L, List.of(
                new JobDeadline("r1", "추천1", "토스", Instant.parse("2026-12-08T14:59:59Z"), null),
                new JobDeadline("r5", "추천5", "토스", Instant.parse("2026-12-11T14:59:59Z"), null)));

        assertThat(service.sendDueAlerts()).isEqualTo(1);

        assertThat(outbox).hasSize(1);
        assertThat(outbox.get(0)[0]).isEqualTo("a@example.com");
        assertThat(outbox.get(0)[1]).isEqualTo("[모아잡] 마감 임박 공고 2건");
        assertThat(outbox.get(0)[2]).contains("[D-1] 토스 - 추천1 (맞춤 추천)", "[D-3] 당근 - 관심3 (관심 공고)")
                .doesNotContain("관심2", "추천5");
    }

    @Test
    void same_alert_is_not_sent_twice_on_rerun() {
        settings.add(new NotificationSetting(1L, "a@example.com", true, List.of(3)));
        interests.put(1L, List.of(new UpcomingInterest("i3", "관심3", "당근", TODAY_KST.plusDays(3), null)));

        assertThat(service.sendDueAlerts()).isEqualTo(1);
        assertThat(service.sendDueAlerts()).isZero();
        assertThat(outbox).hasSize(1);
    }

    @Test
    void recommended_job_saved_as_interest_is_left_to_interest_status() {
        // 지원 완료한 관심 공고는 interests 조회에서 이미 빠진다. 같은 공고가 추천에 있어도 보내면 안 된다.
        settings.add(new NotificationSetting(1L, "a@example.com", true, List.of(1)));
        savedJobIds.put(1L, Set.of("applied"));
        recommended.put(1L, List.of(new JobDeadline("applied", "지원함", "토스",
                Instant.parse("2026-12-08T05:00:00Z"), null)));

        assertThat(service.sendDueAlerts()).isZero();
        assertThat(outbox).isEmpty();
    }

    @Test
    void ai_failure_still_sends_interest_alerts_and_mail_failure_does_not_stop_others() {
        settings.add(new NotificationSetting(1L, "fail@example.com", true, List.of(3)));
        settings.add(new NotificationSetting(2L, "b@example.com", true, List.of(3)));
        interests.put(1L, List.of(new UpcomingInterest("i", "t", "c", TODAY_KST.plusDays(3), null)));
        interests.put(2L, List.of(new UpcomingInterest("i", "t", "c", TODAY_KST.plusDays(3), null)));
        recommendationFails.add(2L);
        failMailTo = "fail@example.com";

        assertThat(service.sendDueAlerts()).isEqualTo(1);
        assertThat(outbox).extracting(m -> m[0]).containsExactly("b@example.com");
        // 실패한 회원은 기록하지 않아 다음 실행에서 다시 시도된다.
        assertThat(sentLog).containsExactly("2|i|2026-12-10|3");
    }

    @Test
    void nothing_is_sent_without_mail_configuration() {
        mailAvailable = false;
        settings.add(new NotificationSetting(1L, "a@example.com", true, List.of(3)));
        interests.put(1L, List.of(new UpcomingInterest("i", "t", "c", TODAY_KST.plusDays(3), null)));

        assertThat(service.sendDueAlerts()).isZero();
        assertThat(sentLog).isEmpty();
    }

    private class FakeSettings implements NotificationSettingRepositoryPort {
        @Override
        public Optional<NotificationSetting> find(Long userId) {
            return settings.stream().filter(s -> s.userId().equals(userId)).findFirst();
        }

        @Override
        public NotificationSetting save(NotificationSetting setting) {
            settings.add(setting);
            return setting;
        }

        @Override
        public List<NotificationSetting> findEnabledAfter(Long afterUserId, int limit) {
            return settings.stream().filter(s -> s.enabled() && s.userId() > afterUserId).limit(limit).toList();
        }
    }

    private class FakeLog implements NotificationLogRepositoryPort {
        @Override
        public boolean isSent(Long userId, String jobId, LocalDate deadline, int daysBefore) {
            return sentLog.contains(userId + "|" + jobId + "|" + deadline + "|" + daysBefore);
        }

        @Override
        public void markSent(Long userId, Collection<SentAlert> alerts) {
            alerts.forEach(a -> sentLog.add(userId + "|" + a.jobId() + "|" + a.deadline() + "|" + a.daysBefore()));
        }
    }

    private class FakeMail implements EmailSenderPort {
        @Override
        public boolean isAvailable() {
            return mailAvailable;
        }

        @Override
        public void send(String to, String subject, String body) {
            if (to.equals(failMailTo)) {
                throw new IllegalStateException("smtp down");
            }
            outbox.add(new String[]{to, subject, body});
        }
    }
}
