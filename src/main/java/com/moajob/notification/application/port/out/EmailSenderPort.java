package com.moajob.notification.application.port.out;

public interface EmailSenderPort {

    /** 메일 서버·보내는 주소 설정이 있어 보낼 수 있는지. 없으면 알림을 만들지 않고 건너뛴다. */
    boolean isAvailable();

    /** 일반 텍스트 메일. 실패하면 예외를 던진다. */
    void send(String to, String subject, String body);
}
