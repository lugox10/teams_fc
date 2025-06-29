package com.lugo.teams_fc.application.mapper;

import com.lugo.teams_fc.application.dto.MatchDTO;
import com.lugo.teams_fc.application.dto.MatchDetalleDTO;
import com.lugo.teams_fc.application.dto.ParticipationPlayerDTO;
import com.lugo.teams_fc.domain.model.Match;
import com.lugo.teams_fc.domain.model.PlayingPosition;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class MatchMapper {

    // Para crear un DTO desde la entidad Match (uso general)
    public static MatchDTO toDto(Match match) {
        MatchDTO dto = new MatchDTO();
        dto.setFecha(match.getFecha());
        dto.setJornada(match.getJornada());
        dto.setEstado(match.getEstado());
        dto.setUbicacion(match.getUbicacion());
        dto.setTipoDeCancha(match.getTipoDeCancha());
        dto.setDuracion(match.getDuracion());
        dto.setClima(match.getClima());
        return dto;
    }

    // Para crear una entidad Match desde el DTO (creación o actualización)
    public static Match toEntity(MatchDTO dto) {
        Match match = new Match();
        match.setFecha(dto.getFecha());
        match.setJornada(dto.getJornada());
        match.setEstado(dto.getEstado());
        match.setUbicacion(dto.getUbicacion());
        match.setTipoDeCancha(dto.getTipoDeCancha());
        match.setDuracion(dto.getDuracion());
        match.setClima(dto.getClima());
        return match;
    }

    // ✅ Nuevo: Para mostrar el detalle completo del partido
    public static MatchDetalleDTO toDetalleDTO(Match match, List<ParticipationPlayerDTO> jugadoresDTO) {
        MatchDetalleDTO dto = new MatchDetalleDTO();
        dto.setId(match.getId());
        dto.setFecha(match.getFecha());
        dto.setJornada(match.getJornada());
        dto.setUbicacion(match.getUbicacion());
        dto.setTipoDeCancha(match.getTipoDeCancha());
        dto.setDuracion(match.getDuracion());
        dto.setClima(match.getClima());
        dto.setEstado(match.getEstado());

        // Jugadores confirmados (solo los que asistieron)
        int confirmados = (int) jugadoresDTO.stream()
                .filter(ParticipationPlayerDTO::isAsistenciaConfirmada)
                .count();
        dto.setJugadoresConfirmados(confirmados);

        // Conteo por posición (solo confirmados)
        Map<PlayingPosition, Long> conteo = jugadoresDTO.stream()
                .filter(ParticipationPlayerDTO::isAsistenciaConfirmada)
                .collect(Collectors.groupingBy(
                        ParticipationPlayerDTO::getPosicionDeJuego,
                        Collectors.counting()
                ));
        dto.setCantidadPorPosicion(conteo);

        // Lista completa
        dto.setJugadores(jugadoresDTO);

        return dto;
    }
}
