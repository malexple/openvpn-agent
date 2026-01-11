package com.vpn.agent.security;

import com.vpn.agent.config.AgentProperties;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
@Order(1)
public class ApiKeyFilter implements Filter {

    private static final String API_KEY_HEADER = "X-API-Key";
    private final AgentProperties agentProperties;

    public ApiKeyFilter(AgentProperties agentProperties) {
        this.agentProperties = agentProperties;
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response,
                         FilterChain chain) throws IOException, ServletException {
        var req = (HttpServletRequest) request;
        var res = (HttpServletResponse) response;
        var path = req.getRequestURI();

        if (path.equals("/api/health")) {
            chain.doFilter(request, response);
            return;
        }

        if (path.startsWith("/api/")) {
            var apiKey = req.getHeader(API_KEY_HEADER);
            if (apiKey == null || !apiKey.equals(agentProperties.apiKey())) {
                res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                res.setContentType("application/json");
                res.getWriter().write("{\"error\": \"Invalid API key\"}");
                return;
            }
        }

        chain.doFilter(request, response);
    }
}
