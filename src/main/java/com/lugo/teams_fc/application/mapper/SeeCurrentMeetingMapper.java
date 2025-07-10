package com.lugo.teams_fc.application.mapper;

import com.lugo.teams_fc.application.dto.SeeCurrentMeetingDTO;
import com.lugo.teams_fc.domain.model.Match;
import com.lugo.teams_fc.domain.model.ParticipationPlayer;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class SeeCurrentMeetingMapper {

    public static SeeCurrentMeetingDTO toDTO(Match encuentro, List<ParticipationPlayer> confirmados) {
        if (encuentro == null) return null; // 👈 Evitás NPE

        SeeCurrentMeetingDTO dto = new SeeCurrentMeetingDTO();
        dto.setId(encuentro.getId());
        dto.setFecha(encuentro.getFecha());
        dto.setJornada(encuentro.getJornada());
        dto.setUbicacion(encuentro.getUbicacion());
        dto.setHoraInicio(encuentro.getHoraInicio());
        dto.setDuracion(encuentro.getDuracion());
        dto.setTipoDeCancha(encuentro.getTipoDeCancha());
        dto.setFotoCancha(encuentro.getFotoCancha());

        // ⚽ Agrupar por nombre de equipo
        Map<String, List<ParticipationPlayer>> porEquipo = confirmados.stream()
                .filter(p -> p.getEquipo() != null)
                .collect(Collectors.groupingBy(p -> p.getEquipo().getNombre()));

        // 🎯 Mapear equipos
        List<SeeCurrentMeetingDTO.EquipoDTO> equipos = porEquipo.entrySet().stream()
                .map(entry -> {
                    SeeCurrentMeetingDTO.EquipoDTO equipoDTO = new SeeCurrentMeetingDTO.EquipoDTO();
                    equipoDTO.setNombre(entry.getKey());

                    List<SeeCurrentMeetingDTO.JugadorDTO> jugadores = entry.getValue().stream()
                            .map(p -> {
                                SeeCurrentMeetingDTO.JugadorDTO jugadorDTO = new SeeCurrentMeetingDTO.JugadorDTO();
                                jugadorDTO.setUsername(p.getJugador().getUserName());
                                jugadorDTO.setPosicion(p.getPosicionDeJuego() != null
                                        ? p.getPosicionDeJuego().name()
                                        : "Sin posición");
                                return jugadorDTO;
                            })
                            .toList();

                    equipoDTO.setJugadores(jugadores);
                    return equipoDTO;
                })
                .toList();

        dto.setEquipos(equipos);
        return dto;
    }
}
