package com.lugo.teams_fc.application.service.serviceImpl;

import com.lugo.teams_fc.application.dto.PlayerRankingDTO;
import com.lugo.teams_fc.application.dto.PlayerStatsDTO;
import com.lugo.teams_fc.application.mapper.PlayerStatsMapper;
import com.lugo.teams_fc.application.service.PlayerStatsService;

import com.lugo.teams_fc.domain.model.PlayerStats;
import com.lugo.teams_fc.domain.repositories.PlayerRepository;
import com.lugo.teams_fc.domain.repositories.PlayerStatsRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PlayerStatsServiceImpl implements PlayerStatsService {

    private final PlayerStatsRepository statsRepo;
    private final PlayerRepository playerRepo;
    private final PlayerStatsMapper mapper;

    @Override
    public PlayerStatsDTO obtenerStatsPorUsername(String username) {
        var player = playerRepo.findByUserNameIgnoreCase(username)
                .orElseThrow(() -> new IllegalArgumentException("Jugador no encontrado: " + username));

        var stats = statsRepo.findByJugador(player)
                .orElseThrow(() -> new IllegalStateException("No se encontraron estadísticas para: " + username));

        return mapper.toDTO(stats);
    }

    @Override
    public List<PlayerStatsDTO> listarStatsDeTodosLosJugadores() {
        return playerRepo.findAll().stream()
                .map(player -> statsRepo.findByJugador(player))
                .filter(Optional ::isPresent)
                .map(Optional::get)
                .map(mapper::toDTO)
                .collect(Collectors.toList());
    }

    @Override
    public List<PlayerRankingDTO> obtenerRankingPorAsistencias() {
        return statsRepo.listarTodos().stream()
                .sorted(Comparator
                        .comparingInt(PlayerStats::getTotalAsistencias).reversed()
                        .thenComparingInt(PlayerStats::getTotalGoles).reversed()
                        .thenComparingInt(PlayerStats::getTotalParticipaciones).reversed()
                )
                .limit(10)
                .map(mapper::toRankingDTO)
                .collect(Collectors.toList());
    }


    @Override
    public List<PlayerRankingDTO> obtenerRankingPorGoles() {
        return statsRepo.listarTodos ().stream()
                .sorted(Comparator
                        .comparingInt(PlayerStats ::getTotalGoles).reversed()
                        .thenComparingInt(PlayerStats::getTotalAsistencias).reversed()
                        .thenComparingInt(PlayerStats::getTotalParticipaciones).reversed()
                )
                .limit(10)
                .map(mapper::toRankingDTO)
                .collect(Collectors.toList());
    }


}

