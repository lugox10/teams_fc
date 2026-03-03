package com.lugo.teams_fc.application.service.serviceImpl;

import com.lugo.teams_fc.application.service.TeamService;
import com.lugo.teams_fc.application.service.league.ActiveLeagueService;
import com.lugo.teams_fc.domain.model.*;
import com.lugo.teams_fc.domain.repositories.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class TeamServiceImpl implements TeamService {

    private final PlayerRepository playerRepo;
    private final MatchRepository matchRepo;
    private final TeamRepository teamRepo;
    private final ParticipationPlayerRepository participationRepo;
    private final ActiveLeagueService activeLeagueService;

    public TeamServiceImpl(PlayerRepository playerRepo,
                           MatchRepository matchRepo,
                           TeamRepository teamRepo,
                           ParticipationPlayerRepository participationRepo,
                           ActiveLeagueService activeLeagueService) {
        this.playerRepo = playerRepo;
        this.matchRepo = matchRepo;
        this.teamRepo = teamRepo;
        this.participationRepo = participationRepo;
        this.activeLeagueService = activeLeagueService;
    }

   /* @Override
    public Team asignarJugadorAlEncuentroDeHoy(String userName) {
        return null;
    }*/

    /**
     * Obtiene la participación de un jugador en un partido específico,
     * verificando que el partido pertenezca a la liga activa.
     */
    @Override
    @Transactional(readOnly = true)
    public ParticipationPlayer obtenerParticipacionDeJugadorEnMatch(Player jugador, Match match) {
        Long leagueId = activeLeagueService.getCurrentLeagueId();
        if (!match.getLeagueId().equals(leagueId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "El encuentro no pertenece a tu liga.");
        }
        return participationRepo.findByJugadorIdAndEncuentroId(jugador.getId(), match.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Participación no encontrada"));
    }

    // ========================================================================
    // Métodos futuros para estadísticas por equipo, formaciones, etc.
    // ========================================================================

    /*
    // Ejemplo de método para obtener estadísticas agregadas de un equipo en un partido
    public TeamStatsDTO obtenerEstadisticasEquipo(Long equipoId, Long matchId) {
        // ...
    }
    */

    // ========================================================================
    // Clase auxiliar para cálculos de cupos (se puede eliminar si no se usa)
    // ========================================================================
    /*
    private static class CuposEquipo {
        private final Map<PlayingPosition, Long> countA, countB;
        private final int playersPerTeam;

        CuposEquipo(Team a, Team b, int playersPerTeam) {
            this.countA = contar(a.getParticipaciones());
            this.countB = contar(b.getParticipaciones());
            this.playersPerTeam = playersPerTeam;
        }

        private static Map<PlayingPosition, Long> contar(List<ParticipationPlayer> list) {
            return list.stream()
                    .filter(ParticipationPlayer::isAsistenciaConfirmada)
                    .collect(Collectors.groupingBy(ParticipationPlayer::getPosicionDeJuego,
                            Collectors.counting()));
        }

        // Métodos de cálculo dinámico...
    }
    */
}