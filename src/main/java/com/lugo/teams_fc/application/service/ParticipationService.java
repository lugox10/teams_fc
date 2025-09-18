package com.lugo.teams_fc.application.service;

import com.lugo.teams_fc.application.dto.ParticipationConfirmationDTO;
import com.lugo.teams_fc.application.dto.ParticipationPlayerDTO;
import com.lugo.teams_fc.application.dto.ParticipationStatusDTO;
import com.lugo.teams_fc.application.dto.PositionDisponibilidadDTO;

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
}

