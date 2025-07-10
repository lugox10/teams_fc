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

    public static MatchDTO toDto(Match match) {
        MatchDTO dto = new MatchDTO();
        dto.setFecha(match.getFecha());
        dto.setJornada(match.getJornada());
        dto.setUbicacion(match.getUbicacion());
        dto.setHoraInicio(match.getHoraInicio());
        dto.setTipoDeCancha(match.getTipoDeCancha());
        dto.setFotoCancha(match.getFotoCancha());
        dto.setDuracion(match.getDuracion());
        dto.setClima(match.getClima());
        // Estos campos nuevos sólo si querés verlos en la creación
        dto.setNombreEquipoA(match.getEquipoA() != null ? match.getEquipoA().getNombre() : null);
        dto.setNombreEquipoB(match.getEquipoB() != null ? match.getEquipoB().getNombre() : null);
     dto.setGolesEquipoA(Integer.valueOf (match.getGolesEquipoA ()));
        dto.setGolesEquipoB(Integer.valueOf (match.getGolesEquipoB ()));
        return dto;
    }

    public static Match toEntity(MatchDTO dto) {
        Match match = new Match();
        match.setFecha(dto.getFecha());
        match.setJornada(dto.getJornada());
        match.setUbicacion(dto.getUbicacion());
        match.setHoraInicio(dto.getHoraInicio());
        match.setTipoDeCancha(dto.getTipoDeCancha());
        match.setFotoCancha(dto.getFotoCancha());
        match.setDuracion(dto.getDuracion());
        match.setClima(dto.getClima());
        // No seteamos equipos ni goles aquí, lo maneja el servicio
        return match;
    }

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

        // Goles como texto (si es null, lo manejamos como "-")
        String golesA = match.getGolesEquipoA() != null ? String.valueOf(match.getGolesEquipoA()) : "-";
        String golesB = match.getGolesEquipoB() != null ? String.valueOf(match.getGolesEquipoB()) : "-";
        dto.setGolesEquipoA(golesA);
        dto.setGolesEquipoB(golesB);

        // Nombres de equipos
        String nombreA = match.getEquipoA() != null ? match.getEquipoA().getNombre() : "Equipo A";
        String nombreB = match.getEquipoB() != null ? match.getEquipoB().getNombre() : "Equipo B";
        dto.setNombreEquipoA(nombreA);
        dto.setNombreEquipoB(nombreB);

        // Resumen tipo "Rodillones 3 - 2 Inclencos"
        dto.setResumenResultado(nombreA + " " + golesA + " - " + golesB + " " + nombreB);

        // Jugadores confirmados
        int confirmados = (int) jugadoresDTO.stream()
                .filter(ParticipationPlayerDTO::isAsistenciaConfirmada)
                .count();
        dto.setJugadoresConfirmados(confirmados);

        // Conteo por posición
        Map<PlayingPosition, Long> conteo = jugadoresDTO.stream()
                .filter(ParticipationPlayerDTO::isAsistenciaConfirmada)
                .collect(Collectors.groupingBy(
                        ParticipationPlayerDTO::getPosicionDeJuego,
                        Collectors.counting()
                ));
        dto.setCantidadPorPosicion(conteo);

        // Jugadores
        dto.setJugadores(jugadoresDTO);

        return dto;
    }


}
