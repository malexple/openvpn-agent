package com.vpn.agent.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "telegram")
public record TelegramProperties(
        String botToken,
        String botUsername,
        String registrationSecret,
        Integer heartbeatIntervalSeconds
) {
    public TelegramProperties {
        if (heartbeatIntervalSeconds == null) heartbeatIntervalSeconds = 30;
    }
}
