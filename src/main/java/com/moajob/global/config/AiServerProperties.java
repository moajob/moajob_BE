package com.moajob.global.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "moajob.ai")
public record AiServerProperties(String baseUrl, Duration connectTimeout, Duration readTimeout) {
}
