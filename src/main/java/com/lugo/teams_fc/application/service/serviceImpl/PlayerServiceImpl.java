package com.lugo.teams_fc.application.service.serviceImpl;

import com.lugo.teams_fc.application.dto.PlayerDTO;
import com.lugo.teams_fc.application.dto.PlayerRankingDTO;
import com.lugo.teams_fc.application.mapper.PlayerMapper;
import com.lugo.teams_fc.application.mapper.PlayerRankingMapper;
import com.lugo.teams_fc.application.service.PlayerService;
import com.lugo.teams_fc.domain.model.ParticipationPlayer;
import com.lugo.teams_fc.domain.model.Player;
import com.lugo.teams_fc.domain.model.PlayingPosition;
import com.lugo.teams_fc.domain.repositories.ParticipationPlayerRepository;
import com.lugo.teams_fc.domain.repositories.PlayerRepository;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class PlayerServiceImpl implements PlayerService {
    private final PlayerRepository playerRepository;
    private final ParticipationPlayerRepository participationPlayerRepository; // ¡Ojo con esto!

    public PlayerServiceImpl(PlayerRepository playerRepository,
                             ParticipationPlayerRepository participationPlayerRepository) {
        this.playerRepository = playerRepository;
        this.participationPlayerRepository = participationPlayerRepository;
    }


    public PlayerDTO save(PlayerDTO dto) {
        Player player = PlayerMapper.toEntity(dto);
        Player saved = playerRepository.save(player);
        return PlayerMapper.toDTO(saved);
    }

    public PlayerDTO update(Long id, PlayerDTO dto) {
        return playerRepository.findById(id)
                .map(existing -> {
                    Player updated = PlayerMapper.toEntity(dto);
                    updated.setId(id);
                    return PlayerMapper.toDTO(playerRepository.save(updated));
                })
                .orElseThrow(() -> new RuntimeException("Jugador no encontrado con id: " + id));
    }

    public List<PlayerDTO> findAll() {
        return playerRepository.findAll().stream()
                .map(PlayerMapper::toDTO)
                .collect(Collectors.toList());
    }

    public Optional<PlayerDTO> findById(Long id) {
        return playerRepository.findById(id).map(PlayerMapper::toDTO);
    }

    public void delete(Long id) {
        playerRepository.deleteById(id);
    }

    public Optional<Player> findByUsernameIgnoreCase(String username) {
        return playerRepository.findByUserNameIgnoreCase(username);
    }

    public boolean existsByUsername(String username) {
        return playerRepository.findByUserNameIgnoreCase(username).isPresent();
    }

    public List<PlayerDTO> searchByUsernameOrName(String query) {
        return playerRepository
                .findByUserNameContainingIgnoreCaseOrNameContainingIgnoreCaseOrLastNameContainingIgnoreCase(query, query, query)
                .stream()
                .map(PlayerMapper::toDTO)
                .collect(Collectors.toList());
    }


    @Override
    public PlayerDTO findByUsername(String username) {
        return playerRepository
                .findByUserNameIgnoreCase(username)
                .map(PlayerMapper::toDTO)
                .orElseThrow(() ->
                        new UsernameNotFoundException("Usuario no encontrado: " + username)
                );
    }
    @Transactional(readOnly = true)
    @Override
    public List<PlayerRankingDTO> obtenerRankingGeneral() {
        List<ParticipationPlayer> participaciones = participationPlayerRepository.findAll().stream()
                .filter(p -> p.getJugador() != null)
                .filter(p -> p.getEncuentro() != null)
                .filter(p -> p.isAsistenciaConfirmada())
                .filter(p -> p.getEncuentro().getFecha().isBefore(LocalDate.now())) // 👈 Solo encuentros ya jugados
                .collect(Collectors.toList());

        List<PlayerRankingDTO> ranking = PlayerRankingMapper.mapToRankingDTO(participaciones);

        List<ParticipationPlayer> todasParticipaciones = participationPlayerRepository.findAll();

        Map<String, List<PlayingPosition>> posicionesPorJugador = todasParticipaciones.stream()
                .filter(pp ->
                        pp.getJugador() != null &&
                                pp.getJugador().getUserName() != null &&
                                pp.getPosicionDeJuego() != null
                )
                .collect(Collectors.groupingBy(
                        pp -> pp.getJugador().getUserName(),
                        Collectors.mapping(ParticipationPlayer::getPosicionDeJuego, Collectors.toList())
                ));

        for (PlayerRankingDTO dto : ranking) {
            List<PlayingPosition> posiciones = posicionesPorJugador.getOrDefault(dto.getUserName(), List.of());

            String posicionFrecuente = posiciones.stream()
                    .filter(Objects::nonNull)
                    .collect(Collectors.groupingBy(pos -> pos, Collectors.counting()))
                    .entrySet()
                    .stream()
                    .max(Map.Entry.comparingByValue())
                    .map(entry -> entry.getKey().name())
                    .orElse("Sin posición");

            dto.setPosicionFrecuente(posicionFrecuente);
        }

        ordenarRanking(ranking);

        return ranking;
    }

    private void ordenarRanking(List<PlayerRankingDTO> ranking) {
        ranking.sort((a, b) -> {
            int compareGoles = Integer.compare(b.getTotalGoles(), a.getTotalGoles());
            if (compareGoles != 0) return compareGoles;

            int compareAsistencias = Integer.compare(b.getTotalAsistencias(), a.getTotalAsistencias());
            if (compareAsistencias != 0) return compareAsistencias;

            return Integer.compare(b.getTotalParticipaciones(), a.getTotalParticipaciones());
        });
    }


}
