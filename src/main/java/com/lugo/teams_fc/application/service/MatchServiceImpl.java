package com.lugo.teams_fc.application.service;

import com.lugo.teams_fc.application.dto.MatchDTO;
import com.lugo.teams_fc.domain.model.EstadoEncuentro;
import com.lugo.teams_fc.domain.model.Match;
import com.lugo.teams_fc.domain.repositories.MatchRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
public class MatchServiceImpl implements MatchService {

    private final MatchRepository repositorioEncuentro;

    public MatchServiceImpl(MatchRepository repositorioEncuentro) {
        this.repositorioEncuentro = repositorioEncuentro;
    }

    @Override
    public Match obtenerOCrearEncuentroDeHoy() {
        LocalDate hoy = LocalDate.now();
        Optional<Match> existente = repositorioEncuentro.findByFecha(hoy);
        return existente.orElseGet(() -> {
            Match nuevo = new Match();
            nuevo.setFecha(hoy);
            nuevo.setJornada("Encuentro de la semana");
            nuevo.setEstado(EstadoEncuentro.PENDIENTE);
            nuevo.setUbicacion("Campo por definir");
            nuevo.setTipoDeCancha("Sintética");
            nuevo.setDuracion(60);
            nuevo.setClima("Desconocido");
            return repositorioEncuentro.save(nuevo);
        });
    }

    @Override
    public Match crearEncuentro(MatchDTO dto) {
        Match nuevo = new Match();
        nuevo.setFecha(dto.getFecha());
        nuevo.setJornada(dto.getJornada());
        nuevo.setEstado(dto.getEstado());
        nuevo.setUbicacion(dto.getUbicacion());
        nuevo.setTipoDeCancha(dto.getTipoDeCancha());
        nuevo.setDuracion(dto.getDuracion());
        nuevo.setClima(dto.getClima());
        return repositorioEncuentro.save(nuevo);
    }

    @Override
    public List<Match> obtenerTodosLosEncuentros() {
        return repositorioEncuentro.findAll();
    }

    @Override
    public Match actualizarEncuentro(Long id, MatchDTO dto) {
        Match match = repositorioEncuentro.findById(id)
                .orElseThrow(() -> new RuntimeException("Encuentro no encontrado"));

        match.setFecha(dto.getFecha());
        match.setJornada(dto.getJornada());
        match.setEstado(dto.getEstado());
        match.setUbicacion(dto.getUbicacion());
        match.setTipoDeCancha(dto.getTipoDeCancha());
        match.setDuracion(dto.getDuracion());
        match.setClima(dto.getClima());

        return repositorioEncuentro.save(match);
    }

    @Override
    public void eliminarEncuentro(Long id) {
        Match match = repositorioEncuentro.findById(id)
                .orElseThrow(() -> new RuntimeException("Encuentro no encontrado"));
        repositorioEncuentro.deleteById (id);
    }

}
