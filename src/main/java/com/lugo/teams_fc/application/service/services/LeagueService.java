package com.lugo.teams_fc.application.service.services;


import com.lugo.teams_fc.application.dto.leagueDTO.*;
import com.lugo.teams_fc.domain.model.League;
import com.lugo.teams_fc.domain.model.LeagueVisibility;
import com.lugo.teams_fc.domain.model.SubscriptionPlan;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.util.List;

public interface LeagueService {

    // En LeagueService (interfaz)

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
    void updatePlan(SubscriptionPlan nuevoPlan);

    String crearNuevoAdministrador(CrearAdminRequest request, Long leagueId);

    Page<UserLeagueDTO> getLeagueMembers(Long leagueId, Pageable pageable);

    boolean isUserMemberOfLeague(Long userId, Long leagueId);
}