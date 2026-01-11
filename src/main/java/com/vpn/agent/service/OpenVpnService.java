package com.vpn.agent.service;

import com.vpn.agent.config.AgentProperties;
import com.vpn.agent.model.ClientInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.*;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.util.*;
import java.util.regex.*;

@Service
public class OpenVpnService {

    private static final Logger log = LoggerFactory.getLogger(OpenVpnService.class);
    private static final Pattern CLIENT_PATTERN = Pattern.compile("^V\\s+.*?\\s+.*?\\s+.*?\\s+/CN=(.+)$");

    private final AgentProperties properties;

    public OpenVpnService(AgentProperties properties) {
        this.properties = properties;
    }

    public List<ClientInfo> listClients() {
        var clients = new ArrayList<ClientInfo>();
        var indexPath = Path.of("/etc/openvpn/easy-rsa/pki/index.txt");

        if (!Files.exists(indexPath)) {
            log.warn("index.txt not found at {}", indexPath);
            return clients;
        }

        try {
            var lines = Files.readAllLines(indexPath);
            for (var line : lines) {
                var matcher = CLIENT_PATTERN.matcher(line);
                if (matcher.find()) {
                    var clientName = matcher.group(1);
                    if (!clientName.equals("server")) {
                        var configPath = Path.of(properties.clientsDir(), clientName + ".ovpn");
                        clients.add(new ClientInfo(
                                clientName,
                                LocalDateTime.now(),
                                Files.exists(configPath)
                        ));
                    }
                }
            }
        } catch (IOException e) {
            log.error("Failed to read index.txt", e);
        }

        return clients;
    }

    public byte[] createClient(String clientName) throws Exception {
        validateClientName(clientName);
        log.info("Creating client: {}", clientName);

        var pb = new ProcessBuilder(
                "/bin/bash", "-c",
                "echo -e '1\\n%s\\n1' | %s".formatted(clientName, properties.openvpnScript())
        );
        pb.redirectErrorStream(true);

        var process = pb.start();
        var output = readProcessOutput(process);
        var exitCode = process.waitFor();

        if (exitCode != 0) {
            log.error("Script failed with code {}: {}", exitCode, output);
            throw new RuntimeException("Failed to create client: " + output);
        }

        var configPath = Path.of(properties.clientsDir(), clientName + ".ovpn");
        if (!Files.exists(configPath)) {
            throw new RuntimeException("Config file not created: " + configPath);
        }

        log.info("Client created successfully: {}", clientName);
        return Files.readAllBytes(configPath);
    }

    public void revokeClient(String clientName) throws Exception {
        validateClientName(clientName);
        log.info("Revoking client: {}", clientName);

        var clients = listClients();
        var clientIndex = -1;
        for (int i = 0; i < clients.size(); i++) {
            if (clients.get(i).name().equals(clientName)) {
                clientIndex = i + 1;
                break;
            }
        }

        if (clientIndex == -1) {
            throw new RuntimeException("Client not found: " + clientName);
        }

        var pb = new ProcessBuilder(
                "/bin/bash", "-c",
                "echo -e '2\\n%d\\ny' | %s".formatted(clientIndex, properties.openvpnScript())
        );
        pb.redirectErrorStream(true);

        var process = pb.start();
        var output = readProcessOutput(process);
        var exitCode = process.waitFor();

        if (exitCode != 0) {
            log.error("Revoke failed with code {}: {}", exitCode, output);
            throw new RuntimeException("Failed to revoke client: " + output);
        }

        var configPath = Path.of(properties.clientsDir(), clientName + ".ovpn");
        Files.deleteIfExists(configPath);

        log.info("Client revoked successfully: {}", clientName);
    }

    public byte[] getClientConfig(String clientName) throws IOException {
        var configPath = Path.of(properties.clientsDir(), clientName + ".ovpn");
        if (!Files.exists(configPath)) {
            throw new FileNotFoundException("Config not found for: " + clientName);
        }
        return Files.readAllBytes(configPath);
    }

    private void validateClientName(String name) {
        if (name == null || !name.matches("^[a-zA-Z0-9_-]{1,32}$")) {
            throw new IllegalArgumentException(
                    "Invalid client name. Use only letters, numbers, - and _ (max 32 chars)");
        }
    }

    private String readProcessOutput(Process process) throws IOException {
        try (var reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
            var sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append("\n");
            }
            return sb.toString();
        }
    }
}
