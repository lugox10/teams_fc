package com.lugo.teams_fc.application.service.serviceImpl;

import com.lugo.teams_fc.application.dto.PlayerRankingDTO;
import com.lugo.teams_fc.application.mapper.PlayerRankingMapper;
import com.lugo.teams_fc.domain.model.ParticipationPlayer;
import com.lugo.teams_fc.domain.model.PlayingPosition;
import com.lugo.teams_fc.domain.repositories.ParticipationPlayerRepository;
import com.lugo.teams_fc.application.service.RankingService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RankingServiceImpl implements RankingService {

    private final ParticipationPlayerRepository participationRepo;

    private List<PlayerRankingDTO> buildRankingBase() {
        List<ParticipationPlayer> items = participationRepo.findAll().stream()
                .filter(pp -> pp.getJugador() != null)
                .filter(pp -> pp.getEncuentro() != null)
                .filter(ParticipationPlayer::isAsistenciaConfirmada)
                .filter(pp -> !Boolean.TRUE.equals(pp.isCancelada()))
                .filter(pp -> pp.getEncuentro().getFecha() != null
                        && pp.getEncuentro().getFecha().isBefore(LocalDate.now()))
                .collect(Collectors.toList());

        return PlayerRankingMapper.mapToRankingDTO(items);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PlayerRankingDTO> obtenerRanking(int top) {
        List<PlayerRankingDTO> ranking = buildRankingBase();

        // calcular posición más frecuente usando todas las participaciones históricas (no sólo jugadas)
        Map<String, List<PlayingPosition>> posicionesPorJugador = participationRepo.findAll().stream()
                .filter(pp -> pp.getJugador() != null && pp.getJugador().getUserName() != null && pp.getPosicionDeJuego() != null)
                .collect(Collectors.groupingBy(
                        pp -> pp.getJugador().getUserName(),
                        Collectors.mapping(ParticipationPlayer::getPosicionDeJuego, Collectors.toList())
                ));

        for (PlayerRankingDTO dto : ranking) {
            List<PlayingPosition> posiciones = posicionesPorJugador.getOrDefault(dto.getUserName(), Collections.emptyList());

            PlayingPosition posicionFrecuente = posiciones.stream()
                    .filter(Objects::nonNull)
                    .collect(Collectors.groupingBy(p -> p, Collectors.counting()))
                    .entrySet().stream()
                    .max(Map.Entry.comparingByValue())
                    .map(Map.Entry::getKey)
                    .orElse(null);

            dto.setPosicionFrecuente(posicionFrecuente);
        }

        ordenarRanking(ranking);

        return (top > 0 && ranking.size() > top) ? new ArrayList<>(ranking.subList(0, top)) : ranking;
    }

    @Override
    @Transactional(readOnly = true)
    public List<PlayerRankingDTO> obtenerTopGoleadores(int top) {
        List<PlayerRankingDTO> ranking = buildRankingBase();

        Comparator<PlayerRankingDTO> byGoles =
                Comparator.comparingLong(
                        (PlayerRankingDTO p) -> p.getTotalGoles() == null ? 0L : p.getTotalGoles()
                ).reversed();


        return ranking.stream()
                .sorted(byGoles)
                .limit(top > 0 ? top : Integer.MAX_VALUE)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<PlayerRankingDTO> obtenerTopAsistidores(int top) {
        List<PlayerRankingDTO> ranking = buildRankingBase();

        Comparator<PlayerRankingDTO> byAsistencias =
                Comparator.comparingLong(
                        (PlayerRankingDTO p) -> p.getTotalAsistencias() == null ? 0L : p.getTotalAsistencias()
                ).reversed();


        return ranking.stream()
                .sorted(byAsistencias)
                .limit(top > 0 ? top : Integer.MAX_VALUE)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public double obtenerPromedioGolesGlobal() {
        return buildRankingBase().stream()
                .mapToLong(p -> p.getTotalGoles() == null ? 0L : p.getTotalGoles())
                .average()
                .orElse(0.0);
    }

    @Override
    @Transactional(readOnly = true)
    public double obtenerPromedioAsistenciasGlobal() {
        return buildRankingBase().stream()
                .mapToLong(p -> p.getTotalAsistencias() == null ? 0L : p.getTotalAsistencias())
                .average()
                .orElse(0.0);
    }

    private void ordenarRanking(List<PlayerRankingDTO> ranking) {
        Comparator<PlayerRankingDTO> comparator =
                Comparator.comparingLong((PlayerRankingDTO p) -> p.getPuntaje() == null ? 0L : p.getPuntaje())
                        .reversed()
                        .thenComparingLong(p -> p.getTotalGoles() == null ? 0L : p.getTotalGoles())
                        .thenComparingLong(p -> p.getTotalAsistencias() == null ? 0L : p.getTotalAsistencias())
                        .thenComparingLong(p -> p.getTotalParticipaciones() == null ? 0L : p.getTotalParticipaciones());

        ranking.sort(comparator);
    }
}
