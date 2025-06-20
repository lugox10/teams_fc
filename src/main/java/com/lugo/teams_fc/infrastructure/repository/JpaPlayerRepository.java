package com.lugo.teams_fc.infrastructure.repository;

import com.lugo.teams_fc.domain.model.Player;
import com.lugo.teams_fc.domain.repository.PlayerRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class JpaPlayerRepository implements PlayerRepository {

    private final DataPlayerRepository springDataRepo;

    public JpaPlayerRepository(DataPlayerRepository springDataRepo) {
        this.springDataRepo = springDataRepo;
    }

    @Override
    public Player save(Player player) {
        return springDataRepo.save(player);
    }

    @Override
    public Optional<Player> findById(Long id) {
        return springDataRepo.findById(id);
    }

    @Override
    public List<Player> findAll() {
        return springDataRepo.findAll();
    }

    @Override
    public void deleteById(Long id) {
        springDataRepo.deleteById(id);
    }

    @Override
    public Optional<Player> findByUserName (String userName) {
        return Optional.empty ();
    }
}
