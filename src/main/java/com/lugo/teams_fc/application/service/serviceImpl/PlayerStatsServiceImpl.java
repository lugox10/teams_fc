package com.lugo.teams_fc.application.service.serviceImpl;

import com.lugo.teams_fc.application.dto.DTOsTeamsFC.ParticipationStatusDTO;
import com.lugo.teams_fc.application.dto.DTOsTeamsFC.PlayerRankingDTO;
import com.lugo.teams_fc.application.dto.DTOsTeamsFC.PlayerStatsDTO;
import com.lugo.teams_fc.application.mapper.PlayerStatsMapper;

import com.lugo.teams_fc.application.service.services.ParticipationService;
import com.lugo.teams_fc.application.service.services.PlayerStatsService;
import com.lugo.teams_fc.application.service.league.ActiveLeagueService;
import com.lugo.teams_fc.domain.model.*;
import com.lugo.teams_fc.domain.repositories.*;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PlayerStatsServiceImpl implements PlayerStatsService {

    private final PlayerStatsRepository statsRepo;
    private final PlayerRepository playerRepo;
    private final ParticipationPlayerRepository participationRepo;
    private final PlayerStatsMapper mapper;
    private final ParticipationService participationService;
    private final ActiveLeagueService activeLeagueService;
    private final UserLeagueRepository userLeagueRepository;
    private final LeagueRepository leagueRepository;
    private static final int MAX_INDICE_OFENSIVO = 15;
    private static final DateTimeFormatter LABEL_DATE_FMT = DateTimeFormatter.ofPattern("dd/MM");

    // ======================== MÉTODO PRINCIPAL ========================

    @Override
    @Transactional
    public PlayerStatsDTO obtenerStatsPorUsername(String username) {
        // 1. Buscar jugador
        Player jugador = playerRepo.findByUserNameIgnoreCase(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Jugador no encontrado: " + username));

        // 2. Obtener la liga del jugador (primera liga a la que pertenece)
        Long leagueId = userLeagueRepository.findByPlayerId(jugador.getId())
                .stream()
                .findFirst()
                .map(ul -> ul.getLeague().getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "El jugador no pertenece a ninguna liga"));

        // 3. Buscar estadísticas existentes
        PlayerStats stats = statsRepo.findByJugadorIdAndLeagueId(jugador.getId(), leagueId)
                .orElse(null);

        PlayerStatsDTO dto;
        if (stats == null) {
            // 4. Crear DTO con valores por defecto (usando setters)
            dto = new PlayerStatsDTO();
            dto.setUserName(jugador.getUserName());
            dto.setLeagueId(leagueId);
            dto.setTotalParticipaciones(0);
            dto.setTotalGoles(0);
            dto.setTotalAsistencias(0);
            dto.setTotalCancelaciones(0);
            dto.setPartidosGanados(0);
            dto.setPartidosEmpatados(0);
            dto.setVecesComoArquero(0);
            dto.setLast5Goles(List.of(0,0,0,0,0));
            dto.setLast5Asistencias(List.of(0,0,0,0,0));
            dto.setLast5Labels(List.of("N/A","N/A","N/A","N/A","N/A"));
            dto.setTopPositions(List.of("-","-","-"));
            dto.setTopPositionsCounts(List.of(0L,0L,0L));
            dto.setPorcentajePosicionPrincipal(0);
            dto.setPosicionPrincipal(null);
            dto.setPartidosConGol(0);
            dto.setPartidosConAsistencia(0);
            dto.setIndiceOfensivo(0);
            dto.setNivelForma(0);
            dto.setLabelForma("Sin datos");
            dto.setBarraForma(0);
            dto.setDescripcionForma("Aún no ha participado en encuentros");
            dto.setImpactoEquipo(0);
            dto.setWinRate(0);
            dto.setDrawRate(0);
            dto.setGolRate(0);
            dto.setAsistenciaRate(0);
            dto.setParticipacionRate(0);
            dto.setPromedioGlobalGoles(0.0);
            dto.setPromedioGlobalAsistencias(0.0);
            dto.setPorcentajeAsistencia(0.0);
            dto.setMensajeRachaGoles("⚽ Sin participación reciente");
            dto.setMensajeRachaAsistencias("🎯 Sin participación reciente");
            dto.setMensajeCompromiso("🧠 Aún no hay datos de asistencia");
            dto.setPartidosRecientesConGol(0);
            dto.setPartidosRecientesSinGoles(0);
            dto.setPartidosRecientesConAsistencia(0);
            dto.setPartidosRecientesSinAsistencias(0);
            dto.setParticipationStatus(null);
        } else {
            // 5. Mapear entidad a DTO
            dto = mapper.toDTO(stats);
            // 6. Calcular campos derivados (partidos perdidos, porcentajes, etc.)
            int ganados = stats.getPartidosGanados();
            int empatados = stats.getPartidosEmpatados();
            int totales = stats.getTotalParticipaciones();
            dto.setPartidosPerdidos(Math.max(totales - (ganados + empatados), 0));

            long totalEncuentrosConParticipacionEnLiga = participationRepo.countDistinctEncuentrosByLeagueId(leagueId);
            double porcentajeAsistencia = (stats.getTotalParticipaciones() == 0 || totalEncuentrosConParticipacionEnLiga == 0)
                    ? 0.0
                    : (stats.getTotalParticipaciones() * 100.0) / (double) totalEncuentrosConParticipacionEnLiga;
            dto.setPorcentajeAsistencia(Math.round(porcentajeAsistencia * 100.0) / 100.0);

            dto.setPromedioGlobalGoles(round1(obtenerPromedioGolesGlobal()));
            dto.setPromedioGlobalAsistencias(round1(obtenerPromedioAsistenciasGlobal()));

            // Últimos 5 encuentros
            List<ParticipationPlayer> ultimos5 = participationRepo
                    .findTop5ByJugadorIdAndLeagueIdOrderByEncuentroFechaDesc(jugador.getId(), leagueId)
                    .stream()
                    .filter(p -> !Boolean.TRUE.equals(p.isCancelada()))
                    .collect(Collectors.toList());

            List<Integer> last5Goles = ultimos5.stream()
                    .map(p -> Optional.ofNullable(p.getGolesMarcados()).orElse(0))
                    .collect(Collectors.toList());
            List<Integer> last5Asist = ultimos5.stream()
                    .map(p -> Optional.ofNullable(p.getAsistencias()).orElse(0))
                    .collect(Collectors.toList());
            List<String> last5Labels = ultimos5.stream()
                    .map(p -> {
                        try { return p.getEncuentro().getFecha().format(LABEL_DATE_FMT); }
                        catch (Exception e) { return "N/A"; }
                    })
                    .collect(Collectors.toList());

            while (last5Goles.size() < 5) last5Goles.add(0);
            while (last5Asist.size() < 5) last5Asist.add(0);
            while (last5Labels.size() < 5) last5Labels.add("N/A");

            dto.setLast5Goles(last5Goles.stream().map(this::normalizarABarra).collect(Collectors.toList()));
            dto.setLast5Asistencias(last5Asist.stream().map(this::normalizarABarra).collect(Collectors.toList()));
            dto.setLast5Labels(last5Labels);

            // Historial de participaciones (sin canceladas)
            List<ParticipationPlayer> historial = participationRepo
                    .findByJugadorIdAndLeagueIdAndCanceladaFalse(jugador.getId(), leagueId)
                    .stream()
                    .collect(Collectors.toList());   // ya no filtro por posición

            // Para el top de posiciones, filtramos aparte
            List<ParticipationPlayer> historialConPosicion = historial.stream()
                    .filter(p -> p.getPosicionDeJuego() != null)
                    .collect(Collectors.toList());

            int partidosConGolTotal = 0, partidosConAsistenciaTotal = 0;
            for (ParticipationPlayer p : historial) {
                int goles = Optional.ofNullable(p.getGolesMarcados()).orElse(0);
                int asist = Optional.ofNullable(p.getAsistencias()).orElse(0);
                if (goles > 0) partidosConGolTotal++;
                if (asist > 0) partidosConAsistenciaTotal++;
            }
            dto.setPartidosConGol(partidosConGolTotal);
            dto.setPartidosConAsistencia(partidosConAsistenciaTotal);

            calcularImpactoEquipo(dto);

            // --- Top posiciones (CORREGIDO: usando historialConPosicion) ---
            Map<PlayingPosition, Long> posCounts = historialConPosicion.stream()
                    .collect(Collectors.groupingBy(ParticipationPlayer::getPosicionDeJuego, Collectors.counting()));

            var sortedPos = posCounts.entrySet().stream()
                    .sorted(Map.Entry.<PlayingPosition, Long>comparingByValue().reversed())
                    .limit(3)
                    .collect(Collectors.toList());

            List<String> topPositions = sortedPos.stream().map(e -> e.getKey().name()).collect(Collectors.toList());
            List<Long> topPositionsCounts = sortedPos.stream().map(Map.Entry::getValue).collect(Collectors.toList());

            while (topPositions.size() < 3) topPositions.add("-");
            while (topPositionsCounts.size() < 3) topPositionsCounts.add(0L);

            dto.setTopPositions(topPositions);
            dto.setTopPositionsCounts(topPositionsCounts);

            // --- Porcentaje de posición principal (CORREGIDO: usando totalConPosicion) ---
            long totalConPosicion = historialConPosicion.size();
            if (!sortedPos.isEmpty() && totalConPosicion > 0) {
                long principalCount = sortedPos.get(0).getValue();
                dto.setPorcentajePosicionPrincipal((int) ((principalCount * 100) / totalConPosicion));
                dto.setPosicionPrincipal(sortedPos.get(0).getKey().name());
            } else {
                dto.setPorcentajePosicionPrincipal(0);
                dto.setPosicionPrincipal(null);
            }

            // Participaciones recientes (últimos 5)
            int conGol = 0, sinGol = 0, conAsist = 0, sinAsist = 0;
            for (var p : ultimos5) {
                int goles = Optional.ofNullable(p.getGolesMarcados()).orElse(0);
                int asis = Optional.ofNullable(p.getAsistencias()).orElse(0);
                if (goles > 0) conGol++; else sinGol++;
                if (asis > 0) conAsist++; else sinAsist++;
            }
            dto.setPartidosRecientesConGol(conGol);
            dto.setPartidosRecientesSinGoles(sinGol);
            dto.setPartidosRecientesConAsistencia(conAsist);
            dto.setPartidosRecientesSinAsistencias(sinAsist);

            // Mensajes
            dto.setMensajeRachaGoles(generarMensajeRachaGoles(dto));
            dto.setMensajeRachaAsistencias(generarMensajeRachaAsistencias(dto));
            dto.setMensajeCompromiso(generarMensajeCompromiso(dto));

            // Participation status
            try {
                ParticipationStatusDTO estado = participationService.obtenerEstadoDetalladoParticipacion(username);
                dto.setParticipationStatus(estado);
            } catch (Exception ex) {
                dto.setParticipationStatus(ParticipationStatusDTO.builder().confirmado(false).build());
            }

            // KPI ofensivo
            calcularFormaOfensiva(dto);

            // KPI arquero
            List<ParticipationPlayer> participacionesArquero = historial.stream()
                    .filter(ParticipationPlayer::isFueArquero)
                    .collect(Collectors.toList());

            int vecesComoArquero = participacionesArquero.size();
            dto.setVecesComoArquero(vecesComoArquero);

            int partidosGanadosComoArquero = (int) participacionesArquero.stream()
                    .filter(p -> p.getEquipo() != null && p.getEquipo().getResultado() == ResultadoEquipo.GANO)
                    .count();
            int partidosEmpatadosComoArquero = (int) participacionesArquero.stream()
                    .filter(p -> p.getEquipo() != null && p.getEquipo().getResultado() == ResultadoEquipo.EMPATE)
                    .count();
            int partidosPerdidosComoArquero = vecesComoArquero - (partidosGanadosComoArquero + partidosEmpatadosComoArquero);

            int totalGolesRecibidosComoArquero = participacionesArquero.stream()
                    .mapToInt(p -> {
                        if (p.getEquipo() == null || p.getEncuentro() == null) return 0;
                        Match match = p.getEncuentro();
                        Team equipoJugador = p.getEquipo();
                        if (equipoJugador.equals(match.getEquipoA())) {
                            return Optional.ofNullable(match.getEquipoB() != null ? match.getEquipoB().getTotalGolesMarcados() : 0).orElse(0);
                        } else {
                            return Optional.ofNullable(match.getEquipoA() != null ? match.getEquipoA().getTotalGolesMarcados() : 0).orElse(0);
                        }
                    }).sum();

            calcularKPIsArquero(dto, vecesComoArquero, partidosGanadosComoArquero,
                    partidosEmpatadosComoArquero, partidosPerdidosComoArquero, totalGolesRecibidosComoArquero);
        }
        return dto;
    }
    // ======================== LISTADOS Y RANKINGS ========================

    @Override
    public List<PlayerStatsDTO> listarStatsDeTodosLosJugadores() {
        Long leagueId = activeLeagueService.getCurrentLeagueId();
        return playerRepo.findByLeagueId(leagueId).stream()
                .map(player -> statsRepo.findByJugadorIdAndLeagueId(player.getId(), leagueId))
                .filter(Optional::isPresent)
                .map(Optional::get)
                .map(mapper::toDTO)
                .collect(Collectors.toList());
    }

    @Override
    public List<PlayerRankingDTO> obtenerRankingPorAsistencias() {
        Long leagueId = activeLeagueService.getCurrentLeagueId();
        return statsRepo.findByLeagueId(leagueId).stream()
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
        Long leagueId = activeLeagueService.getCurrentLeagueId();
        return statsRepo.findByLeagueId(leagueId).stream()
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
        Long leagueId = activeLeagueService.getCurrentLeagueId();
        var stats = statsRepo.findByLeagueId(leagueId);
        double avg = stats.isEmpty() ? 0 :
                stats.stream().mapToInt(PlayerStats::getTotalGoles).average().orElse(0);
        return round1(avg);
    }

    @Override
    public double obtenerPromedioAsistenciasGlobal() {
        Long leagueId = activeLeagueService.getCurrentLeagueId();
        var stats = statsRepo.findByLeagueId(leagueId);
        double avg = stats.isEmpty() ? 0 :
                stats.stream().mapToInt(PlayerStats::getTotalAsistencias).average().orElse(0);
        return round1(avg);
    }

    @Override
    public List<String> generarFrasesDeRetroalimentacion(PlayerStatsDTO stats) {
        List<String> frases = new ArrayList<>();

        int goles = stats.getPartidosRecientesConGol();
        int asist = stats.getPartidosRecientesConAsistencia();
        double asistencia = stats.getPorcentajeAsistencia();
        int impacto = goles + asist;

        if (goles >= 3 && asist >= 2) {
            frases.add("🔥 Partido tras partido estás marcando diferencias reales, Emer te enseño? Estas Nitido Nitido ?");
        } else if (goles >= 3) {
            frases.add("⚽ Estás en racha goleadora, Estas Nitido...");
        } else if (asist >= 3) {
            frases.add("🎯 Tu juego hace crecer al equipo, gran visión, Modo messi activado.");
        } else if (impacto == 1) {
            frases.add("😐 Aporte ofensivo muy puntual, necesitas mayor continuidad, Es a tope y sin bajarle.");
        } else if (impacto == 0) {
            frases.add("❄️ Sin impacto ofensivo reciente: hoy pasas desapercibido. No lo esperaba de ti...");
        }

        if (impacto >= 4) {
            frases.add("📈 Forma alta, estás siendo decisivo, Estas Nitido...");
        } else if (impacto == 2 || impacto == 3) {
            frases.add("⚖️ Forma irregular, alternas buenos y malos momentos, Se va a armar...");
        } else {
            frases.add("📉 Forma baja, es momento de reaccionar. Nolo esperaba de ti...");
        }

        if (asistencia >= 90) {
            frases.add("🧠 Compromiso total: siempre das la cara.");
        } else if (asistencia >= 70) {
            frases.add("✅ Cumples con el equipo, aunque puedes dar más.");
        } else if (asistencia >= 50) {
            frases.add("⚠️ Asistencia irregular, falta constancia,Se va a armar....");
        } else {
            frases.add("🚨 Compromiso bajo: el equipo siente tus ausencias, Nolo esperba de ti....");
        }

        return frases;
    }

    // ======================== MÉTODOS PRIVADOS ========================

    private String generarMensajeRachaGoles(PlayerStatsDTO stats) {
        int goles = stats.getPartidosRecientesConGol();
        int asist = stats.getPartidosRecientesConAsistencia();
        int impacto = goles + asist;

        if (goles >= 3 && asist >= 2) {
            return "🔥 Partido tras partido estás marcando diferencias reales. Estas Nitido...";
        }
        if (goles >= 3) {
            return "⚽ Estás en racha goleadora, el arco te está sonriendo, Estás on fire.";
        }
        if (impacto == 1) {
            return "😐 Aporte ofensivo muy puntual, necesitas mayor continuidad, Es a tope y sin bajarle.";
        }
        if (impacto == 0) {
            return "❄️ Sin impacto ofensivo reciente: hoy pasas desapercibido. Nolo esperaba de ti...";
        }
        return "⚽ Aporte ofensivo presente, pero sin racha clara, Si no sabe como es preguntele a Emer.";
    }

    private String generarMensajeRachaAsistencias(PlayerStatsDTO stats) {
        int asist = stats.getPartidosRecientesConAsistencia();
        if (asist >= 3) {
            return "🎯 Tu juego hace crecer al equipo, gran visión. Modo messi activado.";
        }
        if (asist == 1) {
            return "🔁 Aporte colectivo puntual, puedes involucrarte más.";
        }
        return "🚫 Poco impacto colectivo en los últimos partidos. No lo esperaba de ti...";
    }

    private String generarMensajeCompromiso(PlayerStatsDTO stats) {
        double asistencia = stats.getPorcentajeAsistencia();
        if (asistencia >= 90) {
            return "🧠 Compromiso total: siempre das la cara. Estas a tope y sin bajarle";
        }
        if (asistencia >= 70) {
            return "✅ Cumples con el equipo, aunque puedes dar un plus.";
        }
        if (asistencia >= 50) {
            return "⚠️ Asistencia irregular, falta constancia. se va a armar....";
        }
        return "🚨 Compromiso bajo: el equipo siente tus ausencias. Nolo esperaba de ti...";
    }

    private double round1(double v) {
        return Math.round(v * 10d) / 10d;
    }

    private int normalizarABarra(int valor) {
        return Math.min(valor, 5) * 20;
    }

    private void calcularFormaOfensiva(PlayerStatsDTO dto) {
        int indice = calcularIndiceOfensivo(dto);
        dto.setIndiceOfensivo(indice);
        dto.setBarraForma(Math.min(100, indice * 100 / MAX_INDICE_OFENSIVO));

        if (indice >= 11) {
            dto.setNivelForma(2);
            dto.setLabelForma("Alto rendimiento");
            dto.setDescripcionForma("Estas Nitido en ataque últimamente");
        } else if (indice >= 6) {
            dto.setNivelForma(1);
            dto.setLabelForma("Medio rendimiento");
            dto.setDescripcionForma("Aporta, pero sin constancia, Se va a armar...");
        } else {
            dto.setNivelForma(0);
            dto.setLabelForma("Bajo rendimiento");
            dto.setDescripcionForma("solo va a contribuir con la asistencia, No lo esperaba de ti...");
        }
    }

    private int calcularIndiceOfensivo(PlayerStatsDTO dto) {
        int indice = 0;
        indice += dto.getPartidosRecientesConGol() * 3;
        indice += dto.getPartidosRecientesConAsistencia() * 2;
        double asistencia = dto.getPorcentajeAsistencia();
        if (asistencia >= 90) {
            indice += 4;
        } else if (asistencia >= 70) {
            indice += 2;
        } else if (asistencia >= 50) {
            indice += 1;
        }
        return indice;
    }

    private void calcularImpactoEquipo(PlayerStatsDTO dto) {
        int total = dto.getTotalParticipaciones();
        if (total <= 0) {
            dto.setImpactoEquipo(0);
            dto.setWinRate(0);
            dto.setDrawRate(0);
            dto.setGolRate(0);
            dto.setAsistenciaRate(0);
            dto.setParticipacionRate(0);
            return;
        }

        int winRate = (int) ((dto.getPartidosGanados() * 100.0) / total);
        int drawRate = (int) ((dto.getPartidosEmpatados() * 100.0) / total);
        int golRate = (int) ((dto.getPartidosConGol() * 100.0) / total);
        int asistRate = (int) ((dto.getPartidosConAsistencia() * 100.0) / total);
        int participRate = (int) ((dto.getTotalParticipaciones() * 100.0) / total);

        dto.setWinRate(winRate);
        dto.setDrawRate(drawRate);
        dto.setGolRate(golRate);
        dto.setAsistenciaRate(asistRate);
        dto.setParticipacionRate(participRate);

        int impacto = (int) (
                (winRate * 0.40) +
                        (drawRate * 0.10) +
                        (golRate * 0.20) +
                        (asistRate * 0.20) +
                        (participRate * 0.10)
        );
        dto.setImpactoEquipo(Math.min(100, impacto));
    }

    private void calcularKPIsArquero(PlayerStatsDTO dto,
                                     int vecesComoArquero,
                                     int partidosGanados,
                                     int partidosEmpatados,
                                     int partidosPerdidos,
                                     int totalGolesRecibidos) {
        double porcentajeComoArquero = safeDiv(vecesComoArquero, dto.getTotalParticipaciones()) * 100.0;
        dto.setPorcentajeComoArquero(round1(porcentajeComoArquero));
        dto.setParticipacionRate((int) Math.round(porcentajeComoArquero));

        if (vecesComoArquero <= 0) {
            dto.setWinRateArquero(0);
            dto.setDrawRateArquero(0);
            dto.setLoseRateArquero(0);
            dto.setImpactoArquero(0);
            dto.setGolRate(0);
            return;
        }

        dto.setWinRateArquero((int) Math.round(safeDiv(partidosGanados, vecesComoArquero) * 100.0));
        dto.setDrawRateArquero((int) Math.round(safeDiv(partidosEmpatados, vecesComoArquero) * 100.0));
        dto.setLoseRateArquero((int) Math.round(safeDiv(partidosPerdidos, vecesComoArquero) * 100.0));

        double promedioGolesRecibidos = safeDiv(totalGolesRecibidos, vecesComoArquero);
        double golesRecibidosKPI = Math.max(0, 100.0 - promedioGolesRecibidos * 10.0);
        golesRecibidosKPI = round1(golesRecibidosKPI);

        dto.setPromedioGolesRecibidos(round1(promedioGolesRecibidos));
        dto.setGolRate((int) Math.round(golesRecibidosKPI));

        double impacto = dto.getWinRateArquero() * 0.40
                + dto.getDrawRateArquero() * 0.20
                + porcentajeComoArquero * 0.20
                + golesRecibidosKPI * 0.20;
        dto.setImpactoArquero((int) Math.round(impacto));
    }

    private double safeDiv(int numerador, int denominador) {
        return denominador == 0 ? 0.0 : ((double) numerador / denominador);
    }

    @Override
    @Transactional
    public void registrarParticipacion(Player jugador, Long leagueId, PlayingPosition posicion) {
        PlayerStats stats = obtenerOActualizarStats(jugador, leagueId);

        stats.setTotalParticipaciones(stats.getTotalParticipaciones() + 1);
        if (posicion == PlayingPosition.ARQUERO) {
            stats.setVecesComoArquero(stats.getVecesComoArquero() + 1);
        }
        statsRepo.save(stats);
        actualizarPosicionMasFrecuente(stats, jugador.getId(), leagueId);
    }

    @Override
    @Transactional
    public void registrarCancelacion(Player jugador, Long leagueId, PlayingPosition posicion) {
        PlayerStats stats = statsRepo.findByJugadorIdAndLeagueId(jugador.getId(), leagueId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No se encontraron estadísticas para el jugador en esta liga"));

        if (stats.getTotalParticipaciones() > 0) {
            stats.setTotalParticipaciones(stats.getTotalParticipaciones() - 1);
        }
        if (posicion == PlayingPosition.ARQUERO && stats.getVecesComoArquero() > 0) {
            stats.setVecesComoArquero(stats.getVecesComoArquero() - 1);
        }
        stats.setCancelaciones(stats.getCancelaciones() + 1);
        statsRepo.save(stats);
        actualizarPosicionMasFrecuente(stats, jugador.getId(), leagueId);
    }

    private PlayerStats obtenerOActualizarStats(Player jugador, Long leagueId) {
        return statsRepo.findByJugadorIdAndLeagueId(jugador.getId(), leagueId)
                .orElseGet(() -> {
                    League league = leagueRepository.findById(leagueId)
                            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                                    "Liga no encontrada con ID: " + leagueId));
                    PlayerStats newStats = new PlayerStats();
                    newStats.setId(new PlayerStatsId(jugador.getId(), leagueId));
                    newStats.setJugador(jugador);
                    newStats.setLeague(league);
                    newStats.setCancelaciones(0);
                    return newStats;
                });
    }

    private void actualizarPosicionMasFrecuente(PlayerStats stats, Long jugadorId, Long leagueId) {
        List<ParticipationPlayer> participaciones = participationRepo
                .findByJugadorIdAndLeagueIdAndCanceladaFalse(jugadorId, leagueId);
        PlayingPosition moda = calcularModa(participaciones);
        stats.setPosicionMasFrecuente(moda);
        statsRepo.save(stats);
    }

    private PlayingPosition calcularModa(List<ParticipationPlayer> participaciones) {
        if (participaciones == null || participaciones.isEmpty()) return null;
        Map<PlayingPosition, Long> freq = participaciones.stream()
                .filter(p -> p.getPosicionDeJuego() != null)
                .collect(Collectors.groupingBy(ParticipationPlayer::getPosicionDeJuego, Collectors.counting()));
        return freq.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse(null);
    }
}