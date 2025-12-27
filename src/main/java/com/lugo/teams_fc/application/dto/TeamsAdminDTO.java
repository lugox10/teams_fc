package com.lugo.teams_fc.application.dto;


import com.lugo.teams_fc.application.dto.ParticipationPlayerDTO;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;


import java.util.List;


@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TeamsAdminDTO {
    private List<ParticipationPlayerDTO> equipoA;
    private List<ParticipationPlayerDTO> equipoB;
}