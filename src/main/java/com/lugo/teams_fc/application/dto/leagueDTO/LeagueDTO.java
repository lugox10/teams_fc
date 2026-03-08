package com.lugo.teams_fc.application.dto.leagueDTO;

import com.lugo.teams_fc.domain.model.LeagueVisibility;
import com.lugo.teams_fc.domain.model.SubscriptionPlan;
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
    private SubscriptionPlan plan;  // <- cambiamos a enum
    private boolean isTrial;
    private LocalDateTime trialEndDate;
    private Integer maxPlayers;
    private Integer miembrosCount;
    private LeagueVisibility visibility;

    // Eliminar el método getCurrentPlan() porque ya tenemos el campo plan
}