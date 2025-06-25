package com.lugo.teams_fc.application.service.serviceImpl;

import com.lugo.teams_fc.application.dto.MatchDTO;
import com.lugo.teams_fc.application.service.MatchService;
import com.lugo.teams_fc.domain.model.EstadoEncuentro;
import com.lugo.teams_fc.domain.model.Match;
import com.lugo.teams_fc.domain.repositories.MatchRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.springframework.http.HttpStatus.NOT_FOUND;

@Service
public class MatchServiceImpl implements MatchService {

    private final MatchRepository matchRepository;

    public MatchServiceImpl(MatchRepository matchRepository) {
        this.matchRepository = matchRepository;
    }

    @Override
    public Optional<Match> obtenerEncuentroDeHoy() {
        LocalDate hoy = LocalDate.now();
        return matchRepository.findByFecha(hoy);
    }

    @Override
    @Transactional
    public Match cerrarEncuentroDeHoy() {
        Match match = obtenerEncuentroDeHoy()
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "No hay encuentro programado para hoy"));

        if (match.getEstado() == EstadoEncuentro.FINALIZADO) {
            throw new IllegalStateException("El encuentro ya está cerrado");
        }

        match.setEstado(EstadoEncuentro.FINALIZADO);
        return matchRepository.save(match);
    }

    @Override
    @Transactional
    public Match crearEncuentro(MatchDTO dto) {
        Match nuevo = new Match();
        nuevo.setFecha(dto.getFecha());
        nuevo.setJornada(dto.getJornada());
        nuevo.setEstado(EstadoEncuentro.PENDIENTE);
        nuevo.setUbicacion(dto.getUbicacion());
        nuevo.setTipoDeCancha(dto.getTipoDeCancha());
        nuevo.setDuracion(dto.getDuracion());
        nuevo.setClima(dto.getClima());
        return matchRepository.save(nuevo);
    }

    @Override
    public List<Match> obtenerTodosLosEncuentros() {
        return matchRepository.findAll();
    }

    @Override
    @Transactional
    public Match actualizarEncuentro(Long id, MatchDTO dto) {
        Match existente = matchRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Encuentro no encontrado"));

        existente.setFecha(dto.getFecha());
        existente.setJornada(dto.getJornada());
        existente.setEstado(dto.getEstado());
        existente.setUbicacion(dto.getUbicacion());
        existente.setTipoDeCancha(dto.getTipoDeCancha());
        existente.setDuracion(dto.getDuracion());
        existente.setClima(dto.getClima());

        return matchRepository.save(existente);
    }

    @Override
    @Transactional
    public void eliminarEncuentro(Long id) {
        if (!matchRepository.equals (id)) {
            throw new ResponseStatusException(NOT_FOUND, "No se encontró el encuentro con ID: " + id);
        }
        matchRepository.deleteById(id);
    }
}
