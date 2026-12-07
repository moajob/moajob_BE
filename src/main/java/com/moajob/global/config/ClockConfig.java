package com.moajob.global.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** 시간 로직(가입 시각, 마감 알림)을 테스트에서 고정된 시각으로 바꿀 수 있게 Clock을 빈으로 주입한다. */
@Configuration
public class ClockConfig {

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
