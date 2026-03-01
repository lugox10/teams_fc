package com.lugo.teams_fc.domain.model;

import lombok.Value;

@Value
public class PlanLimits {
    int maxPlayers;
    int maxMatchesPerWeek;
    int maxMatchesPerMonth;
    boolean privateLeaguesAllowed;
    // otros límites
}