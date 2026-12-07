package com.moajob.notification.domain;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.List;

/**
 * 마감 알림 메일 본문. 공고 제목·회사 이름은 외부에서 수집한 값이라 HTML로 넣으면 그대로 실행될 수 있어 일반 텍스트 메일로 보낸다.
 */
public record DeadlineAlertMail(String subject, String body) {

    public static DeadlineAlertMail compose(String nickname, List<DeadlineAlert> alerts, String frontendBaseUrl) {
        List<DeadlineAlert> sorted = alerts.stream()
                .sorted(Comparator.comparingInt(DeadlineAlert::daysBefore).thenComparing(DeadlineAlert::company))
                .toList();
        String subject = "[모아잡] 마감 임박 공고 " + sorted.size() + "건";

        StringBuilder body = new StringBuilder();
        body.append(nickname).append("님, 마감이 다가오는 공고를 알려 드려요.\n\n");
        for (DeadlineAlert a : sorted) {
            body.append("■ ").append(dDay(a.daysBefore())).append(' ')
                    .append(a.company()).append(" - ").append(a.title())
                    .append(a.saved() ? " (관심 공고)" : " (맞춤 추천)").append('\n');
            body.append("  마감일: ").append(a.deadline()).append('\n');
            body.append("  이력서 수정: ").append(frontendBaseUrl).append("/resumes/tailor?jobId=")
                    .append(URLEncoder.encode(a.jobId(), StandardCharsets.UTF_8)).append('\n');
            if (a.sourceUrl() != null) {
                body.append("  공고 원문: ").append(a.sourceUrl()).append('\n');
            }
            body.append('\n');
        }
        body.append("알림 설정 변경·끄기: ").append(frontendBaseUrl).append("/settings/notifications\n");
        return new DeadlineAlertMail(subject, body.toString());
    }

    private static String dDay(int daysBefore) {
        return daysBefore == 0 ? "[오늘 마감]" : "[D-" + daysBefore + "]";
    }
}
