package com.lugo.teams_fc.application.service.serviceImpl;

import com.lugo.teams_fc.application.dto.ParticipationStatusDTO;
import com.lugo.teams_fc.application.dto.PlayerRankingDTO;
import com.lugo.teams_fc.application.dto.PlayerStatsDTO;
import com.lugo.teams_fc.application.mapper.PlayerStatsMapper;
import com.lugo.teams_fc.application.service.ParticipationService;
import com.lugo.teams_fc.application.service.PlayerStatsService;
import com.lugo.teams_fc.domain.model.ParticipationPlayer;
import com.lugo.teams_fc.domain.model.PlayerStats;
import com.lugo.teams_fc.domain.repositories.ParticipationPlayerRepository;
import com.lugo.teams_fc.domain.repositories.PlayerRepository;
import com.lugo.teams_fc.domain.repositories.PlayerStatsRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PlayerStatsServiceImpl implements PlayerStatsService {

    private final PlayerStatsRepository statsRepo;
    private final PlayerRepository playerRepo;
    private final ParticipationPlayerRepository participationRepo;
    private final PlayerStatsMapper mapper;
    private final ParticipationService participationService; // <-- nueva dependencia

    @Override
    public PlayerStatsDTO obtenerStatsPorUsername(String username) {
        var player = playerRepo.findByUserNameIgnoreCase(username)
                .orElseThrow(() -> new IllegalArgumentException("Jugador no encontrado: " + username));

        var stats = statsRepo.findByJugador(player)
                .orElseThrow(() -> new IllegalStateException("No se encontraron estadísticas para: " + username));

        // Mapeo base
        PlayerStatsDTO dto = mapper.toDTO(stats);

        // Cálculo de asistencia
        double totalJugados = participationRepo.countTotalEncuentrosConParticipaciones();
        double porcentajeAsistencia = stats.getTotalParticipaciones() == 0 || totalJugados == 0
                ? 0
                : (stats.getTotalParticipaciones() * 100.0) / totalJugados;

        // Formateo a dos decimales para mejor UX
        dto.setPorcentajeAsistencia(Math.round(porcentajeAsistencia * 100.0) / 100.0);

        // Promedios globales
        dto.setPromedioGlobalGoles(obtenerPromedioGolesGlobal());
        dto.setPromedioGlobalAsistencias(obtenerPromedioAsistenciasGlobal());

        // Participaciones recientes — filtrando explícito para NO contar canceladas
        List<ParticipationPlayer> recientes = participationRepo
                .findTop5ByJugador_IdOrderByEncuentro_FechaDesc(player.getId())
                .stream()
                .filter(p -> !p.isCancelada())
                .collect(Collectors.toList());

        int conGol = 0, sinGol = 0, conAsist = 0, sinAsist = 0;
        for (var p : recientes) {
            if (p.getGolesMarcados() > 0) conGol++; else sinGol++;
            if (p.getAsistencias() > 0) conAsist++; else sinAsist++;
        }

        dto.setPartidosRecientesConGol(conGol);
        dto.setPartidosRecientesSinGoles(sinGol);
        dto.setPartidosRecientesConAsistencia(conAsist);
        dto.setPartidosRecientesSinAsistencias(sinAsist);

        // Retroalimentación con toque de humor inteligente
        List<String> frases = generarFrasesDeRetroalimentacion(dto);

        dto.setMensajeRachaGoles(frases.stream()
                .filter(f -> f.toLowerCase().contains("gol") || f.toLowerCase().contains("marcar"))
                .findFirst()
                .orElse("Sin racha destacada de goles."));

        dto.setMensajeRachaAsistencias(frases.stream()
                .filter(f -> f.toLowerCase().contains("asist"))
                .findFirst()
                .orElse("Sin racha destacada de asistencias."));

        // ----------------------------
        // -> Nuevo: poblar participationStatus dentro del DTO
        // ----------------------------
        try {
            ParticipationStatusDTO estado = participationService.obtenerEstadoDetalladoParticipacion(username);
            dto.setParticipationStatus(estado);
        } catch (ResponseStatusException rse) {
            // Cuando participationService lanza NOT_FOUND (no hay encuentro) u otros estados controlados
            dto.setParticipationStatus(
                    ParticipationStatusDTO.builder()
                            .confirmado(false)
                            .equipo(null)
                            .posicion(null)
                            .encuentroId(null)
                            .pagoInmediato(false)
                            .pagaraDespues(false)
                            .confirmadoPorAdmin(false)
                            .build()
            );

        } catch (Exception ex) {
            // Cualquier otro error no debe romper la respuesta
            dto.setParticipationStatus(
                    ParticipationStatusDTO.builder()
                            .confirmado(false)
                            .equipo(null)
                            .posicion(null)
                            .encuentroId(null)
                            .pagoInmediato(false)
                            .pagaraDespues(false)
                            .confirmadoPorAdmin(false)
                            .build()
            );
            ;
        }

        return dto;
    }



    @Override
    public List<PlayerStatsDTO> listarStatsDeTodosLosJugadores() {
        return playerRepo.findAll().stream()
                .map(player -> statsRepo.findByJugador(player))
                .filter(Optional::isPresent)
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
                        .thenComparingInt(PlayerStats::getTotalParticipaciones).reversed())
                .limit(10)
                .map(mapper::toRankingDTO)
                .collect(Collectors.toList());
    }

    @Override
    public List<PlayerRankingDTO> obtenerRankingPorGoles() {
        return statsRepo.listarTodos().stream()
                .sorted(Comparator
                        .comparingInt(PlayerStats::getTotalGoles).reversed()
                        .thenComparingInt(PlayerStats::getTotalAsistencias).reversed()
                        .thenComparingInt(PlayerStats::getTotalParticipaciones).reversed())
                .limit(10)
                .map(mapper::toRankingDTO)
                .collect(Collectors.toList());
    }

    @Override
    public double obtenerPromedioGolesGlobal() {
        var stats = statsRepo.listarTodos();
        return stats.isEmpty() ? 0 :
                stats.stream().mapToInt(PlayerStats::getTotalGoles).average().orElse(0);
    }

    @Override
    public double obtenerPromedioAsistenciasGlobal() {
        var stats = statsRepo.listarTodos();
        return stats.isEmpty() ? 0 :
                stats.stream().mapToInt(PlayerStats::getTotalAsistencias).average().orElse(0);
    }

    @Override
    public List<String> generarFrasesDeRetroalimentacion(PlayerStatsDTO stats) {
        List<String> frases = new ArrayList<>();

        if (stats.getPartidosRecientesSinGoles() >= 3) {
            frases.add("Necesitas reencontrarte con el arco: llevas " + stats.getPartidosRecientesSinGoles() + " partidos sin marcar. No me imagino tu codigo ");
        } else if (stats.getPartidosRecientesConGol() >= 2) {
            frases.add("¡Vas en racha! Has marcado en los últimos " + stats.getPartidosRecientesConGol() + " partidos seguidos. al admin o que?");
        }

        if (stats.getPorcentajeAsistencia() < 50) {
            frases.add("Tu asistencia es tan escasa que hasta emerson se pregunta si existes.");
        } else if (stats.getPorcentajeAsistencia() >= 80) {
            frases.add("¡Compromiso de crack! Casi siempre en la cancha, casi siempre en el codigo.");
        }

        return frases;
    }
}
