package com.vpn.agent.service;

import com.vpn.agent.config.AgentProperties;
import com.vpn.agent.config.TelegramProperties;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.*;
import java.nio.charset.StandardCharsets;

@Service
public class TelegramRegistrationService {

    private static final Logger log = LoggerFactory.getLogger(TelegramRegistrationService.class);

    private final AgentProperties agentProperties;
    private final TelegramProperties telegramProperties;
    private final HttpClient httpClient = HttpClient.newHttpClient();

    public TelegramRegistrationService(AgentProperties agentProperties,
                                       TelegramProperties telegramProperties) {
        this.agentProperties = agentProperties;
        this.telegramProperties = telegramProperties;
    }

    @PostConstruct
    public void init() {
        register();
    }

    public void register() {
        var message = """
                🟢 REGISTER
                secret:%s
                name:%s
                url:%s
                apikey:%s
                """.formatted(
                telegramProperties.registrationSecret(),
                agentProperties.name(),
                agentProperties.publicUrl(),
                agentProperties.apiKey()
        );

        sendToBot(message);
        log.info("Registration message sent to bot");
    }

    @Scheduled(fixedRateString = "${telegram.heartbeat-interval-seconds:30}000")
    public void heartbeat() {
        var message = """
                💓 HEARTBEAT
                secret:%s
                name:%s
                """.formatted(
                telegramProperties.registrationSecret(),
                agentProperties.name()
        );

        sendToBot(message);
        log.debug("Heartbeat sent");
    }

    private void sendToBot(String text) {
        try {
            var url = "https://api.telegram.org/bot%s/sendMessage?chat_id=%s&text=%s".formatted(
                    telegramProperties.botToken(),
                    telegramProperties.botUsername(),
                    URLEncoder.encode(text, StandardCharsets.UTF_8)
            );

            var request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .GET()
                    .build();

            httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                    .thenAccept(response -> {
                        if (response.statusCode() != 200) {
                            log.warn("Telegram API error: {}", response.body());
                        }
                    })
                    .exceptionally(e -> {
                        log.error("Failed to send message to bot", e);
                        return null;
                    });

        } catch (Exception e) {
            log.error("Failed to send message to Telegram", e);
        }
    }
}
