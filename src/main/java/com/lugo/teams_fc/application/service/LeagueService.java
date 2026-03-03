package com.lugo.teams_fc.application.service;


import com.lugo.teams_fc.application.dto.leagueDTO.CreateLeagueRequest;
import com.lugo.teams_fc.application.dto.leagueDTO.LeagueDTO;
import com.lugo.teams_fc.application.dto.leagueDTO.UpdateLeagueRequest;
import com.lugo.teams_fc.application.dto.leagueDTO.UserLeagueDTO;
import com.lugo.teams_fc.domain.model.League;
import com.lugo.teams_fc.domain.model.LeaguePlan;
import com.lugo.teams_fc.domain.model.LeagueVisibility;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.util.List;

public interface LeagueService {
    LeagueDTO createLeague(CreateLeagueRequest request) throws IOException;

    LeagueDTO getLeagueById(Long id);

    LeagueDTO getCurrentUserLeague(); // la liga activa del usuario autenticado

    List<LeagueDTO> getAllLeagues();  // solo las que el usuario puede ver (fase 2)

    LeagueDTO updateLeague(Long id, UpdateLeagueRequest request) throws IOException;

    void deleteLeague(Long id);

    List<UserLeagueDTO> getLeagueMembers(Long leagueId);

    // Métodos para gestión de límite de jugadores (para fase 2)
    boolean canAddPlayer(Long leagueId);

    void incrementPlayerCount(Long leagueId);

    @Transactional(readOnly = true)
    List<LeagueDTO> getPublicLeagues();

    List<UserLeagueDTO> getPublicLeagueMembers(Long leagueId);

    LeagueDTO getPublicLeagueById(Long id);

    List<LeagueDTO> searchPublicLeagues(String query);

    @Transactional
    LeagueDTO toggleVisibility(Long leagueId);

    List<League> findAllByVisibility(LeagueVisibility visibility);

    @Transactional(readOnly = true)
    List<LeagueDTO> searchLeagues(String query);

    void revokeAdmin(Long playerId);

    void promoteToAdmin(Long playerId);

    boolean isCurrentUserAdminOfLeague(Long id);

    @Transactional
    void updatePlan(LeaguePlan nuevoPlan);
}