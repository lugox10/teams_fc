package com.lugo.teams_fc.application.mapper;

import com.lugo.teams_fc.application.dto.*;
import com.lugo.teams_fc.domain.model.Match;
import com.lugo.teams_fc.domain.model.PlayingPosition;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class MatchMapper {

    private final TeamMapper teamMapper;

    public MatchDTO toDto(Match match) {
        MatchDTO dto = new MatchDTO();
        dto.setFecha(match.getFecha());
        dto.setJornada(match.getJornada());
        dto.setUbicacion(match.getUbicacion());
        dto.setHoraInicio(match.getHoraInicio());
        dto.setTipoDeCancha(match.getTipoDeCancha());
        dto.setRutaFotoCancha(match.getFotoCancha());

        dto.setDuracion(match.getDuracion());
        dto.setClima(match.getClima());
        dto.setNombreEquipoA(match.getEquipoA() != null ? match.getEquipoA().getNombre() : null);
        dto.setNombreEquipoB(match.getEquipoB() != null ? match.getEquipoB().getNombre() : null);
        dto.setGolesEquipoA(match.getGolesEquipoA());
        dto.setGolesEquipoB(match.getGolesEquipoB());
        return dto;
    }

    public Match toEntity(MatchDTO dto) {
        Match match = new Match();
        match.setFecha(dto.getFecha());
        match.setJornada(dto.getJornada());
        match.setUbicacion(dto.getUbicacion());
        match.setHoraInicio(dto.getHoraInicio());
        match.setTipoDeCancha(dto.getTipoDeCancha());
        match.setFotoCancha(dto.getRutaFotoCancha());

        match.setDuracion(dto.getDuracion());
        match.setClima(dto.getClima());
        return match;
    }

    public MatchDetalleDTO toDetalleDTO(Match match, List<ParticipationPlayerDTO> jugadoresDTO) {
        MatchDetalleDTO dto = new MatchDetalleDTO();
        dto.setId(match.getId());
        dto.setFecha(match.getFecha());
        dto.setJornada(match.getJornada());
        dto.setUbicacion(match.getUbicacion());
        dto.setTipoDeCancha(match.getTipoDeCancha());
        dto.setDuracion(match.getDuracion());
        dto.setClima(match.getClima());
        dto.setEstado(match.getEstado());
        dto.setObservaciones(match.getObservaciones());

        String golesA = match.getGolesEquipoA() != null ? String.valueOf(match.getGolesEquipoA()) : "-";
        String golesB = match.getGolesEquipoB() != null ? String.valueOf(match.getGolesEquipoB()) : "-";
        dto.setGolesEquipoA(golesA);
        dto.setGolesEquipoB(golesB);

        String nombreA = match.getEquipoA() != null ? match.getEquipoA().getNombre() : "Equipo A";
        String nombreB = match.getEquipoB() != null ? match.getEquipoB().getNombre() : "Equipo B";
        dto.setResumenResultado(nombreA + " " + golesA + " - " + golesB + " " + nombreB);

        dto.setEquipoA(match.getEquipoA() != null ? teamMapper.toDTO(match.getEquipoA()) : null);
        dto.setEquipoB(match.getEquipoB() != null ? teamMapper.toDTO(match.getEquipoB()) : null);

        int confirmados = (int) jugadoresDTO.stream()
                .filter(ParticipationPlayerDTO::isAsistenciaConfirmada)
                .count();
        dto.setJugadoresConfirmados(confirmados);

        Map<PlayingPosition, Long> conteo = jugadoresDTO.stream()
                .filter(ParticipationPlayerDTO::isAsistenciaConfirmada)
                .collect(Collectors.groupingBy(
                        ParticipationPlayerDTO::getPosicionDeJuego,
                        Collectors.counting()));
        dto.setCantidadPorPosicion(conteo);

        dto.setJugadores(jugadoresDTO);

        Map<String, List<ParticipationPlayerDTO>> porEquipo = jugadoresDTO.stream()
                .filter(ParticipationPlayerDTO::isAsistenciaConfirmada)
                .collect(Collectors.groupingBy(ParticipationPlayerDTO::getNombreEquipo));
        dto.setJugadoresPorEquipo(porEquipo);

        return dto;
    }

    public MatchResumenDTO toResumenDTO(Match match, int confirmados) {
        MatchResumenDTO dto = new MatchResumenDTO();
        dto.setId(match.getId());
        dto.setFecha(match.getFecha());
        dto.setJornada(match.getJornada());
        dto.setUbicacion(match.getUbicacion());
        dto.setEstado(match.getEstado());
        dto.setGolesEquipoA(Optional.ofNullable(match.getGolesEquipoA()).orElse(0));
        dto.setGolesEquipoB(Optional.ofNullable(match.getGolesEquipoB()).orElse(0));
        dto.setEquipoA(match.getEquipoA() != null ? teamMapper.toDTO(match.getEquipoA()) : null);
        dto.setEquipoB(match.getEquipoB() != null ? teamMapper.toDTO(match.getEquipoB()) : null);
        dto.setJugadoresConfirmados(confirmados);

        dto.setObservaciones(match.getObservaciones());

        return dto;
    }
}
