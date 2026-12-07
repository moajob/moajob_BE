package com.moajob.notification.application.service;

import com.moajob.global.config.NotificationProperties;
import com.moajob.interest.application.port.in.FindSavedJobIdsUseCase;
import com.moajob.interest.application.port.in.FindUpcomingInterestsUseCase;
import com.moajob.interest.application.port.in.FindUpcomingInterestsUseCase.UpcomingInterest;
import com.moajob.job.application.port.in.GetRecommendedDeadlinesUseCase;
import com.moajob.job.application.port.in.GetRecommendedDeadlinesUseCase.JobDeadline;
import com.moajob.notification.application.port.in.SendDeadlineAlertsUseCase;
import com.moajob.notification.application.port.out.EmailSenderPort;
import com.moajob.notification.application.port.out.NotificationLogRepositoryPort;
import com.moajob.notification.application.port.out.NotificationLogRepositoryPort.SentAlert;
import com.moajob.notification.application.port.out.NotificationSettingRepositoryPort;
import com.moajob.notification.domain.DeadlineAlert;
import com.moajob.notification.domain.DeadlineAlertMail;
import com.moajob.notification.domain.NotificationSetting;
import com.moajob.user.application.port.in.GetMyInfoUseCase;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * 하루 한 번, 알림을 켠 회원마다 마감 임박 공고(관심 공고 중 지원 완료가 아닌 것 + 맞춤 추천)를 모아 메일 한 통으로 보낸다.
 * 회원 한 명이 실패해도 다음 회원은 계속 보낸다. 로그에는 회원 id와 건수만 남긴다(메일 주소는 개인정보).
 */
@Service
public class DeadlineAlertService implements SendDeadlineAlertsUseCase {

    /**
     * 마감일 계산은 한국 날짜 기준이다(2026-12-07 결정). 사용자가 모두 한국에 있고,
     * AI가 주는 관심 공고 마감일도 한국 날짜("YYYY-MM-DD")라 기준을 하나로 맞춘다.
     */
    static final ZoneId ALERT_ZONE = ZoneId.of("Asia/Seoul");
    private static final int PAGE_SIZE = 100;
    private static final Logger log = LoggerFactory.getLogger(DeadlineAlertService.class);

    private final NotificationSettingRepositoryPort settingRepository;
    private final NotificationLogRepositoryPort logRepository;
    private final FindUpcomingInterestsUseCase findUpcomingInterestsUseCase;
    private final FindSavedJobIdsUseCase findSavedJobIdsUseCase;
    private final GetRecommendedDeadlinesUseCase getRecommendedDeadlinesUseCase;
    private final GetMyInfoUseCase getMyInfoUseCase;
    private final EmailSenderPort emailSender;
    private final NotificationProperties properties;
    private final Clock clock;

    public DeadlineAlertService(NotificationSettingRepositoryPort settingRepository,
                                NotificationLogRepositoryPort logRepository,
                                FindUpcomingInterestsUseCase findUpcomingInterestsUseCase,
                                FindSavedJobIdsUseCase findSavedJobIdsUseCase,
                                GetRecommendedDeadlinesUseCase getRecommendedDeadlinesUseCase,
                                GetMyInfoUseCase getMyInfoUseCase, EmailSenderPort emailSender,
                                NotificationProperties properties, Clock clock) {
        this.settingRepository = settingRepository;
        this.logRepository = logRepository;
        this.findUpcomingInterestsUseCase = findUpcomingInterestsUseCase;
        this.findSavedJobIdsUseCase = findSavedJobIdsUseCase;
        this.getRecommendedDeadlinesUseCase = getRecommendedDeadlinesUseCase;
        this.getMyInfoUseCase = getMyInfoUseCase;
        this.emailSender = emailSender;
        this.properties = properties;
        this.clock = clock;
    }

    // 트랜잭션을 걸지 않는다. 추천(AI 호출)과 메일 발송이 느려 회원 수만큼 DB 연결을 오래 붙잡게 된다.
    @Override
    public int sendDueAlerts() {
        if (!emailSender.isAvailable()) {
            log.warn("메일 서버 또는 보내는 주소 설정이 없어 마감 알림을 보내지 않습니다.");
            return 0;
        }
        LocalDate today = LocalDate.now(clock.withZone(ALERT_ZONE));
        int sent = 0;
        Long after = 0L;
        while (true) {
            List<NotificationSetting> page = settingRepository.findEnabledAfter(after, PAGE_SIZE);
            for (NotificationSetting setting : page) {
                try {
                    if (sendTo(setting, today)) {
                        sent++;
                    }
                } catch (RuntimeException e) {
                    log.warn("마감 알림 발송 실패 userId={}: {}", setting.userId(), e.getClass().getSimpleName());
                }
            }
            if (page.size() < PAGE_SIZE) {
                break;
            }
            after = page.get(page.size() - 1).userId();
        }
        log.info("마감 알림 메일 {}통 보냄 (기준일 {})", sent, today);
        return sent;
    }

    private boolean sendTo(NotificationSetting setting, LocalDate today) {
        List<DeadlineAlert> alerts = collectDue(setting, today);
        if (alerts.isEmpty()) {
            return false;
        }
        String nickname = getMyInfoUseCase.getMyInfo(setting.userId()).nickname();
        DeadlineAlertMail mail = DeadlineAlertMail.compose(nickname, alerts, properties.frontendBaseUrl());
        emailSender.send(setting.email(), mail.subject(), mail.body());
        logRepository.markSent(setting.userId(), alerts.stream()
                .map(a -> new SentAlert(a.jobId(), a.deadline(), a.daysBefore()))
                .toList());
        return true;
    }

    /** 관심 공고(지원 완료 제외)와 관심 공고가 아닌 추천 공고 중 오늘이 D-n인 것. 이미 보낸 알림은 뺀다. */
    List<DeadlineAlert> collectDue(NotificationSetting setting, LocalDate today) {
        Map<String, DeadlineAlert> byJob = new LinkedHashMap<>();
        for (UpcomingInterest i : findUpcomingInterestsUseCase.findUpcoming(setting.userId(), today,
                setting.lookAheadUntil(today))) {
            addIfDue(byJob, setting, today, new DeadlineAlert(i.jobId(), i.title(), i.company(), i.deadline(), 0,
                    i.sourceUrl(), true));
        }
        List<JobDeadline> recommended = recommendedDeadlines(setting.userId());
        // 관심 공고로 저장한 공고는 위에서 상태(지원 완료 제외)를 보고 이미 골랐다. 추천 쪽에서 다시 넣으면
        // 지원 완료한 공고까지 알림이 가므로 뺀다.
        Set<String> saved = findSavedJobIdsUseCase.findSavedJobIds(setting.userId(),
                recommended.stream().map(JobDeadline::jobId).toList());
        for (JobDeadline j : recommended) {
            if (saved.contains(j.jobId())) {
                continue;
            }
            LocalDate deadline = j.deadline().atZone(ALERT_ZONE).toLocalDate();
            addIfDue(byJob, setting, today, new DeadlineAlert(j.jobId(), j.title(), j.company(), deadline, 0,
                    j.sourceUrl(), false));
        }
        return new ArrayList<>(byJob.values());
    }

    private void addIfDue(Map<String, DeadlineAlert> byJob, NotificationSetting setting, LocalDate today,
                          DeadlineAlert candidate) {
        if (byJob.containsKey(candidate.jobId())) {
            return;
        }
        int days = setting.dueDaysBefore(candidate.deadline(), today);
        if (days < 0 || logRepository.isSent(setting.userId(), candidate.jobId(), candidate.deadline(), days)) {
            return;
        }
        byJob.put(candidate.jobId(), new DeadlineAlert(candidate.jobId(), candidate.title(), candidate.company(),
                candidate.deadline(), days, candidate.sourceUrl(), candidate.saved()));
    }

    /** 추천은 AI를 거친다. AI가 실패해도 관심 공고 알림은 보내도록 빈 목록으로 넘어간다. */
    private List<JobDeadline> recommendedDeadlines(Long userId) {
        if (properties.recommendationLimit() == 0) {
            return List.of();
        }
        try {
            return getRecommendedDeadlinesUseCase.getRecommendedDeadlines(userId, properties.recommendationLimit());
        } catch (RuntimeException e) {
            log.warn("마감 알림용 추천 조회 실패 userId={}, 관심 공고만 보냅니다: {}", userId, e.getClass().getSimpleName());
            return List.of();
        }
    }
}
