package com.lugo.teams_fc.application.service.serviceImpl;

import com.lugo.teams_fc.application.dto.PlayerRankingDTO;
import com.lugo.teams_fc.application.mapper.PlayerRankingMapper;
import com.lugo.teams_fc.domain.model.EstadoEncuentro;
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

    private List<PlayerRankingDTO> baseRankingFinalizados() {
        List<ParticipationPlayer> participaciones = participationRepo.findAll().stream()
                .filter(pp -> pp.getEncuentro() != null)
                .filter(pp -> pp.getEncuentro().getEstado() == EstadoEncuentro.FINALIZADO)
                .filter(ParticipationPlayer::isAsistenciaConfirmada)
                .filter(pp -> !Boolean.TRUE.equals(pp.isCancelada()))
                .toList();

        return PlayerRankingMapper.fromParticipations(participaciones);
    }



    @Override
    @Transactional(readOnly = true)
    public List<PlayerRankingDTO> obtenerRanking(int top) {

        List<PlayerRankingDTO> ranking = baseRankingFinalizados();

        ranking.sort(
                Comparator.comparingLong(PlayerRankingDTO::getPuntaje).reversed()
                        .thenComparingLong(PlayerRankingDTO::getTotalGoles)
                        .thenComparingLong(PlayerRankingDTO::getTotalAsistencias)
        );

        return top > 0 && ranking.size() > top
                ? ranking.subList(0, top)
                : ranking;
    }
    @Override
    @Transactional(readOnly = true)
    public List<PlayerRankingDTO> obtenerTopGoleadores(int top) {
        return baseRankingFinalizados().stream()
                .sorted(Comparator.comparingLong(PlayerRankingDTO::getTotalGoles).reversed())
                .limit(top)
                .toList();
    }


    @Override
    @Transactional(readOnly = true)
    public List<PlayerRankingDTO> obtenerTopAsistidores(int top) {
        return baseRankingFinalizados().stream()
                .sorted(Comparator.comparingLong(PlayerRankingDTO::getTotalAsistencias).reversed())
                .limit(top)
                .toList();
    }

}
