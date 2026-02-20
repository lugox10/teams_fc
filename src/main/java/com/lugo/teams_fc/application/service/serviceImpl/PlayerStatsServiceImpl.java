package com.lugo.teams_fc.application.service.serviceImpl;

import com.lugo.teams_fc.application.dto.ParticipationStatusDTO;
import com.lugo.teams_fc.application.dto.PlayerRankingDTO;
import com.lugo.teams_fc.application.dto.PlayerStatsDTO;
import com.lugo.teams_fc.application.mapper.PlayerStatsMapper;
import com.lugo.teams_fc.application.service.ParticipationService;
import com.lugo.teams_fc.application.service.PlayerStatsService;
import com.lugo.teams_fc.domain.model.*;
import com.lugo.teams_fc.domain.repositories.ParticipationPlayerRepository;
import com.lugo.teams_fc.domain.repositories.PlayerRepository;
import com.lugo.teams_fc.domain.repositories.PlayerStatsRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.MatchResult;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PlayerStatsServiceImpl implements PlayerStatsService {

    private final PlayerStatsRepository statsRepo;
    private final PlayerRepository playerRepo;
    private final ParticipationPlayerRepository participationRepo;
    private final PlayerStatsMapper mapper;
    private final ParticipationService participationService; // <-- usada para estado
    private static final int MAX_INDICE_OFENSIVO = 15;

    private static final DateTimeFormatter LABEL_DATE_FMT = DateTimeFormatter.ofPattern("dd/MM");


    // ------------------------- Endpoints -------------------------
    @Override
    public PlayerStatsDTO obtenerStatsPorUsername(String username) {
        var player = playerRepo.findByUserNameIgnoreCase(username)
                .orElseThrow(() -> new IllegalArgumentException("Jugador no encontrado: " + username));

        var stats = statsRepo.findByJugador(player)
                .orElseThrow(() -> new IllegalStateException("No se encontraron estadísticas para: " + username));

        // Mapeo base (mantener lo que ya funciona)
        PlayerStatsDTO dto = mapper.toDTO(stats);

        int ganados = stats.getPartidosGanados();
        int empatados = stats.getPartidosEmpatados();
        int totales = stats.getTotalParticipaciones();

// calcular perdidos = total - (ganados + empatados)
        dto.setPartidosPerdidos(Math.max(totales - (ganados + empatados), 0));


        // ---------- porcentaje de asistencia (sobre total de encuentros con participaciones) ----------
        long totalEncuentrosConParticipacion = participationRepo.countTotalEncuentrosConParticipaciones();
        double porcentajeAsistencia = (stats.getTotalParticipaciones() == 0 || totalEncuentrosConParticipacion == 0)
                ? 0.0
                : (stats.getTotalParticipaciones() * 100.0) / (double) totalEncuentrosConParticipacion;
        dto.setPorcentajeAsistencia(Math.round(porcentajeAsistencia * 100.0) / 100.0);

        // ---------- promedios globales (redondeados a 1 decimal) ----------
        dto.setPromedioGlobalGoles(round1(obtenerPromedioGolesGlobal()));
        dto.setPromedioGlobalAsistencias(round1(obtenerPromedioAsistenciasGlobal()));

        // ---------- últimos 5 encuentros (orden desc por fecha) ----------
        List<ParticipationPlayer> ultimos5 = participationRepo
                .findTop5ByJugador_IdOrderByEncuentro_FechaDesc(player.getId())
                .stream()
                .filter(p -> !Boolean.TRUE.equals(p.isCancelada())) // seguridad extra
                .collect(Collectors.toList());

        List<Integer> last5Goles = ultimos5.stream()
                .map(p -> Optional.ofNullable(p.getGolesMarcados()).orElse(0))
                .collect(Collectors.toList());

        List<Integer> last5Asist = ultimos5.stream()
                .map(p -> Optional.ofNullable(p.getAsistencias()).orElse(0))
                .collect(Collectors.toList());

        List<String> last5Labels = ultimos5.stream()
                .map(p -> {
                    try {
                        return p.getEncuentro().getFecha().format(LABEL_DATE_FMT);
                    } catch (Exception e) {
                        return "N/A";
                    }
                })
                .collect(Collectors.toList());

        while (last5Goles.size() < 5) last5Goles.add(0);
        while (last5Asist.size() < 5) last5Asist.add(0);
        while (last5Labels.size() < 5) last5Labels.add("N/A");
// ---------- normalización para barras (UI-friendly) ----------
        last5Goles = last5Goles.stream()
                .map(this::normalizarABarra)
                .collect(Collectors.toList());

        last5Asist = last5Asist.stream()
                .map(this::normalizarABarra)
                .collect(Collectors.toList());


        dto.setLast5Goles(last5Goles);
        dto.setLast5Asistencias(last5Asist);
        dto.setLast5Labels(last5Labels);

        // ---------- Top 3 posiciones más frecuentes (histórico, sin canceladas) ----------
        List<ParticipationPlayer> historial = participationRepo.findByJugadorIdAndCanceladaFalse(player.getId())
                .stream()
                .filter(p -> p.getPosicionDeJuego() != null)
                .collect(Collectors.toList());

        // ---------- Partidos con gol / asistencia (histórico completo) ----------
        int partidosConGolTotal = 0;
        int partidosConAsistenciaTotal = 0;

        for (ParticipationPlayer p : historial) {
            int goles = Optional.ofNullable(p.getGolesMarcados()).orElse(0);
            int asist = Optional.ofNullable(p.getAsistencias()).orElse(0);

            if (goles > 0) partidosConGolTotal++;
            if (asist > 0) partidosConAsistenciaTotal++;
        }

        dto.setPartidosConGol(partidosConGolTotal);
        dto.setPartidosConAsistencia(partidosConAsistenciaTotal);

        calcularImpactoEquipo(dto);

        Map<PlayingPosition, Long> posCounts = historial.stream()
                .collect(Collectors.groupingBy(ParticipationPlayer::getPosicionDeJuego, Collectors.counting()));

        var sortedPos = posCounts.entrySet().stream()
                .sorted(Map.Entry.<PlayingPosition, Long>comparingByValue().reversed())
                .limit(3)
                .collect(Collectors.toList());

        List<String> topPositions = sortedPos.stream()
                .map(e -> e.getKey().name())
                .collect(Collectors.toList());

        List<Long> topPositionsCounts = sortedPos.stream()
                .map(Map.Entry::getValue)
                .collect(Collectors.toList());

        // rellenar a tamaño 3 si necesario para la vista
        while (topPositions.size() < 3) topPositions.add("-");
        while (topPositionsCounts.size() < 3) topPositionsCounts.add(0L);

        dto.setTopPositions(topPositions);
        dto.setTopPositionsCounts(topPositionsCounts);

        // porcentaje y nombre de la posicion principal (si existe)
        long totalPosiciones = historial.size();
        if (!sortedPos.isEmpty() && totalPosiciones > 0) {
            long principalCount = sortedPos.get(0).getValue();
            dto.setPorcentajePosicionPrincipal((int) ((principalCount * 100) / totalPosiciones));
            dto.setPosicionPrincipal(sortedPos.get(0).getKey().name());
        } else {
            dto.setPorcentajePosicionPrincipal(0);
            dto.setPosicionPrincipal(null);
        }

        // ---------- Participaciones recientes: conteos (con/ sin gol y asist) ----------
        int conGol = 0, sinGol = 0, conAsist = 0, sinAsist = 0;
        for (var p : ultimos5) {
            int goles = Optional.ofNullable(p.getGolesMarcados()).orElse(0);
            int asis = Optional.ofNullable(p.getAsistencias()).orElse(0);
            if (goles > 0) conGol++;
            else sinGol++;
            if (asis > 0) conAsist++;
            else sinAsist++;
        }
        dto.setPartidosRecientesConGol(conGol);
        dto.setPartidosRecientesSinGoles(sinGol);
        dto.setPartidosRecientesConAsistencia(conAsist);
        dto.setPartidosRecientesSinAsistencias(sinAsist);

        // ---------- Mensajes de retroalimentación (mantener humor ágil) ----------
        // ================= MENSAJES DE RETROALIMENTACIÓN =================

        dto.setMensajeRachaGoles(
                generarMensajeRachaGoles(dto)
        );

        dto.setMensajeRachaAsistencias(
                generarMensajeRachaAsistencias(dto)
        );

        dto.setMensajeCompromiso(
                generarMensajeCompromiso(dto)
        );


        // ----------------------------
        // -> Poblar participationStatus dentro del DTO (no romper si falla)
        // ----------------------------
        try {
            ParticipationStatusDTO estado = participationService.obtenerEstadoDetalladoParticipacion(username);
            dto.setParticipationStatus(estado);
        } catch (ResponseStatusException rse) {
            dto.setParticipationStatus(ParticipationStatusDTO.builder()
                    .confirmado(false)
                    .equipo(null)
                    .posicion(null)
                    .encuentroId(null)
                    .pagoInmediato(false)
                    .pagaraDespues(false)
                    .confirmadoPorAdmin(false)
                    .build());
        } catch (Exception ex) {
            dto.setParticipationStatus(ParticipationStatusDTO.builder()
                    .confirmado(false)
                    .equipo(null)
                    .posicion(null)
                    .encuentroId(null)
                    .pagoInmediato(false)
                    .pagaraDespues(false)
                    .confirmadoPorAdmin(false)
                    .build());
        }

// === KPI OFENSIVO (MUY IMPORTANTE) ===
        calcularFormaOfensiva(dto);

// === KPI ARQUERO ===
// 1️⃣ Filtramos solo participaciones donde fue arquero
        List<ParticipationPlayer> participacionesArquero = participationRepo
                .findByJugadorIdAndCanceladaFalse(player.getId()).stream()
                .filter(ParticipationPlayer::isFueArquero)
                .toList();

        int vecesComoArquero = participacionesArquero.size();

// 2️⃣ Partidos ganados, empatados y perdidos como arquero
        int partidosGanadosComoArquero = (int) participacionesArquero.stream()
                .filter(p -> p.getEquipo() != null && p.getEquipo().getResultado() == ResultadoEquipo.GANO)
                .count();

        int partidosEmpatadosComoArquero = (int) participacionesArquero.stream()
                .filter(p -> p.getEquipo() != null && p.getEquipo().getResultado() == ResultadoEquipo.EMPATE)
                .count();

        int partidosPerdidosComoArquero = vecesComoArquero - (partidosGanadosComoArquero + partidosEmpatadosComoArquero);

// 3️⃣ Total de goles recibidos como arquero (del equipo contrario)
        int totalGolesRecibidosComoArquero = participacionesArquero.stream()
                .mapToInt(p -> {
                    if (p.getEquipo() == null || p.getEncuentro() == null) return 0;
                    Match match = p.getEncuentro();
                    Team equipoJugador = p.getEquipo();
                    // Determinar goles recibidos según equipo contrario
                    if (equipoJugador.equals(match.getEquipoA())) {
                        return Optional.ofNullable(match.getEquipoB().getTotalGolesMarcados()).orElse(0);
                    } else {
                        return Optional.ofNullable(match.getEquipoA().getTotalGolesMarcados()).orElse(0);
                    }
                }).sum();

// 4️⃣ Guardamos veces como arquero en el DTO
        dto.setVecesComoArquero(vecesComoArquero);

// 5️⃣ Llamamos al método que calcula los KPIs de arquero
        calcularKPIsArquero(
                dto,
                vecesComoArquero,
                partidosGanadosComoArquero,
                partidosEmpatadosComoArquero,
                partidosPerdidosComoArquero,
                totalGolesRecibidosComoArquero
        );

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
        return statsRepo.findAll().stream()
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
        return statsRepo.findAll().stream()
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
        var stats = statsRepo.findAll();
        double avg = stats.isEmpty() ? 0 :
                stats.stream().mapToInt(PlayerStats::getTotalGoles).average().orElse(0);
        return round1(avg);
    }

    @Override
    public double obtenerPromedioAsistenciasGlobal() {
        var stats = statsRepo.findAll();
        double avg = stats.isEmpty() ? 0 :
                stats.stream().mapToInt(PlayerStats::getTotalAsistencias).average().orElse(0);
        return round1(avg);
    }

    //metodo legacy para mensajes de racha de goles
    @Override
    public List<String> generarFrasesDeRetroalimentacion(PlayerStatsDTO stats) {
        List<String> frases = new ArrayList<>();

        int goles = stats.getPartidosRecientesConGol();
        int asist = stats.getPartidosRecientesConAsistencia();
        double asistencia = stats.getPorcentajeAsistencia();

        int impacto = goles + asist;

        // ----------------- IMPACTO OFENSIVO -----------------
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

        // ----------------- FORMA RECIENTE -----------------
        if (impacto >= 4) {
            frases.add("📈 Forma alta, estás siendo decisivo, Estas Nitido...");
        } else if (impacto == 2 || impacto == 3) {
            frases.add("⚖️ Forma irregular, alternas buenos y malos momentos, Se va a armar...");
        } else {
            frases.add("📉 Forma baja, es momento de reaccionar. Nolo esperaba de ti...");
        }

        // ----------------- COMPROMISO -----------------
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


    // ------------------------- Helpers -------------------------
    private double round1(double v) {
        return Math.round(v * 10d) / 10d;
    }

    private int normalizarABarra(int valor) {
        return Math.min(valor, 5) * 20; // 0–100 %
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
            dto.setDescripcionForma("solo va a contribuir con la asistencia, Nolo esperaba de ti...");
        }
    }

    private int calcularIndiceOfensivo(PlayerStatsDTO dto) {
        int indice = 0;

        // Goles recientes
        indice += dto.getPartidosRecientesConGol() * 3;

        // Asistencias recientes
        indice += dto.getPartidosRecientesConAsistencia() * 2;

        // Porcentaje de asistencia
        if (dto.getPorcentajeAsistencia() >= 90) {
            indice += 4;
        } else if (dto.getPorcentajeAsistencia() >= 70) {
            indice += 2;
        } else if (dto.getPorcentajeAsistencia() >= 50) {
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

        // Guardamos para UI
        dto.setWinRate(winRate);
        dto.setDrawRate(drawRate);
        dto.setGolRate(golRate);
        dto.setAsistenciaRate(asistRate);
        dto.setParticipacionRate(participRate);

        // Fórmula balanceada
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

        // Win / Draw / Lose rate
        dto.setWinRateArquero((int) Math.round(safeDiv(partidosGanados, vecesComoArquero) * 100.0));
        dto.setDrawRateArquero((int) Math.round(safeDiv(partidosEmpatados, vecesComoArquero) * 100.0));
        dto.setLoseRateArquero((int) Math.round(safeDiv(partidosPerdidos, vecesComoArquero) * 100.0));

        // Promedio de goles recibidos y KPI positivo
        double promedioGolesRecibidos = safeDiv(totalGolesRecibidos, vecesComoArquero);
        double golesRecibidosKPI = Math.max(0, 100.0 - promedioGolesRecibidos * 10.0);
        golesRecibidosKPI = round1(golesRecibidosKPI);

        dto.setPromedioGolesRecibidos(round1(promedioGolesRecibidos));
        dto.setGolRate((int) Math.round(golesRecibidosKPI));

        // Impacto ponderado (win 40%, draw 20%, participación 20%, golesRecibidos 20%)
        double impacto = dto.getWinRateArquero() * 0.40
                + dto.getDrawRateArquero() * 0.20
                + porcentajeComoArquero * 0.20
                + golesRecibidosKPI * 0.20;

        dto.setImpactoArquero((int) Math.round(impacto));
    }


    // =======================
// Métodos auxiliares privados
// =======================
    private double safeDiv(int numerador, int denominador) {
        return denominador == 0 ? 0.0 : ((double) numerador / denominador);
    }

}
