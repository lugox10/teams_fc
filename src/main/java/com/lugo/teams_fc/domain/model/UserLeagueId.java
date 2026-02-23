package com.lugo.teams_fc.domain.model;


import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Embeddable
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserLeagueId implements Serializable {

    @Column(name = "player_id")
    private Long playerId;

    @Column(name = "league_id")
    private Long leagueId;
}