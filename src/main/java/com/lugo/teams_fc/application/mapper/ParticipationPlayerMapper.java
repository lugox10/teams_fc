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
        dto.setEsInvitado(p.isEsInvitado());   // nuevo

        dto.setGolesMarcados(p.getGolesMarcados() != null ? p.getGolesMarcados() : 0);
        dto.setAsistencias(p.getAsistencias() != null ? p.getAsistencias() : 0);

        dto.setPagoInmediato(Boolean.TRUE.equals(p.isPagoInmediato()));
        dto.setPagaraDespues(Boolean.TRUE.equals(p.isPagaraDespues()));
        dto.setConfirmadoPorAdmin(Boolean.TRUE.equals(p.isConfirmadoPorAdmin()));

        // === Foto del jugador (solo si es jugador real) ===
        if (p.getJugador() != null && p.getJugador().getPhoto() != null && !p.getJugador().getPhoto().isBlank()) {
            dto.setPhotoUrl("/uploads/" + p.getJugador().getPhoto());
        } else {
            dto.setPhotoUrl(null);
        }

        // === Datos del participante (jugador real o invitado) ===
        if (p.getJugador() != null) {
            // Jugador registrado
            dto.setJugadorId(p.getJugador().getId());
            dto.setUserName(p.getJugador().getUserName());

            String nombre = p.getJugador().getName();
            String apellido = p.getJugador().getLastName();
            dto.setNombreJugador(((nombre != null ? nombre : "") + " " + (apellido != null ? apellido : "")).trim());

            dto.setInvitadoUsername(null);
            dto.setInvitadoNombre(null);
            dto.setInvitadoApellido(null);
        } else {
            // Invitado anónimo
            dto.setJugadorId(null);
            dto.setUserName(p.getInvitadoUsername());   // ← apodo elegido
            dto.setNombreJugador(p.getInvitadoNombre() != null ?
                    p.getInvitadoNombre() + " " + (p.getInvitadoApellido() != null ? p.getInvitadoApellido() : "") :
                    p.getInvitadoUsername());            // si no hay nombre, usar el apodo

            // También guardamos los campos por si la vista los necesita
            dto.setInvitadoUsername(p.getInvitadoUsername());
            dto.setInvitadoNombre(p.getInvitadoNombre());
            dto.setInvitadoApellido(p.getInvitadoApellido());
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