package com.vpn.agent.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "agent")
public record AgentProperties(
        String name,
        String publicUrl,
        String apiKey,
        String openvpnScript,
        String clientsDir
) {
    public AgentProperties {
        if (openvpnScript == null) openvpnScript = "/root/openvpn-install.sh";
        if (clientsDir == null) clientsDir = "/root";
    }
}
