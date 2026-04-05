package com.lugo.teams_fc.application.service.league;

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
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ActiveLeagueService {

    private final PlayerRepository playerRepository;
    private final UserLeagueRepository userLeagueRepository;

    public Long getCurrentLeagueId() {
        Player player = getCurrentPlayer();

        if (player.getRole() == RoleType.ADMIN) {
            Long leagueId = player.getLeagueId();
            if (leagueId == null) {
                throw new IllegalStateException("El administrador " + player.getUserName() + " no tiene liga asociada");
            }
            return leagueId;
        } else {
            List<UserLeague> userLeagues = userLeagueRepository.findByPlayerId(player.getId());
            if (userLeagues.isEmpty()) {
                throw new IllegalStateException("El jugador " + player.getUserName() + " no pertenece a ninguna liga");
            }
            if (userLeagues.size() > 1) {
                throw new IllegalStateException("El jugador " + player.getUserName() + " pertenece a múltiples ligas: " +
                        userLeagues.stream().map(ul -> ul.getLeague().getId()).collect(Collectors.toList()));
            }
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