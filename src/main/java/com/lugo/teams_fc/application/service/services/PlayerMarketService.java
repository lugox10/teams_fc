package com.lugo.teams_fc.application.service.services;

import com.lugo.teams_fc.application.dto.PlayerMarketCardDTO;
import com.lugo.teams_fc.application.dto.PlayerMarketFilterDTO;
import com.lugo.teams_fc.application.dto.PlayerMarketProfileDTO;
import java.util.List;

public interface PlayerMarketService {
    PlayerMarketProfileDTO getProfileByPlayerId(Long playerId);
    PlayerMarketProfileDTO createOrUpdateProfile(PlayerMarketProfileDTO dto);   // <-- quita Long playerId
    List<PlayerMarketCardDTO> searchPlayers(PlayerMarketFilterDTO filter);
}