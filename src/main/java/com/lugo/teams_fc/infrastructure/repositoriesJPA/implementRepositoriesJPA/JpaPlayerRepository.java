package com.lugo.teams_fc.infrastructure.repositoriesJPA.implementRepositoriesJPA;

import com.lugo.teams_fc.domain.model.Player;
import com.lugo.teams_fc.domain.repositories.PlayerRepository;
import com.lugo.teams_fc.infrastructure.repositoriesJPA.DataPlayerRepository;
import org.springframework.data.domain.Page;

import org.springframework.data.domain.Pageable;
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
    public Optional<Player> findByUserNameIgnoreCase (String userName) {
        return springDataRepo.findByUserNameIgnoreCase (userName);
    }

    @Override
    public boolean existsByUserNameIgnoreCase    (String userName) {
        return springDataRepo.existsByUserNameIgnoreCase (userName);
    }

    @Override
    public List<Player> findByUserNameContainingIgnoreCaseOrNameContainingIgnoreCaseOrLastNameContainingIgnoreCase(
            String userName,
            String name,
            String lastName
    ) {
        return springDataRepo.findByUserNameContainingIgnoreCaseOrNameContainingIgnoreCaseOrLastNameContainingIgnoreCase(
                userName, name, lastName
        );
    }

    @Override
    public Optional<Player> findByPersonalData_EmailIgnoreCase(String email) {
        return springDataRepo.findByPersonalData_EmailIgnoreCase(email);
    }

    @Override
    public long count() {
        return springDataRepo.count();
    }

    @Override
    public Optional<Player> findByPersonalDataEmail(String email) {
        // Usa el método que ya existe pero con nombre diferente
        return findByPersonalData_EmailIgnoreCase(email);
    }

    @Override
    public Optional<Player> findByPersonalDataResetToken(String token) {
        // Necesitas crear este método en DataPlayerRepository
        return springDataRepo.findByPersonalDataResetToken(token);
    }


    @Override
    public List<Player> findAllById(Iterable<Long> ids) {
        return springDataRepo.findAllById(ids);
    }

    @Override
    public List<Player> findByLeagueId(Long leagueId) {
        return springDataRepo.findByLeagueId(leagueId);
    }

    @Override
    public List<Player> searchByQueryAndLeagueId(String query, Long leagueId, Pageable pageable) {
        return springDataRepo.searchByQueryAndLeagueId(query, leagueId, pageable);
    }

    @Override
    public List<Player> findPlayersByLeagueId(Long leagueId, Pageable pageable) {
        return springDataRepo.findPlayersByLeagueId(leagueId, pageable);
    }

    @Override
    public List<Player> findAllByLeagueId(Long leagueId) {
        return springDataRepo.findAllByLeagueId(leagueId);
    }

    @Override
    public Optional<Player> findByUserName(String userName) {
        return springDataRepo.findByUserNameIgnoreCase(userName);
    }



    @Override
    public Page<Player> findByLeagueId(Long leagueId, Pageable pageable) {
        return springDataRepo.findPlayersByLeagueIdPaged(leagueId, pageable);
    }


}
