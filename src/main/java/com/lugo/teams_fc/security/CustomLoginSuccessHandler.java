package com.lugo.teams_fc.security;

import com.lugo.teams_fc.application.service.services.LeagueService;
import com.lugo.teams_fc.application.service.league.ActiveLeagueService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Slf4j
@Component
@RequiredArgsConstructor
public class CustomLoginSuccessHandler implements AuthenticationSuccessHandler {

    private final ActiveLeagueService activeLeagueService;
    private final LeagueService leagueService;

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request,
                                        HttpServletResponse response,
                                        Authentication authentication)
            throws IOException, ServletException {

        String contextPath = request.getContextPath();

        // 1. Verificar si el usuario tiene rol global ADMIN
        boolean isGlobalAdmin = authentication.getAuthorities().stream()
                .anyMatch(auth -> auth.getAuthority().equals("ROLE_ADMIN"));

        if (isGlobalAdmin) {
            log.info("Usuario con rol global ADMIN, redirigiendo a panel de admin global");
            response.sendRedirect(contextPath + "/web/adminHome/admin/panel");
            return;
        }

        // 2. Si no es admin global, verificar si es admin de alguna liga
        try {
            Long leagueId = activeLeagueService.getCurrentLeagueId();
            if (leagueId != null && leagueService.isCurrentUserAdminOfLeague(leagueId)) {
                log.info("Usuario es admin de la liga {}, redirigiendo a panel de liga", leagueId);
                response.sendRedirect(contextPath + "/web/league/admin/panel");
                return;
            }
        } catch (Exception e) {
            log.debug("Error al verificar admin de liga: {}", e.getMessage());
        }

        // 3. Si no es admin global ni admin de liga, va al home de player
        log.info("Usuario normal, redirigiendo a home de player");
        response.sendRedirect(contextPath + "/web/player/home");
    }
}