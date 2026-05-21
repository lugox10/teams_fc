package com.lugo.teams_fc.application.service.serviceImpl;

import com.lugo.teams_fc.application.dto.DTOsTeamsFC.PlayerRankingDTO;

import com.lugo.teams_fc.application.service.services.RankingService;
import com.lugo.teams_fc.application.service.league.ActiveLeagueService;
import com.lugo.teams_fc.domain.model.PlayerStats;
import com.lugo.teams_fc.domain.repositories.PlayerStatsRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RankingServiceImpl implements RankingService {

    private final PlayerStatsRepository statsRepo;
    private final ActiveLeagueService activeLeagueService;

    @Override
    @Transactional(readOnly = true)
    public List<PlayerRankingDTO> obtenerRanking(int top) {
        Long leagueId = activeLeagueService.getCurrentLeagueId();
        return obtenerRanking(top, leagueId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PlayerRankingDTO> obtenerRanking(int top, Long leagueId) {
        return statsRepo.findByLeagueId(leagueId).stream()
                .map(this::toRankingDTO)
                .sorted(Comparator.comparingLong(PlayerRankingDTO::getPuntaje).reversed())
                .limit(top)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<PlayerRankingDTO> obtenerTopGoleadores(int top) {
        Long leagueId = activeLeagueService.getCurrentLeagueId();
        return obtenerTopGoleadores(top, leagueId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PlayerRankingDTO> obtenerTopGoleadores(int top, Long leagueId) {
        return statsRepo.findByLeagueId(leagueId).stream()
                .map(this::toRankingDTO)
                .sorted(Comparator.comparingLong(PlayerRankingDTO::getTotalGoles).reversed())
                .limit(top)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<PlayerRankingDTO> obtenerTopAsistidores(int top) {
        Long leagueId = activeLeagueService.getCurrentLeagueId();
        return obtenerTopAsistidores(top, leagueId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PlayerRankingDTO> obtenerTopAsistidores(int top, Long leagueId) {
        return statsRepo.findByLeagueId(leagueId).stream()
                .map(this::toRankingDTO)
                .sorted(Comparator.comparingLong(PlayerRankingDTO::getTotalAsistencias).reversed())
                .limit(top)
                .collect(Collectors.toList());
    }

    private PlayerRankingDTO toRankingDTO(PlayerStats stats) {
        var jugador = stats.getJugador();
        long goles = stats.getTotalGoles();
        long asistencias = stats.getTotalAsistencias();
        long participaciones = stats.getTotalParticipaciones();
        long puntaje = goles * 2 + asistencias * 2 + participaciones;

        String photo = jugador.getPhoto();
        if (photo != null && photo.startsWith("/uploads/")) {
            photo = photo.substring("/uploads/".length());
        }

        return PlayerRankingDTO.builder()
                .userName(jugador.getUserName())
                .photo(photo)
                .totalGoles(goles)
                .totalAsistencias(asistencias)
                .totalParticipaciones(participaciones)
                .posicionFrecuente(stats.getPosicionMasFrecuente())
                .puntaje(puntaje)
                .build();
    }
}