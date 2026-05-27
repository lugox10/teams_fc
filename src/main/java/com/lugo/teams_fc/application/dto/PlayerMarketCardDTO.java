package com.lugo.teams_fc.application.dto;

import lombok.Builder;
import lombok.Data;
import com.lugo.teams_fc.domain.model.PlayingPosition;
import java.time.LocalDate;

@Data
@Builder
public class PlayerMarketCardDTO {
    private Long playerId;
    private String username;
    private String fullName;
    private String photo;
    private String city;
    private String department;
    private String country;
    private PlayingPosition mainPosition;
    private Integer totalGoals;
    private Integer totalAssists;
    private Integer totalParticipations;
    private Integer age;
    private Double marketScore;
    private boolean available; // = profile.active && profile.visible

    // NUEVOS CAMPOS (desde PlayerMarketProfile)
    private String description;
    private boolean weekendsAvailable;
    private boolean weekdaysAvailable;
    private boolean acceptsFriendlyMatches;
    private boolean acceptsTournamentMatches;
    private LocalDate availableFrom;
    private LocalDate availableUntil;
    private String email;
    private Integer fee;
}