package com.lugo.teams_fc.domain.repositories;

import com.lugo.teams_fc.domain.model.Match;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface MatchRepository {

        Match save(Match match);
        Optional<Match> findById(Long id);
        Optional<Match> findByFecha(LocalDate fecha);
        Optional<Match> findCurrentWeekMatch(LocalDate startOfWeek, LocalDate endOfWeek);
        List<Match> findAll(); // Asegúrate de tenerlo para listar encuentros

    Optional<Match> findCurrentWeekMatch2 (LocalDate startOfWeek, LocalDate endOfWeek);

    void deleteById(Long id); // Para eliminar un encuentro


}
