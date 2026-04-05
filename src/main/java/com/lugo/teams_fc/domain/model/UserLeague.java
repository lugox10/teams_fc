package com.lugo.teams_fc.domain.model;

import jakarta.persistence.*;
import lombok.*;
import java.io.Serializable;
import java.time.LocalDateTime;

@Entity
@Table(name = "user_leagues",
        uniqueConstraints = @UniqueConstraint(columnNames = "player_id"))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserLeague {

    @EmbeddedId
    private UserLeagueId id;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("playerId")
    @JoinColumn(name = "player_id")
    private Player player;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("leagueId")
    @JoinColumn(name = "league_id")
    private League league;

    @Column(nullable = false)
    private String role;   // "ADMIN", "MEMBER"

    @Column(name = "joined_at", nullable = false)
    private LocalDateTime joinedAt;
}
