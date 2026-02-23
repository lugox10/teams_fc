package com.lugo.teams_fc.application.dto.DTOsTeamsFC;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Solicitud de pago inmediato con comprobante por parte del jugador")
public class ImmediatePaymentRequestDTO {

    @NotNull
    @Schema(description = "ID del encuentro al que corresponde el pago", example = "4")
    private Long matchId;
}
