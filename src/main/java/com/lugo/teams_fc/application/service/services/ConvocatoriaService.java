package com.lugo.teams_fc.application.service.services;

import com.lugo.teams_fc.application.dto.ConvocatoriaRequestDTO;
import com.lugo.teams_fc.domain.model.Convocatoria;

import java.util.Optional;

public interface ConvocatoriaService {
    Convocatoria crearConvocatoria(ConvocatoriaRequestDTO request, Long adminId, Long ligaId);
    void responderConvocatoria(String token, String accion); // accion: INVITADO, MIEMBRO, CANCELAR
    void expirarConvocatoriasVencidas();
    void responderInvitadoConPosicion(String token, String posicion);
    Optional<Convocatoria> obtenerPorToken(String token);
}