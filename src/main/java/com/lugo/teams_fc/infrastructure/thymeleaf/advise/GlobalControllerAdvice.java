package com.lugo.teams_fc.infrastructure.thymeleaf.advise;

import com.lugo.teams_fc.application.dto.leagueDTO.LeagueDTO;
import com.lugo.teams_fc.application.service.LeagueService;
import com.lugo.teams_fc.application.service.serviceImpl.league.ActiveLeagueService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@Slf4j
@ControllerAdvice
@RequiredArgsConstructor
public class GlobalControllerAdvice {

    private final ActiveLeagueService activeLeagueService;
    private final LeagueService leagueService;


    @ModelAttribute("currentUserLeague")
    public String getCurrentUserLeagueName() {
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
                return null;
            }
            Long leagueId = activeLeagueService.getCurrentLeagueId();
            if (leagueId == null) {
                return null; // El usuario no tiene liga
            }
            LeagueDTO league = leagueService.getPublicLeagueById(leagueId);
            return league.getName();
        } catch (Exception e) {
            log.debug("No se pudo obtener la liga del usuario: {}", e.getMessage());
            return null;
        }
    }
}