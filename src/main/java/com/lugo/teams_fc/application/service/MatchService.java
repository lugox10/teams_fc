package com.lugo.teams_fc.application.service;

import com.lugo.teams_fc.application.dto.MatchDTO;
import com.lugo.teams_fc.domain.model.Match;

import java.util.List;

public interface MatchService {

    /**
     * Devuelve el encuentro (Match) de la fecha de hoy, creándolo si no existe.
     */
    Match obtenerOCrearEncuentroDeHoy();

    /**
     * Permite al administrador crear un encuentro (Match) con los datos del DTO.
     */
    Match crearEncuentro(MatchDTO dto);
    List<Match> obtenerTodosLosEncuentros();
    Match actualizarEncuentro(Long id, MatchDTO dto);
    void eliminarEncuentro(Long id);

}
