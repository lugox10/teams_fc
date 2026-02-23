// JpaPlayerStatsRepository.java
package com.lugo.teams_fc.infrastructure.repositoriesJPA.implementRepositoriesJPA;

import com.lugo.teams_fc.domain.model.ParticipationPlayer;
import com.lugo.teams_fc.domain.model.Player;
import com.lugo.teams_fc.domain.model.PlayerStats;
import com.lugo.teams_fc.domain.model.PlayerStatsId;
import com.lugo.teams_fc.domain.repositories.PlayerStatsRepository;
import com.lugo.teams_fc.infrastructure.repositoriesJPA.DataPlayerStatsRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class JpaPlayerStatsRepository implements PlayerStatsRepository {

    private final DataPlayerStatsRepository springDataRepo;

    public JpaPlayerStatsRepository(DataPlayerStatsRepository springDataRepo) {
        this.springDataRepo = springDataRepo;
    }

    @Override
    public PlayerStats save (PlayerStats stats) {
        return springDataRepo.save(stats);
    }

    @Override
    public Optional<Player> findByUserName (String userName) {
        return springDataRepo.findByJugador_UserName (userName);
    }

    @Override
    public Optional<PlayerStats> findByJugador (Player jugador) {
        return springDataRepo.findByJugador(jugador);
    }

    @Override
    public Optional<PlayerStats> findByJugadorId (Long playerId) {
        return springDataRepo.findByJugadorId(playerId);
    }

    @Override
    public List<PlayerStats> listarTodos () {
        return springDataRepo.findAll();
    }


    @Override
    public List<PlayerStats> findAll() {
        return springDataRepo.findAll();
    }



    @Override
    public Optional<PlayerStats> findByJugadorIdAndLeagueId(Long jugadorId, Long leagueId) {
        return springDataRepo.findById(new PlayerStatsId(jugadorId, leagueId));
    }

    @Override
    public List<PlayerStats> findByLeagueId(Long leagueId) {
        return springDataRepo.findByLeagueId(leagueId);
    }


}
