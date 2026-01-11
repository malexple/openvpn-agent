package com.vpn.agent.model;

import java.time.LocalDateTime;

public record ClientInfo(
        String name,
        LocalDateTime createdAt,
        boolean hasConfig
) {}
