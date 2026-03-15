package com.lugo.teams_fc.application.mapper;

import com.lugo.teams_fc.application.dto.DTOsTeamsFC.*;
import com.lugo.teams_fc.domain.model.EstadoEncuentro;
import com.lugo.teams_fc.domain.model.Match;
import com.lugo.teams_fc.domain.model.PlayingPosition;
import com.lugo.teams_fc.domain.model.Team;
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

    // =======================
    // Escritura: DTO → Entity
    // =======================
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
        match.setEstado(dto.getEstado() != null ? dto.getEstado() : EstadoEncuentro.ACTUAL);
        match.setGolesEquipoA(Optional.ofNullable(dto.getGolesEquipoA()).orElse(0));
        match.setGolesEquipoB(Optional.ofNullable(dto.getGolesEquipoB()).orElse(0));


        // Mapear equipos usando TeamMapper
        if (dto.getEquipoA() != null) {
            Team teamA = new Team();
            teamA.setNombre(dto.getEquipoA().getNombre());
            teamA.setObservacionesTeam(dto.getEquipoA().getObservacionesTeam());
            teamA.setEncuentro(match);
            match.setEquipoA(teamA);
        }

        if (dto.getEquipoB() != null) {
            Team teamB = new Team();
            teamB.setNombre(dto.getEquipoB().getNombre());
            teamB.setObservacionesTeam(dto.getEquipoB().getObservacionesTeam());
            teamB.setEncuentro(match);
            match.setEquipoB(teamB);
        }

        return match;
    }

    // =======================
    // Lectura: Entity → DTO general
    // =======================
    public MatchDTO toDTO(Match match) {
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
        dto.setGolesEquipoA(match.getGolesEquipoA());
        dto.setGolesEquipoB(match.getGolesEquipoB());

        if (match.getEquipoA() != null) {
            MatchDTO.EquiposDTO teamA = new MatchDTO.EquiposDTO ();
            teamA.setNombre(match.getEquipoA().getNombre());
            teamA.setObservacionesTeam(match.getEquipoA().getObservacionesTeam());
            dto.setEquipoA(teamA);
        }

        if (match.getEquipoB() != null) {
            MatchDTO.EquiposDTO teamB = new MatchDTO.EquiposDTO ();
            teamB.setNombre(match.getEquipoB().getNombre());
            teamB.setObservacionesTeam(match.getEquipoB().getObservacionesTeam());
            dto.setEquipoB(teamB);
        }

        return dto;
    }

    // =======================
    // Lectura: Entity → DTO Detallado
    // =======================
    // dentro de MatchMapper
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
        dto.setHoraInicio(match.getHoraInicio());
        dto.setObservaciones(match.getObservaciones());
        dto.setFotoCancha(match.getFotoCancha());
        // Asignar fotoCancha con prefijo /uploads/
        String foto = match.getFotoCancha();
        if (foto != null && !foto.isBlank()) {
            dto.setFotoCancha(foto.startsWith("/") ? foto : "/uploads/" + foto);
        } else {
            dto.setFotoCancha(null);
        }

        dto.setEquipoA(match.getEquipoA() != null ? teamMapper.toDTO(match.getEquipoA()) : null);
        dto.setEquipoB(match.getEquipoB() != null ? teamMapper.toDTO(match.getEquipoB()) : null);

        dto.setGolesEquipoA(String.valueOf(Optional.ofNullable(match.getGolesEquipoA()).orElse(0)));
        dto.setGolesEquipoB(String.valueOf(Optional.ofNullable(match.getGolesEquipoB()).orElse(0)));

        // ✔ Garantizar lista no-nula en el DTO
        List<ParticipationPlayerDTO> jugadoresNoNulos = jugadoresDTO == null ? List.of() : jugadoresDTO;
        dto.setJugadores(jugadoresNoNulos);

        // Jugadores confirmados (usar lista ya saneada)
        int confirmados = (int) jugadoresNoNulos.stream()
                .filter(ParticipationPlayerDTO::isAsistenciaConfirmada)
                .count();
        dto.setJugadoresConfirmados(confirmados);

        // Conteo por posición
        Map<PlayingPosition, Long> conteo = jugadoresNoNulos.stream()
                .filter(ParticipationPlayerDTO::isAsistenciaConfirmada)
                .collect(Collectors.groupingBy(
                        ParticipationPlayerDTO::getPosicionDeJuego,
                        Collectors.counting()));
        dto.setCantidadPorPosicion(conteo);

        return dto;
    }

    // =======================
    // Lectura: Entity → DTO Resumen
    // =======================
    public MatchResumenDTO toResumenDTO(Match match, int confirmados) {
        if (match == null) return null;
        MatchResumenDTO dto = new MatchResumenDTO();
        dto.setId(match.getId());
        dto.setFecha(match.getFecha());
        dto.setJornada(match.getJornada());
        dto.setEstado(match.getEstado());
        dto.setGolesEquipoA(match.getGolesEquipoA());
        dto.setGolesEquipoB(match.getGolesEquipoB());
        dto.setEquipoA(teamMapper.toDTO(match.getEquipoA()));
        dto.setEquipoB(teamMapper.toDTO(match.getEquipoB()));
        dto.setJugadoresConfirmados(confirmados);
        dto.setObservaciones(match.getObservaciones());
        dto.setEstadisticas(null); // o calcular si quieres

        // Nuevos campos
        dto.setUbicacion(match.getUbicacion());
        dto.setHoraInicio(match.getHoraInicio());
        dto.setDuracion(match.getDuracion());
        dto.setTipoDeCancha(match.getTipoDeCancha());
        dto.setClima(match.getClima());
        // si aún lo quieres mantener

        // Calcular URL de la foto
        String foto = match.getFotoCancha();
        if (foto != null && !foto.isBlank()) {
            dto.setFotoUrl(foto.startsWith("/") ? foto : "/uploads/" + foto);
        } else {
            dto.setFotoUrl(null);
        }

        return dto;
    }
    public static MatchAdminViewDTO toAdminView(Match match) {
        MatchAdminViewDTO dto = new MatchAdminViewDTO();
        dto.setId(match.getId());
        dto.setJornada(match.getJornada());
        dto.setNombreEquipoA(
                match.getEquipoA() != null ? match.getEquipoA().getNombre() : "Equipo A"
        );
        dto.setNombreEquipoB(
                match.getEquipoB() != null ? match.getEquipoB().getNombre() : "Equipo B"
        );
        return dto;
    }





}