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

    // ---------- Convertir de Entity → DTO ----------
    public MatchDTO toDto(Match match) {
        if (match == null) return null;

        MatchDTO dto = new MatchDTO();
        dto.setFecha(match.getFecha());
        dto.setJornada(match.getJornada());
        dto.setUbicacion(match.getUbicacion());
        dto.setHoraInicio(match.getHoraInicio());
        dto.setTipoDeCancha(match.getTipoDeCancha());
        dto.setDuracion(match.getDuracion());
        dto.setClima(match.getClima());
        dto.setRutaFotoCancha(match.getFotoCancha());
        dto.setObservaciones(match.getObservaciones());
        dto.setEstado(match.getEstado());

        // Mapear equipos completos
        dto.setEquipoA(match.getEquipoA() != null ? teamMapper.toDTO(match.getEquipoA()) : null);
        dto.setEquipoB(match.getEquipoB() != null ? teamMapper.toDTO(match.getEquipoB()) : null);

        dto.setGolesEquipoA(match.getGolesEquipoA());
        dto.setGolesEquipoB(match.getGolesEquipoB());

        return dto;
    }

    // ---------- Convertir de DTO → Entity ----------
    public Match toEntity(MatchDTO dto) {
        if (dto == null) return null;

        Match match = new Match();
        match.setFecha(dto.getFecha());
        match.setJornada(dto.getJornada());
        match.setUbicacion(dto.getUbicacion());
        match.setHoraInicio(dto.getHoraInicio());
        match.setTipoDeCancha(dto.getTipoDeCancha());
        match.setDuracion(dto.getDuracion());
        match.setClima(dto.getClima());
        match.setFotoCancha(dto.getRutaFotoCancha());
        match.setObservaciones(dto.getObservaciones());
        match.setEstado(dto.getEstado());

        // Mapear equipos completos
        if (dto.getEquipoA() != null) {
            match.setEquipoA(teamMapper.toEntity(dto.getEquipoA()));
            match.getEquipoA().setEncuentro(match);
        }
        if (dto.getEquipoB() != null) {
            match.setEquipoB(teamMapper.toEntity(dto.getEquipoB()));
            match.getEquipoB().setEncuentro(match);
        }

        match.setGolesEquipoA(dto.getGolesEquipoA());
        match.setGolesEquipoB(dto.getGolesEquipoB());

        return match;
    }

    // ---------- DTO Detallado ----------
    public MatchDetalleDTO toDetalleDTO(Match match, List<ParticipationPlayerDTO> jugadoresDTO) {
        if (match == null) return null;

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

        String golesA = Optional.ofNullable(match.getGolesEquipoA()).map(String::valueOf).orElse("-");
        String golesB = Optional.ofNullable(match.getGolesEquipoB()).map(String::valueOf).orElse("-");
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

    // ---------- DTO Resumen ----------
    public MatchResumenDTO toResumenDTO(Match match, int confirmados) {
        if (match == null) return null;

        MatchResumenDTO dto = new MatchResumenDTO();
        dto.setId(match.getId());
        dto.setFecha(match.getFecha());
        dto.setJornada(match.getJornada());
        dto.setUbicacion(match.getUbicacion());
        dto.setEstado(match.getEstado());
        dto.setGolesEquipoA(match.getGolesEquipoA() != null ? match.getGolesEquipoA() : 0);
        dto.setGolesEquipoB(match.getGolesEquipoB() != null ? match.getGolesEquipoB() : 0);
        dto.setEquipoA(match.getEquipoA() != null ? teamMapper.toDTO(match.getEquipoA()) : null);
        dto.setEquipoB(match.getEquipoB() != null ? teamMapper.toDTO(match.getEquipoB()) : null);
        dto.setJugadoresConfirmados(confirmados);
        dto.setObservaciones(match.getObservaciones());

        return dto;
    }
}
