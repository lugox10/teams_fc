// DataTeamRepository.java
package com.lugo.teams_fc.infrastructure.repositoriesJPA;

import com.lugo.teams_fc.domain.model.Team;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface DataTeamRepository extends JpaRepository<Team, Long> {
    List<Team> findByEncuentroId(Long matchId);

    // NUEVO: filtrar por liga
    List<Team> findByLeagueId(Long leagueId);
}
