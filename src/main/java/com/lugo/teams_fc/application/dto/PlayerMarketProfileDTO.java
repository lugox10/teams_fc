package com.lugo.teams_fc.application.dto;

import lombok.Data;
import com.lugo.teams_fc.domain.model.MarketAvailabilityType;
import java.time.LocalDate;

@Data
public class PlayerMarketProfileDTO {
    private Long playerId;
    private String description;
    private String city;
    private String department;
    private String country;
    private Double latitude;
    private Double longitude;
    private Integer maxDistanceKm;
    private LocalDate availableFrom;
    private LocalDate availableUntil;
    private boolean active = false;
    private boolean visible = true;
    private boolean weekendsAvailable = false;
    private boolean weekdaysAvailable = false;
    private boolean acceptsFriendlyMatches = false;
    private boolean acceptsTournamentMatches = false;
    private boolean acceptsInvitations = true;
    private MarketAvailabilityType availabilityType;
    private Integer fee;
    private String email;
}