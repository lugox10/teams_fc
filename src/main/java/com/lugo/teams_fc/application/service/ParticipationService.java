package com.lugo.teams_fc.application.service;

import com.lugo.teams_fc.application.dto.ParticipationConfirmationDTO;
import com.lugo.teams_fc.application.dto.ParticipationPlayerDTO;

public interface ParticipationService {
    // Confirmación por usuario autenticado
    ParticipationPlayerDTO confirmarParticipacion(String userName, ParticipationConfirmationDTO dto);

    // Confirmación manual por el admin
    ParticipationPlayerDTO adminConfirmarParticipacion(String userName);

    // Cancelación por usuario (mínimo 2 horas antes del partido)
    void cancelarParticipacion(String userName);

    // Cancelación forzada por el admin
    void adminCancelarParticipacion(String userName);
}
