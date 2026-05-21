package com.lugo.teams_fc.application.service.services;

import com.lugo.teams_fc.application.dto.DTOsTeamsFC.*;
import com.lugo.teams_fc.application.dto.suscriptionDTO.LeagueMatchesInfoDTO;
import com.lugo.teams_fc.domain.model.Match;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface MatchService {

   Optional<Match>  verEncuentroSegunCrud (); // ← Devuelve el Match real (entidad)

    SeeCurrentMeetingDTO verEncuentroActual(); // ← Devuelve el DTO para mostrar

    MatchDetalleDTO cerrarEncuentroActual();

    Match guardarEncuentro(Match match);

    List<TeamDTO> obtenerEquiposDelEncuentroActualConJugadores();

    List<JugadorParaRegistroDTO> listarConfirmadosDelEncuentroActual ();

    Match crearEncuentro(MatchDTO dto);

    List<MatchResumenDTO> obtenerEncuentrosEntreFechas(LocalDate desde, LocalDate hasta);

    MatchDetalleDTO obtenerDetalleDelEncuentro(Long id);

    Match actualizarEncuentro(Long id, MatchDTO dto);

    void eliminarEncuentro(Long id);

    List<Match> listarTodosLosEncuentros();

    MatchDetalleDTO cerrarYRegistrarEstadisticas(Long encuentroId, EncuentroCierreDTO cierreDto);


    void guardarEstadisticasDelEncuentro (Long encuentroId, EncuentroCierreDTO dto);

    List<JugadorParaRegistroDTO> obtenerJugadoresParaRegistro (Long id);

    Optional<Match> obtenerPorId(Long matchId);

    @Transactional(readOnly = true)
    MatchStatsDTO calcularEstadisticas(Long matchId);

    @Transactional(readOnly = true)
    List<MatchResumenDTO> obtenerEncuentrosEntreFechasConParticipaciones(LocalDate desde, LocalDate hasta);

    Optional<SeeCurrentMeetingDTO> verEncuentroActualPorLiga(Long ligaId);

    LeagueMatchesInfoDTO getMatchesInfoForLeague(Long leagueId);

    void cambiarEstadoActual(Long id);
    LeagueMatchesInfoDTO getMatchesInfoForCurrentLeague();
    List<MatchResumenDTO> obtenerEncuentrosEntreFechasConParticipaciones(LocalDate desde,
                                                                         LocalDate hasta, Long leagueId);

    MatchDetalleDTO obtenerDetalleDelEncuentro(Long matchId, Long leagueId);

    List<TeamDTO> obtenerEquiposDelEncuentroActualConJugadores(Long leagueId);

    Optional<Long> findLeagueIdByMatchId(Long matchId);

    CurrentMatchStatusDTO getCurrentMatchStatus(Long leagueId);


    List<MatchResumenDTO> getLastNMatches(Long leagueId, int i);
}

