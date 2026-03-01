package com.lugo.teams_fc.application.dto.leagueDTO;

import com.lugo.teams_fc.domain.model.LeagueVisibility;
import lombok.Data;
import java.time.LocalDateTime;

@Data
public class LeagueDTO {
    private Long id;
    private String name;
    private LocalDateTime createdAt;
    private Long createdById;
    private String createdByUsername;
    private String logoPath;
    private String plan;
    private boolean isTrial;
    private LocalDateTime trialEndDate;
    private Integer maxPlayers;
    private Integer miembrosCount;
    private LeagueVisibility visibility;
}