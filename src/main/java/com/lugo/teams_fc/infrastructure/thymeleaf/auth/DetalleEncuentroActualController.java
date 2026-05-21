package com.lugo.teams_fc.infrastructure.thymeleaf.auth;

import com.lugo.teams_fc.application.dto.DTOsTeamsFC.*;
import com.lugo.teams_fc.application.service.services.MatchService;
import com.lugo.teams_fc.application.service.services.ParticipationService;
import com.lugo.teams_fc.application.service.league.ActiveLeagueService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

@Controller
@RequestMapping("/web/public")
public class DetalleEncuentroActualController {

    private static final Logger log = LoggerFactory.getLogger(DetalleEncuentroActualController.class);

    private final MatchService matchService;
    private final ParticipationService participationService;
    private final ActiveLeagueService activeLeagueService;

    public DetalleEncuentroActualController(MatchService matchService,
                                            ParticipationService participationService,
                                            ActiveLeagueService activeLeagueService) {
        this.matchService = matchService;
        this.participationService = participationService;
        this.activeLeagueService = activeLeagueService;
    }

    // =========================================================================
    // 1. DETALLE DEL ENCUENTRO ACTUAL (público, puede recibir ligaId o usar autenticación)
    // =========================================================================
    @GetMapping("/encuentro/actual")
    public String verDetalleDelEncuentroActual(
            @RequestParam(required = false) Long ligaId,
            Model model) {

        try {
            // Determinar liga y encuentro actual
            Long leagueId;
            SeeCurrentMeetingDTO encuentroActual;

            if (ligaId != null) {
                // Visitante con liga específica
                encuentroActual = matchService.verEncuentroActualPorLiga(ligaId)
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "No hay encuentro actual en esta liga"));
                leagueId = ligaId;
            } else {
                // Usuario autenticado (liga activa)
                encuentroActual = matchService.verEncuentroActual();
                leagueId = activeLeagueService.getCurrentLeagueId();
            }

            // Obtener detalle completo
            MatchDetalleDTO encuentro = matchService.obtenerDetalleDelEncuentro(encuentroActual.getId(), leagueId);
            model.addAttribute("encuentro", encuentro);

            // Equipos con jugadores (versión con o sin leagueId)
            List<TeamDTO> equipos = (ligaId != null)
                    ? matchService.obtenerEquiposDelEncuentroActualConJugadores(leagueId)
                    : matchService.obtenerEquiposDelEncuentroActualConJugadores();
            model.addAttribute("equipos", equipos);

            // Estadísticas básicas
            agregarEstadisticasAlModelo(model, encuentro.getJugadores());

            // Verificar si el usuario es admin (para mostrar opciones extra)
            model.addAttribute("isAdmin", esAdmin());

            // Posiciones disponibles
            List<PositionDisponibilidadDTO> posiciones = (ligaId != null)
                    ? participationService.obtenerPosicionesDisponiblesParaLiga(leagueId)
                    : participationService.obtenerPosicionesDisponiblesDelEncuentroActual();
            agregarPosicionesAlModelo(model, posiciones);

            // URL para volver al home
            model.addAttribute("volverUrl", construirVolverUrl(ligaId));

            return "public/verDetalleEncuentroActual";

        } catch (ResponseStatusException ex) {
            log.warn("Error al obtener encuentro actual: {}", ex.getReason());
            return "redirect:/web/home?sinEncuentro" + (ligaId != null ? "&ligaId=" + ligaId : "");
        }
    }

    // =========================================================================
    // 2. DETALLE DE CUALQUIER PARTIDO POR ID (público)
    // =========================================================================
    @GetMapping("/partido/{id}")
    public String verDetallePartido(@PathVariable Long id,
                                    @RequestParam(required = false) Long ligaId,
                                    Model model) {
        try {
            // Determinar leagueId (si no viene, lo obtenemos del partido)
            Long leagueId = ligaId;
            if (leagueId == null) {
                leagueId = matchService.findLeagueIdByMatchId(id)
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Partido no encontrado"));
            }

            // Obtener detalle completo (el servicio verifica que el partido pertenezca a la liga)
            MatchDetalleDTO detalle = matchService.obtenerDetalleDelEncuentro(id, leagueId);
            model.addAttribute("detalle", detalle);

            // Estadísticas básicas
            agregarEstadisticasAlModelo(model, detalle.getJugadores());

            // Posiciones disponibles (método específico por ID)
            List<PositionDisponibilidadDTO> posiciones = participationService.obtenerPosicionesDisponiblesParaEncuentro(id);
            agregarPosicionesAlModelo(model, posiciones);

            // Verificar si el usuario es admin
            model.addAttribute("isAdmin", esAdmin());

            // URL para volver al home
            model.addAttribute("volverUrl", construirVolverUrl(ligaId));

            return "public/detalle-partido";

        } catch (ResponseStatusException ex) {
            log.warn("Error al obtener detalle del partido {}: {}", id, ex.getReason());
            return "redirect:/web/home?error=partidoNoEncontrado" + (ligaId != null ? "&ligaId=" + ligaId : "");
        }
    }

    // =========================================================================
// BÚSQUEDA DE ENCUENTROS POR RANGO DE FECHAS (público)
// =========================================================================
    @GetMapping("/encuentros/entre-fechas")
    public String verEncuentrosEntreFechas(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(required = false) Long ligaId,
            Model model) {

        // 1. Determinar la liga: si no viene en parámetro, obtener del usuario autenticado (solo si está logueado)
        Long leagueId = ligaId;
        if (leagueId == null) {
            try {
                leagueId = activeLeagueService.getCurrentLeagueId();
            } catch (RuntimeException e) {
                // Usuario anónimo o sin liga
                leagueId = null;
            }
        }

        // Si no hay liga ni parámetro, mostrar error
        if (leagueId == null) {
            model.addAttribute("error", "No se pudo identificar la liga. Por favor, inicia sesión o especifica una liga.");
            model.addAttribute("encuentros", Collections.emptyList());
            return "public/encuentros/busqueda-entre-fechas";
        }

        List<MatchResumenDTO> encuentros;

        // 2. Si no se proporcionan fechas → mostrar los 2 últimos encuentros
        if (desde == null && hasta == null) {
            encuentros = matchService.getLastNMatches(leagueId, 2);
            model.addAttribute("modo", "ultimos");
        } else {
            // 3. Si hay fechas, validar rango máximo (1 año)
            if (desde == null) desde = LocalDate.now().minusDays(30);
            if (hasta == null) hasta = LocalDate.now();

            if (ChronoUnit.DAYS.between(desde, hasta) > 365) {
                model.addAttribute("error", "El rango de fechas no puede superar 1 año.");
                model.addAttribute("encuentros", Collections.emptyList());
                return "public/encuentros/busqueda-entre-fechas";
            }

            // 4. Buscar todos los partidos en el rango
            encuentros = matchService.obtenerEncuentrosEntreFechasConParticipaciones(desde, hasta, leagueId);

            // 5. Límite de seguridad (máximo 500)
            final int MAX_RESULTADOS = 500;
            if (encuentros.size() > MAX_RESULTADOS) {
                encuentros = encuentros.subList(0, MAX_RESULTADOS);
                model.addAttribute("warning", "Demasiados resultados. Se muestran los primeros " + MAX_RESULTADOS + ".");
            }
            model.addAttribute("modo", "busqueda");
        }

        // 6. Ordenar por fecha descendente (el más reciente primero)
        // 🔥 Convertir a lista mutable si es inmutable (por si acaso)
        if (encuentros.isEmpty()) {
            encuentros = new ArrayList<>();
        } else {
            // Asegurar que sea mutable
            if (!(encuentros instanceof ArrayList)) {
                encuentros = new ArrayList<>(encuentros);
            }
        }
        encuentros.sort(Comparator.comparing(MatchResumenDTO::getFecha).reversed());

        // 7. Destacar el último encuentro (el primero de la lista)
        if (!encuentros.isEmpty()) {
            model.addAttribute("ultimoEncuentro", encuentros.get(0));
        }

        model.addAttribute("encuentros", encuentros);
        model.addAttribute("desde", desde);
        model.addAttribute("hasta", hasta);
        model.addAttribute("ligaId", leagueId);
        return "public/encuentros/busqueda-entre-fechas";
    }

    // =========================================================================
    // MÉTODOS PRIVADOS AUXILIARES
    // =========================================================================

    /**
     * Agrega al modelo los totales de goles/asistencias y los máximos goleador/asistidor.
     */
    private void agregarEstadisticasAlModelo(Model model, List<ParticipationPlayerDTO> jugadores) {
        int totalGoles = jugadores.stream()
                .filter(j -> j.getGolesMarcados() != null)
                .mapToInt(ParticipationPlayerDTO::getGolesMarcados)
                .sum();
        int totalAsistencias = jugadores.stream()
                .filter(j -> j.getAsistencias() != null)
                .mapToInt(ParticipationPlayerDTO::getAsistencias)
                .sum();

        ParticipationPlayerDTO maxGoleador = jugadores.stream()
                .filter(j -> j.getGolesMarcados() != null && j.getGolesMarcados() > 0)
                .max(Comparator.comparingInt(ParticipationPlayerDTO::getGolesMarcados))
                .orElse(null);

        ParticipationPlayerDTO maxAsistidor = jugadores.stream()
                .filter(j -> j.getAsistencias() != null && j.getAsistencias() > 0)
                .max(Comparator.comparingInt(ParticipationPlayerDTO::getAsistencias))
                .orElse(null);

        model.addAttribute("totalGoles", totalGoles);
        model.addAttribute("totalAsistencias", totalAsistencias);
        model.addAttribute("maxGoleador", maxGoleador);
        model.addAttribute("maxAsistidor", maxAsistidor);
    }

    /**
     * Agrega al modelo las posiciones disponibles y los totales de cupos/ocupados.
     */
    private void agregarPosicionesAlModelo(Model model, List<PositionDisponibilidadDTO> posiciones) {
        int totalCupos = posiciones.stream().mapToInt(PositionDisponibilidadDTO::getTotal).sum();
        int totalOcupados = posiciones.stream().mapToInt(PositionDisponibilidadDTO::getOcupados).sum();
        model.addAttribute("posicionesDisponibles", posiciones);
        model.addAttribute("totalCupos", totalCupos);
        model.addAttribute("totalOcupados", totalOcupados);
    }

    /**
     * Construye la URL para volver al home, con o sin ligaId.
     */
    private String construirVolverUrl(Long ligaId) {
        return "/web/home" + (ligaId != null ? "?ligaId=" + ligaId : "");
    }

    /**
     * Verifica si el usuario actual tiene rol ADMIN.
     */
    private boolean esAdmin() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.isAuthenticated() &&
                !"anonymousUser".equals(auth.getPrincipal()) &&
                auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }
}