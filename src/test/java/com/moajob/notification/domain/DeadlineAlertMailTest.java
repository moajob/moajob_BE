package com.moajob.notification.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class DeadlineAlertMailTest {

    @Test
    void plain_text_mail_lists_soonest_first_with_encoded_links() {
        DeadlineAlertMail mail = DeadlineAlertMail.compose("환희", List.of(
                new DeadlineAlert("jumpit#1", "백엔드 <script>", "당근", LocalDate.of(2026, 12, 10), 3,
                        "https://jumpit.example/1", true),
                new DeadlineAlert("gh#toss#2", "서버", "토스", LocalDate.of(2026, 12, 8), 1, null, false),
                new DeadlineAlert("x", "오늘", "쿠팡", LocalDate.of(2026, 12, 7), 0, null, false)),
                "https://moajob.example");

        assertThat(mail.subject()).isEqualTo("[모아잡] 마감 임박 공고 3건");
        String body = mail.body();
        assertThat(body).startsWith("환희님,");
        assertThat(body.indexOf("[오늘 마감] 쿠팡")).isLessThan(body.indexOf("[D-1] 토스"));
        assertThat(body.indexOf("[D-1] 토스")).isLessThan(body.indexOf("[D-3] 당근"));
        assertThat(body).contains("백엔드 <script> (관심 공고)");
        assertThat(body).contains("https://moajob.example/resumes/tailor?jobId=jumpit%231");
        assertThat(body).contains("공고 원문: https://jumpit.example/1");
        assertThat(body).contains("https://moajob.example/settings/notifications");
        assertThat(body.split("공고 원문").length - 1).isEqualTo(1);
    }
}
