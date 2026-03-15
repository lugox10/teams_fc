package com.lugo.teams_fc.application.mapper;

import com.lugo.teams_fc.application.dto.DTOsTeamsFC.SeeCurrentMeetingDTO;
import com.lugo.teams_fc.application.dto.DTOsTeamsFC.TeamDTO;
import com.lugo.teams_fc.application.dto.DTOsTeamsFC.ParticipationPlayerDTO;
import com.lugo.teams_fc.domain.model.Match;
import com.lugo.teams_fc.domain.model.ParticipationPlayer;
import com.lugo.teams_fc.domain.model.Team;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Component
public class SeeCurrentMeetingMapper {

    private final TeamMapper teamMapper;

    public SeeCurrentMeetingMapper(TeamMapper teamMapper) {
        this.teamMapper = teamMapper;
    }

    /**
     * Mapea un Match y la lista de participaciones confirmadas a SeeCurrentMeetingDTO.
     * Agrupa las participaciones por equipo y construye TeamDTO usando teamMapper.toDTO(team, jugadoresDto).
     */
    public SeeCurrentMeetingDTO toDTO(Match encuentro, List<ParticipationPlayer> confirmados) {
        SeeCurrentMeetingDTO dto = new SeeCurrentMeetingDTO();

        if (encuentro == null) {
            dto.setEquipos(Collections.emptyList());
            dto.setFotoCancha("/images/default.png");
            dto.setObservaciones("No hay encuentros disponibles para hoy");
            return dto;
        }

        // Datos base del encuentro
        dto.setId(encuentro.getId());
        dto.setFecha(encuentro.getFecha());
        dto.setJornada(encuentro.getJornada());
        dto.setUbicacion(encuentro.getUbicacion());
        dto.setHoraInicio(encuentro.getHoraInicio());
        dto.setDuracion(encuentro.getDuracion());
        dto.setTipoDeCancha(encuentro.getTipoDeCancha());
        dto.setObservaciones(encuentro.getObservaciones());
        // Datos base del encuentro
        dto.setId(encuentro.getId());
        dto.setFecha(encuentro.getFecha());
        dto.setJornada(encuentro.getJornada());
        dto.setUbicacion(encuentro.getUbicacion());
        dto.setHoraInicio(encuentro.getHoraInicio());
        dto.setDuracion(encuentro.getDuracion());
        dto.setTipoDeCancha(encuentro.getTipoDeCancha());
        dto.setObservaciones(encuentro.getObservaciones());

// Foto con prefijo /uploads/
        String foto = encuentro.getFotoCancha();
        if (foto != null && !foto.isBlank()) {
            dto.setFotoCancha(foto.startsWith("/") ? foto : "/uploads/" + foto);
        } else {
            dto.setFotoCancha("/images/default.jpg");
        }

        List<TeamDTO> equipos = new ArrayList<>();

        Team equipoA = encuentro.getEquipoA();
        Team equipoB = encuentro.getEquipoB();

        // Función local para mapear participaciones de un equipo a ParticipationPlayerDTO
        List<ParticipationPlayer> finalConfirmados = confirmados;
        java.util.function.Function<Team, List<ParticipationPlayerDTO>> jugadoresDelEquipo = (Team t) -> {
            if (t == null) return Collections.<ParticipationPlayerDTO>emptyList();

            return finalConfirmados.stream()
                    .filter(p -> p.getEquipo() != null && Objects.equals(p.getEquipo().getId(), t.getId()))
                    .map(p -> ParticipationPlayerMapper.toDTO(p)) // usa tu mapper estático
                    .collect(Collectors.toList());
        };

        if (equipoA != null) {
            List<ParticipationPlayerDTO> jugadoresA = jugadoresDelEquipo.apply(equipoA);
            equipos.add(teamMapper.toDTO(equipoA, jugadoresA));
        }

        if (equipoB != null) {
            List<ParticipationPlayerDTO> jugadoresB = jugadoresDelEquipo.apply(equipoB);
            equipos.add(teamMapper.toDTO(equipoB, jugadoresB));
        }

        dto.setEquipos(equipos);
        return dto;
    }
}
