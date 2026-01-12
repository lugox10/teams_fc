package com.lugo.teams_fc.application.mapper;

import com.lugo.teams_fc.domain.model.PaymentProofEntity;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class PaymentProofMapper {
    public PaymentProofEntity fromParams(Long matchId, Long playerId, String imagePath) {
        return PaymentProofEntity.builder()
                .matchId(matchId)
                .playerId(playerId)
                .imagePath(imagePath)
                .uploadedAt(LocalDateTime.now())
                .active(true)
                .build();
    }
}
