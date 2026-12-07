package com.moajob.notification.adapter.out.email;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.moajob.global.config.NotificationProperties;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

class SmtpEmailAdapterTest {

    private static NotificationProperties props(String from) {
        return new NotificationProperties(false, "", from, "https://moajob.example", 20);
    }

    @Test
    void sends_plain_text_from_configured_address() {
        JavaMailSender sender = mock(JavaMailSender.class);
        StaticListableBeanFactory beans = new StaticListableBeanFactory();
        beans.addBean("mailSender", sender);
        SmtpEmailAdapter adapter = new SmtpEmailAdapter(beans.getBeanProvider(JavaMailSender.class),
                props("noreply@moajob.test"));

        assertThat(adapter.isAvailable()).isTrue();
        adapter.send("me@example.com", "제목", "본문");

        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(sender).send(captor.capture());
        assertThat(captor.getValue().getFrom()).isEqualTo("noreply@moajob.test");
        assertThat(captor.getValue().getTo()).containsExactly("me@example.com");
        assertThat(captor.getValue().getText()).isEqualTo("본문");
    }

    @Test
    void unavailable_without_mail_server_or_from_address() {
        SmtpEmailAdapter noServer = new SmtpEmailAdapter(
                new StaticListableBeanFactory().getBeanProvider(JavaMailSender.class), props("noreply@moajob.test"));
        StaticListableBeanFactory beans = new StaticListableBeanFactory();
        beans.addBean("mailSender", mock(JavaMailSender.class));
        SmtpEmailAdapter noFrom = new SmtpEmailAdapter(beans.getBeanProvider(JavaMailSender.class), props(""));

        assertThat(noServer.isAvailable()).isFalse();
        assertThat(noFrom.isAvailable()).isFalse();
        assertThatThrownBy(() -> noServer.send("a@example.com", "s", "b")).isInstanceOf(IllegalStateException.class);
    }
}
