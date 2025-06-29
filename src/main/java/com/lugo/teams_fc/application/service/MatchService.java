package com.lugo.teams_fc.application.service;

import com.lugo.teams_fc.application.dto.MatchDTO;
import com.lugo.teams_fc.application.dto.MatchDetalleDTO;
import com.lugo.teams_fc.application.dto.MatchResumenDTO;
import com.lugo.teams_fc.domain.model.Match;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface MatchService {

    Optional<Match> obtenerEncuentroDeHoyOProximo ();

    Match cerrarEncuentroActual ();

    Match guardarEncuentro (Match match);

    Match crearEncuentro (MatchDTO dto);

    List<MatchResumenDTO> obtenerEncuentrosEntreFechas (LocalDate desde, LocalDate hasta);

    public MatchDetalleDTO obtenerDetalleDelEncuentro (Long id);


    Match actualizarEncuentro (Long id, MatchDTO dto);

    void eliminarEncuentro (Long id);

    List<Match> listarTodosLosEncuentros ();

}
