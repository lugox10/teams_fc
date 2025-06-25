package com.lugo.teams_fc.application.service;

import com.lugo.teams_fc.application.dto.MatchDTO;
import com.lugo.teams_fc.domain.model.Match;

import java.util.List;
import java.util.Optional;

public interface MatchService {

    Optional<Match> obtenerEncuentroDeHoy();

    Match cerrarEncuentroDeHoy();

    Match crearEncuentro(MatchDTO dto);

    List<Match> obtenerTodosLosEncuentros();

    Match actualizarEncuentro(Long id, MatchDTO dto);

    void eliminarEncuentro(Long id);
}

