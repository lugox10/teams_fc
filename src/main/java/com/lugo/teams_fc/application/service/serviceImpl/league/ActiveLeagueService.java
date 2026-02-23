package com.lugo.teams_fc.application.service.serviceImpl.league;

import com.lugo.teams_fc.domain.model.Player;
import com.lugo.teams_fc.domain.model.RoleType;
import com.lugo.teams_fc.domain.model.UserLeague;
import com.lugo.teams_fc.domain.repositories.PlayerRepository;
import com.lugo.teams_fc.domain.repositories.UserLeagueRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ActiveLeagueService {

    private final PlayerRepository playerRepository;
    private final UserLeagueRepository userLeagueRepository;

    public Long getCurrentLeagueId() {
        Player player = getCurrentPlayer();

        if (player.getRole() == RoleType.ADMIN) {
            // Admin: retorna su leagueId (puede ser null)
            return player.getLeagueId();
        } else {
            // Jugador normal: busca en user_leagues
            List<UserLeague> userLeagues = userLeagueRepository.findByPlayerId(player.getId());
            if (userLeagues.isEmpty()) {
                return null; // El jugador no pertenece a ninguna liga
            }
            // Asumimos una sola liga por jugador
            return userLeagues.get(0).getLeague().getId();
        }
    }

    public Player getCurrentPlayer() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            throw new RuntimeException("Usuario no autenticado");
        }
        String username = auth.getName();
        return playerRepository.findByUserNameIgnoreCase(username)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));
    }
}