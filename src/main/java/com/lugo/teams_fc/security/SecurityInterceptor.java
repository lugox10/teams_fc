package com.lugo.teams_fc.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Arrays;
import java.util.List;

@Component
public class SecurityInterceptor implements HandlerInterceptor {

    // Dominios permitidos (producción)
    private static final List<String> ALLOWED_DOMAINS = Arrays.asList(
            "teams-fc.com",
            "www.teams-fc.com"
    );

    // IPs permitidas (opcional, incluye localhost)
    private static final List<String> ALLOWED_IPS = Arrays.asList(
            "127.0.0.1",
            "0:0:0:0:0:0:0:1",
            "142.93.176.95"   // IP de tu Droplet (opcional)
    );

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String host = request.getServerName();
        String remoteAddr = request.getRemoteAddr();

        // 1. Permitir localhost (para desarrollo)
        if (isLocalhost(host, remoteAddr)) {
            return true;
        }

        // 2. Permitir si el dominio está en la lista blanca
        if (isAllowedDomain(host)) {
            return true;
        }

        // 3. Permitir si la IP está en la lista blanca
        if (isAllowedIp(remoteAddr)) {
            return true;
        }

        // 4. Permitir dominios de ngrok (cualquier subdominio .ngrok.io)
        if (host.endsWith(".ngrok.io")) {
            return true;
        }

        // 5. Bloquear cualquier otro
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setContentType("text/plain");
        response.getWriter().write("Acceso no autorizado. Este dominio/IP no está habilitado.");
        return false;
    }

    private boolean isLocalhost(String host, String ip) {
        return host.equals("localhost") ||
                host.equals("127.0.0.1") ||
                ip.equals("127.0.0.1") ||
                ip.equals("0:0:0:0:0:0:0:1") ||
                host.startsWith("localhost:");
    }

    private boolean isAllowedDomain(String host) {
        return ALLOWED_DOMAINS.stream().anyMatch(host::equalsIgnoreCase);
    }

    private boolean isAllowedIp(String ip) {
        return ALLOWED_IPS.contains(ip);
    }
}