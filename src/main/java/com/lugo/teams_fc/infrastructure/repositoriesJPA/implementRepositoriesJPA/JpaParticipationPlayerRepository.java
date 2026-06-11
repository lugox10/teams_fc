// JpaParticipationRepository.java
package com.lugo.teams_fc.infrastructure.repositoriesJPA.implementRepositoriesJPA;

import com.lugo.teams_fc.domain.model.ParticipationPlayer;
import com.lugo.teams_fc.domain.repositories.ParticipationPlayerRepository;
import com.lugo.teams_fc.infrastructure.repositoriesJPA.DataParticipationPlayerRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class JpaParticipationPlayerRepository implements ParticipationPlayerRepository {

    private final DataParticipationPlayerRepository springDataRepo;

    public JpaParticipationPlayerRepository(DataParticipationPlayerRepository springDataRepo) {
        this.springDataRepo = springDataRepo;
    }

    @Override
    public Optional<ParticipationPlayer> findByJugadorIdAndEncuentroId(Long jugadorId, Long encuentroId) {
        return Optional.ofNullable(springDataRepo.findByJugadorIdAndEncuentroId(jugadorId, encuentroId));
    }

    @Override
    public Optional<ParticipationPlayer> findByJugadorIdAndEncuentroIdFetchEquipoEncuentro(Long jugadorId, Long encuentroId) {
        return springDataRepo.findByJugadorIdAndEncuentroIdFetchEquipoEncuentro(jugadorId, encuentroId);
    }

    @Override
    public Optional<ParticipationPlayer> findByJugadorIdAndEncuentroIdAndCanceladaFalseFetch(Long jugadorId, Long encuentroId) {
        return springDataRepo.findByJugadorIdAndEncuentroIdAndCanceladaFalseFetch(jugadorId, encuentroId);
    }


    @Override
    public ParticipationPlayer save(ParticipationPlayer participation) {
        return springDataRepo.save(participation);
    }

    @Override
    public Optional<ParticipationPlayer> findById(Long id) {
        return springDataRepo.findById(id);
    }

    @Override
    public List<ParticipationPlayer> findByJugadorId(Long jugadorId) {
        return springDataRepo.findByJugadorId(jugadorId);
    }

    @Override
    public List<ParticipationPlayer> findByEncuentroId(Long encuentroId) {
        return springDataRepo.findByEncuentroId(encuentroId);
    }

    @Override
    public long countByEncuentroIdAndEquipoIdAndAsistenciaConfirmadaTrue(Long encuentroId, Long equipoId) {
        return springDataRepo.countByEncuentroIdAndEquipoIdAndAsistenciaConfirmadaTrue(encuentroId, equipoId);
    }


    public Optional<ParticipationPlayer> findByEncuentroIdAndJugador_UserName (Long encuentroId, String username) {
        return springDataRepo.findByEncuentroIdAndJugador_UserNameIgnoreCase (encuentroId, username);
    }

    @Override
    public List<ParticipationPlayer> findTop5ByJugador_IdOrderByEncuentro_FechaDesc(Long jugadorId) {
        return springDataRepo.findTop5ByJugador_IdOrderByEncuentro_FechaDesc(jugadorId);
    }

    @Override
    public long countTotalEncuentrosConParticipaciones() {
        return springDataRepo.countTotalEncuentrosConParticipaciones();
    }




    @Override
    public List<ParticipationPlayer> findAll() {
        return springDataRepo.findAll();
    }

    @Override
    public void delete(ParticipationPlayer participacion) {
        springDataRepo.delete(participacion);
    }

    @Override
    public Optional<ParticipationPlayer> findByJugadorIdAndEncuentroIdAndCanceladaFalse(Long jugadorId, Long encuentroId) {
        return springDataRepo.findByJugadorIdAndEncuentroIdAndCanceladaFalse(jugadorId, encuentroId);
    }

    @Override
    public List<ParticipationPlayer> findByJugadorIdAndCanceladaFalse(Long id) {
        return springDataRepo.findByJugadorIdAndCanceladaFalse(id);
    }

    @Override
    public List<ParticipationPlayer> findByEncuentroIdAndCanceladaFalse(Long encuentroId) {
        return springDataRepo.findByEncuentroIdAndCanceladaFalse(encuentroId);
    }

    @Override
    public Optional<ParticipationPlayer> findByEncuentroIdAndJugador_UserNameIgnoreCase(Long encuentroId, String userName) {
        return springDataRepo.findByEncuentroIdAndJugador_UserNameIgnoreCase(encuentroId, userName);
    }

    @Override
    public Optional<ParticipationPlayer> findTopByJugadorIdOrderByEncuentro_FechaDesc(Long id) {
        return springDataRepo.findTopByJugadorIdOrderByEncuentro_FechaDesc(id);
    }

    @Override
    public List<ParticipationPlayer> findByEncuentroIdAndCanceladaFalseAndAsistenciaConfirmadaTrue(Long matchId) {
        return springDataRepo.findByEncuentroIdAndCanceladaFalseAndAsistenciaConfirmadaTrue(matchId);
    }

    @Override
    public List<ParticipationPlayer> findDeudasPendientesByUsername(String username) {
        return springDataRepo.findDeudasPendientesByUsername(username);
    }



    @Override
    public List<ParticipationPlayer> findByLeagueId(Long leagueId) {
        return springDataRepo.findByLeagueId(leagueId);
    }

    @Override
    public long countDistinctEncuentrosByLeagueId(Long leagueId) {
        return springDataRepo.countDistinctEncuentrosByLeagueId(leagueId);
    }

    @Override
    public List<ParticipationPlayer> findByJugadorIdAndLeagueIdAndCanceladaFalse(Long jugadorId, Long leagueId) {
        return springDataRepo.findByJugadorIdAndLeagueIdAndCanceladaFalse(jugadorId, leagueId);
    }

    @Override
    public List<ParticipationPlayer> findTop5ByJugadorIdAndLeagueIdOrderByEncuentroFechaDesc(Long jugadorId, Long leagueId) {

        return springDataRepo.findTop5ByJugadorIdAndLeagueIdOrderByEncuentroFechaDesc(jugadorId, leagueId);
    }

    @Override
    public Object countByEncuentroIdAndAsistenciaConfirmadaTrue(Long id) {
        return springDataRepo.countByEncuentroIdAndAsistenciaConfirmadaTrue(id);
    }

    @Override
    public List<ParticipationPlayer> findDeudasPendientesByLeague(Long leagueId) {
        return springDataRepo.findDeudasPendientesByLeague(leagueId);
    }

    @Override
    public int countDeudasPendientesByJugador(Long jugadorId) {
        return springDataRepo.countDeudasPendientesByJugador(jugadorId);
    }

    @Override
    public List<ParticipationPlayer> findAllByJugadorIdAndEncuentroId(Long jugadorId, Long encuentroId) {
        return springDataRepo.findAllByJugadorIdAndEncuentroId(jugadorId, encuentroId);
    }

    @Override
    public int countPartidosConGol(Long jugadorId, Long leagueId) {
        return springDataRepo.countPartidosConGol(jugadorId, leagueId);
    }

    @Override
    public int countPartidosConAsistencia(Long jugadorId, Long leagueId) {
        return springDataRepo.countPartidosConAsistencia(jugadorId, leagueId);
    }

    @Override
    public int countPartidosConImpacto(Long jugadorId, Long leagueId) {
        return springDataRepo.countPartidosConImpacto(jugadorId, leagueId);
    }

}
