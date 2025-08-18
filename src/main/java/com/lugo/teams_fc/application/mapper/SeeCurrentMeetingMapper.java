package com.lugo.teams_fc.application.mapper;

import com.lugo.teams_fc.application.dto.SeeCurrentMeetingDTO;
import com.lugo.teams_fc.domain.model.Match;
import com.lugo.teams_fc.domain.model.ParticipationPlayer;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class SeeCurrentMeetingMapper {

    public static SeeCurrentMeetingDTO toDTO(Match encuentro, List<ParticipationPlayer> confirmados) {
        SeeCurrentMeetingDTO dto = new SeeCurrentMeetingDTO();

        // 🔹 Si no hay encuentro
        if (encuentro == null) {
            dto.setEquipos(Collections.emptyList());
            dto.setFotoCancha("/images/default_no_match.png");
            dto.setObservaciones("No hay encuentros disponibles para hoy");
            return dto;
        }

        // 🔹 Datos del encuentro
        dto.setId(encuentro.getId());
        dto.setFecha(encuentro.getFecha());
        dto.setJornada(encuentro.getJornada());
        dto.setUbicacion(encuentro.getUbicacion());
        dto.setHoraInicio(encuentro.getHoraInicio());
        dto.setDuracion(encuentro.getDuracion());
        dto.setTipoDeCancha(encuentro.getTipoDeCancha());
        dto.setObservaciones(encuentro.getObservaciones());

        // Foto de cancha: si es null o vacía, usar default
        dto.setFotoCancha(encuentro.getFotoCancha() != null && !encuentro.getFotoCancha().isEmpty()
                ? encuentro.getFotoCancha()
                : "/images/default_field.png");

        // 🔹 Si no hay jugadores confirmados
        if (confirmados == null || confirmados.isEmpty()) {
            dto.setEquipos(Collections.emptyList());
            return dto;
        }

        // 🔹 Agrupamos jugadores por equipo
        Map<String, List<ParticipationPlayer>> porEquipo = confirmados.stream()
                .filter(p -> p.getEquipo() != null)
                .collect(Collectors.groupingBy(p -> p.getEquipo().getNombre()));

        // 🔹 Construimos lista de equipos
        List<SeeCurrentMeetingDTO.EquipoDTO> equipos = porEquipo.entrySet().stream().map(entry -> {
            SeeCurrentMeetingDTO.EquipoDTO equipoDTO = new SeeCurrentMeetingDTO.EquipoDTO();
            equipoDTO.setNombre(entry.getKey());

            List<ParticipationPlayer> jugadoresDelEquipo = entry.getValue();

            // Observaciones del equipo
            equipoDTO.setObservacionesTeam(
                    !jugadoresDelEquipo.isEmpty() && jugadoresDelEquipo.get(0).getEquipo() != null
                            ? jugadoresDelEquipo.get(0).getEquipo().getObservacionesTeam()
                            : ""
            );

            // Goles y asistencias totales
            equipoDTO.setGolesMarcados(jugadoresDelEquipo.stream().mapToInt(ParticipationPlayer::getGolesMarcados).sum());
            equipoDTO.setAsistencias(jugadoresDelEquipo.stream().mapToInt(ParticipationPlayer::getAsistencias).sum());

            // Jugadores del equipo → Mapeamos a JugadorDTO
            List<SeeCurrentMeetingDTO.JugadorDTO> jugadores = jugadoresDelEquipo.stream().map(p -> {
                SeeCurrentMeetingDTO.JugadorDTO jugadorDTO = new SeeCurrentMeetingDTO.JugadorDTO();
                jugadorDTO.setUsername(p.getJugador() != null ? p.getJugador().getUserName() : "Desconocido");
                jugadorDTO.setPosicion(p.getPosicionDeJuego() != null ? p.getPosicionDeJuego().name() : "Sin posición");
                jugadorDTO.setGolesMarcados(p.getGolesMarcados());
                jugadorDTO.setAsistencias(p.getAsistencias());
                return jugadorDTO;
            }).collect(Collectors.toList());

            equipoDTO.setJugadores(jugadores);

            return equipoDTO;
        }).collect(Collectors.toList());

        dto.setEquipos(equipos);
        return dto;
    }
}
