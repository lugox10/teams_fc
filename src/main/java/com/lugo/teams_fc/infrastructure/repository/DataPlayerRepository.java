package com.lugo.teams_fc.infrastructure.repository;

import com.lugo.teams_fc.domain.model.Player;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DataPlayerRepository extends JpaRepository<Player, Long> {
}
