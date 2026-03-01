// DTO (ya propuesto)
package com.lugo.teams_fc.application.dto.suscriptionDTO;

import com.lugo.teams_fc.application.dto.DTOsTeamsFC.MatchResumenDTO;

import lombok.Value;
import java.util.List;

@Value
public class LeagueMatchesInfoDTO {
    MatchQuotaInfo quota;
    List<MatchResumenDTO> matches;
}