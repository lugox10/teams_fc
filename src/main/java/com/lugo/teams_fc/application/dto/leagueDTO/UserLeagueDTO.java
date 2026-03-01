package com.lugo.teams_fc.application.dto.leagueDTO;

import lombok.AllArgsConstructor;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@AllArgsConstructor
public class UserLeagueDTO {
    private Long playerId;
   // private String email;
    private String username;
    private String fullName;
    private String role;
    private LocalDateTime joinedAt;
}