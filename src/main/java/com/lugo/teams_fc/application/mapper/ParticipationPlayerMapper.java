package com.lugo.teams_fc.application.mapper;

import com.lugo.teams_fc.application.dto.ParticipationPlayerDTO;
import com.lugo.teams_fc.domain.model.ParticipationPlayer;

import java.time.format.DateTimeFormatter;
import java.util.Optional;

public class ParticipationPlayerMapper {

    private static final DateTimeFormatter FECHA_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public static ParticipationPlayerDTO toDTO(ParticipationPlayer p) {
        if (p == null) return null;

        ParticipationPlayerDTO dto = new ParticipationPlayerDTO();

        // === Básicos / flags ===
        dto.setId(p.getId());
        dto.setAsistenciaConfirmada(Boolean.TRUE.equals(p.isAsistenciaConfirmada()));
        dto.setCancelada(Boolean.TRUE.equals(p.isCancelada()));
        dto.setFueArquero(Boolean.TRUE.equals(p.isFueArquero()));

        // estadísticas: si querés mantener nulls, cambia la lógica aquí
        dto.setGolesMarcados(p.getGolesMarcados() != null ? p.getGolesMarcados() : 0);
        dto.setAsistencias(p.getAsistencias() != null ? p.getAsistencias() : 0);

        // flags de pago / confirmación por admin (null-safe)
        dto.setPagoInmediato(Boolean.TRUE.equals(p.isPagoInmediato()));
        dto.setPagaraDespues(Boolean.TRUE.equals(p.isPagaraDespues()));
        dto.setConfirmadoPorAdmin(Boolean.TRUE.equals(p.isConfirmadoPorAdmin()));

        // === Jugador ===
        if (p.getJugador() != null) {
            dto.setJugadorId(p.getJugador().getId());
            dto.setUserName(p.getJugador().getUserName());

            // Intentamos construir un nombre legible: priorizar campo completo si existe
            String nombreCompleto = null;
            try {
                // si tu entidad Player tiene getNombreCompleto()
                nombreCompleto = (String) Optional.ofNullable(
                        p.getJugador().getClass().getMethod("getNombreCompleto")).map(m -> {
                    try { return m.invoke(p.getJugador()); } catch (Exception ex) { return null; }
                }).orElse(null);
            } catch (Exception ignored) { /* ignore reflection fallback */ }

            if (nombreCompleto == null) {
                // fallback a campos comunes (ajustá si tu Player usa otros nombres)
                String nombre = Optional.ofNullable(p.getJugador().getName()).orElse("");
                String apellido = Optional.ofNullable(p.getJugador().getLastName()).orElse("");
                nombreCompleto = (nombre + " " + apellido).trim();
                if (nombreCompleto.isEmpty()) nombreCompleto = p.getJugador().getUserName();
            }
            dto.setNombreJugador(nombreCompleto);
        }

        // === Encuentro ===
        if (p.getEncuentro() != null) {
            dto.setEncuentroId(p.getEncuentro().getId());
            dto.setJornada(p.getEncuentro().getJornada());
            if (p.getEncuentro().getFecha() != null) {
                dto.setFecha(p.getEncuentro().getFecha().format(FECHA_FORMATTER));
            }
        }

        // === Equipo ===
        if (p.getEquipo() != null) {
            String nombreEquipo = Optional.ofNullable(p.getEquipo().getNombre()).orElse("Sin equipo");
            // seteamos tres alias que usás en distintos templates
            dto.setNombreEquipo(nombreEquipo);
            dto.setEquipo(nombreEquipo);
            dto.setEquipoNombre(nombreEquipo);
            dto.setEquipoId(p.getEquipo().getId());
        }

        // === Posición ===
        if (p.getPosicionDeJuego() != null) {
            dto.setPosicionDeJuego(p.getPosicionDeJuego());
            dto.setPosicion(p.getPosicionDeJuego());
            dto.setPosicionNombre(p.getPosicionDeJuego().name());
        }

        return dto;
    }
}
