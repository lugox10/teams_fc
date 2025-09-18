package com.lugo.teams_fc.application.mapper;

import com.lugo.teams_fc.application.dto.ParticipationPlayerDTO;
import com.lugo.teams_fc.domain.model.ParticipationPlayer;

import java.time.format.DateTimeFormatter;

public class ParticipationPlayerMapper {

    private static final DateTimeFormatter FECHA_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public static ParticipationPlayerDTO toDTO(ParticipationPlayer p) {
        if (p == null) return null;

        ParticipationPlayerDTO dto = new ParticipationPlayerDTO();

        // === Básicos / flags ===
        dto.setId(p.getId());
        dto.setAsistenciaConfirmada(p.isAsistenciaConfirmada());
        dto.setCancelada(p.isCancelada());
        dto.setFueArquero(p.isFueArquero());

        // estadísticas simples (evitar NPE)
        dto.setGolesMarcados(p.getGolesMarcados() != null ? p.getGolesMarcados() : 0);
        dto.setAsistencias(p.getAsistencias() != null ? p.getAsistencias() : 0);

        // flags de pago / confirmación por admin (si existen en la entidad)
        // usamos Boolean.TRUE.equals(...) para evitar problemas con posibles nulls
        try {
            dto.setPagoInmediato(Boolean.TRUE.equals(p.isPagoInmediato()));
        } catch (NoSuchMethodError | Exception ignored) { /* si no existe, queda false */ }

        try {
            dto.setPagaraDespues(Boolean.TRUE.equals(p.isPagaraDespues()));
        } catch (NoSuchMethodError | Exception ignored) { /* si no existe, queda false */ }

        try {
            dto.setConfirmadoPorAdmin(Boolean.TRUE.equals(p.isConfirmadoPorAdmin()));
        } catch (NoSuchMethodError | Exception ignored) { /* si no existe, queda false */ }

        // === Jugador ===
        if (p.getJugador() != null) {
            dto.setJugadorId(p.getJugador().getId());
            dto.setUserName(p.getJugador().getUserName());
            String nombre = (p.getJugador().getName() == null ? "" : p.getJugador().getName());
            String apellido = (p.getJugador().getLastName() == null ? "" : p.getJugador().getLastName());
            dto.setNombreJugador((nombre + " " + apellido).trim());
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
            String nombreEquipo = p.getEquipo().getNombre();
            dto.setNombreEquipo(nombreEquipo); // campo original
            dto.setEquipo(nombreEquipo);       // alias para thymeleaf
            dto.setEquipoNombre(nombreEquipo); // alias fallback
            dto.setEquipoId(p.getEquipo().getId());
        }

        // === Posición ===
        if (p.getPosicionDeJuego() != null) {
            dto.setPosicionDeJuego(p.getPosicionDeJuego()); // campo original
            dto.setPosicion(p.getPosicionDeJuego());       // alias (enum)
            dto.setPosicionNombre(p.getPosicionDeJuego().name()); // alias (string)
        }

        return dto;
    }
}
