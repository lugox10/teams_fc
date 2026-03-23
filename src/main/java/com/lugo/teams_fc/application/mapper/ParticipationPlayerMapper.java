package com.lugo.teams_fc.application.mapper;

import com.lugo.teams_fc.application.dto.DTOsTeamsFC.ParticipationPlayerDTO;
import com.lugo.teams_fc.domain.model.ParticipationPlayer;

import java.time.format.DateTimeFormatter;

public final class ParticipationPlayerMapper {

    private ParticipationPlayerMapper() {}

    private static final DateTimeFormatter FECHA_FORMATTER =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public static ParticipationPlayerDTO toDTO(ParticipationPlayer p) {
        if (p == null) return null;

        ParticipationPlayerDTO dto = new ParticipationPlayerDTO();

        // === Básicos ===
        dto.setId(p.getId());
        dto.setAsistenciaConfirmada(Boolean.TRUE.equals(p.isAsistenciaConfirmada()));
        dto.setCancelada(Boolean.TRUE.equals(p.isCancelada()));
        dto.setFueArquero(Boolean.TRUE.equals(p.isFueArquero()));

        dto.setGolesMarcados(p.getGolesMarcados() != null ? p.getGolesMarcados() : 0);
        dto.setAsistencias(p.getAsistencias() != null ? p.getAsistencias() : 0);

        dto.setPagoInmediato(Boolean.TRUE.equals(p.isPagoInmediato()));
        dto.setPagaraDespues(Boolean.TRUE.equals(p.isPagaraDespues()));
        dto.setConfirmadoPorAdmin(Boolean.TRUE.equals(p.isConfirmadoPorAdmin()));

        // === Foto del jugador (NUEVO) ===
        if (p.getJugador() != null && p.getJugador().getPhoto() != null && !p.getJugador().getPhoto().isBlank()) {
            dto.setPhotoUrl("/uploads/" + p.getJugador().getPhoto());
        } else {
            dto.setPhotoUrl(null);
        }

        // === Jugador ===
        if (p.getJugador() != null) {
            dto.setJugadorId(p.getJugador().getId());
            dto.setUserName(p.getJugador().getUserName());

            String nombre = p.getJugador().getName();
            String apellido = p.getJugador().getLastName();

            dto.setNombreJugador(
                    ((nombre != null ? nombre : "") + " " +
                            (apellido != null ? apellido : "")).trim()
            );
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
            dto.setEquipoId(p.getEquipo().getId());
            dto.setNombreEquipo(p.getEquipo().getNombre());
            dto.setEquipo(p.getEquipo().getNombre());
            dto.setEquipoNombre(p.getEquipo().getNombre());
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