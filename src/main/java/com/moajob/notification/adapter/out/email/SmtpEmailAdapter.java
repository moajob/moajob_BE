package com.moajob.notification.adapter.out.email;

import com.moajob.global.config.NotificationProperties;
import com.moajob.notification.application.port.out.EmailSenderPort;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

/**
 * SMTP로 메일을 보낸다. 메일 서버(SPRING_MAIL_HOST 등)를 설정하지 않으면 Spring이 JavaMailSender를 만들지 않으므로
 * 그때는 보낼 수 없다고 알린다. 개발 환경에서 메일 설정 없이도 서버가 뜨게 하려는 것이다.
 */
@Component
class SmtpEmailAdapter implements EmailSenderPort {

    private final ObjectProvider<JavaMailSender> mailSender;
    private final NotificationProperties properties;

    SmtpEmailAdapter(ObjectProvider<JavaMailSender> mailSender, NotificationProperties properties) {
        this.mailSender = mailSender;
        this.properties = properties;
    }

    @Override
    public boolean isAvailable() {
        return mailSender.getIfAvailable() != null && !properties.mailFrom().isEmpty();
    }

    @Override
    public void send(String to, String subject, String body) {
        JavaMailSender sender = mailSender.getIfAvailable();
        if (sender == null || properties.mailFrom().isEmpty()) {
            throw new IllegalStateException("mail is not configured");
        }
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(properties.mailFrom());
        message.setTo(to);
        message.setSubject(subject);
        message.setText(body);
        sender.send(message);
    }
}
