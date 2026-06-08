package com.lugo.teams_fc.application.service.services;

import com.lugo.teams_fc.application.dto.DTOsTeamsFC.*;
import com.lugo.teams_fc.application.dto.DeudaInfoDTO;
import com.lugo.teams_fc.domain.model.ParticipationPlayer;

import java.util.List;
import java.util.Optional;

public interface ParticipationService {

    // Confirmación por usuario autenticado
    ParticipationPlayerDTO confirmarParticipacion(String userName, ParticipationConfirmationDTO dto);

    // Confirmación por admin
    ParticipationPlayerDTO adminConfirmarParticipacion(String userName, String posicion);

    // Cancelación por usuario (mínimo 2 horas antes del partido)
    void cancelarParticipacion(String userName);

    // Cancelación forzada por el admin
    void adminCancelarParticipacion(String userName);

    // Listar posiciones disponibles en el encuentro actual
    List<PositionDisponibilidadDTO> obtenerPosicionesDisponiblesDelEncuentroActual();

    // Estado detallado de participación
    ParticipationStatusDTO obtenerEstadoDetalladoParticipacion(String userName);

    boolean hayEncuentroActivo ();


    Optional<ParticipationPlayerDTO> obtenerParticipacionActualDTO(String userName);

    TeamsAdminDTO obtenerEquiposDelEncuentroActual();


    TeamsAdminDTO obtenerEquiposPorEncuentro(Long encuentroId);


    ParticipationPlayerDTO cambiarEquipo(Long participationId, Long nuevoEquipoId);


    ParticipationPlayerDTO cambiarPosicion(Long participationId, String nuevaPosicion);


    void quitarJugador(Long participationId);



    List<PositionDisponibilidadDTO> obtenerPosicionesDisponiblesParaLiga(Long leagueId);

    List<PositionDisponibilidadDTO> obtenerPosicionesDisponiblesParaEncuentro(Long encuentroId);


    boolean hayEncuentroActivo(Long leagueId);
    List<PositionDisponibilidadDTO> obtenerPosicionesDisponiblesDelEncuentroActual(Long leagueId);
    ParticipationPlayerDTO adminConfirmarParticipacion(String userName, String posicion, Long leagueId);
    void adminCancelarParticipacion(String userName, Long leagueId);
    ParticipationStatusDTO obtenerEstadoDetalladoParticipacion(String userName, Long leagueId);
    Optional<ParticipationPlayerDTO> obtenerParticipacionActualDTO(String userName, Long leagueId);


    List<ParticipationPlayer> findDeudasPendientesByLeague(Long leagueId);
    List<DeudaInfoDTO> findDeudasPendientes(String username);

    long countConfirmadosByEncuentro(Long id);
}

