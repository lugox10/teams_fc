package com.lugo.teams_fc.application.mapper;

import com.lugo.teams_fc.application.dto.ParticipationConfirmationDTO;
import com.lugo.teams_fc.domain.model.PlayingPosition;

public class ParticipationConfirmationMapper {

    public static PlayingPosition toPosition(ParticipationConfirmationDTO dto) {
        return PlayingPosition.fromStringFlexible(dto.getPosicion());
    }

}
