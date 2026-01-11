package com.vpn.agent.controller;

import com.vpn.agent.config.AgentProperties;
import com.vpn.agent.model.ClientInfo;
import com.vpn.agent.service.OpenVpnService;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ClientController {

    private final OpenVpnService openVpnService;
    private final AgentProperties agentProperties;

    public ClientController(OpenVpnService openVpnService, AgentProperties agentProperties) {
        this.openVpnService = openVpnService;
        this.agentProperties = agentProperties;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of(
                "status", "ok",
                "server", agentProperties.name()
        );
    }

    @GetMapping("/clients")
    public List<ClientInfo> listClients() {
        return openVpnService.listClients();
    }

    @PostMapping("/clients/{name}")
    public ResponseEntity<byte[]> createClient(@PathVariable String name) {
        try {
            var config = openVpnService.createClient(name);
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + name + ".ovpn")
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .body(config);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    @DeleteMapping("/clients/{name}")
    public ResponseEntity<Void> revokeClient(@PathVariable String name) {
        try {
            openVpnService.revokeClient(name);
            return ResponseEntity.noContent().build();
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/clients/{name}/config")
    public ResponseEntity<byte[]> getConfig(@PathVariable String name) {
        try {
            var config = openVpnService.getClientConfig(name);
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + name + ".ovpn")
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .body(config);
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }
}
