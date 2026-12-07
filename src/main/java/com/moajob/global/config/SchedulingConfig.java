package com.moajob.global.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** 테스트나 여러 대를 띄울 때 한 곳에서만 돌리도록 끌 수 있게 설정으로 둔다. */
@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "moajob.notification.scheduler-enabled", havingValue = "true", matchIfMissing = true)
public class SchedulingConfig {
}
