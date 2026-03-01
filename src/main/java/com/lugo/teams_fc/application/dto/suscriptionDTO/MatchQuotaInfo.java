package com.lugo.teams_fc.application.dto.suscriptionDTO;

import lombok.Value;

@Value
public class MatchQuotaInfo {
    int maxMatchesPerMonth;
    int usedMatches;
    int remainingMatches;
}