package com.lugo.teams_fc.application.dto.DTOsTeamsFC;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "DTO para manejar pagos de un encuentro y su QR asociado")
public class MatchPaymentDTO {

    @Schema(description = "ID del encuentro", example = "4")
    private Long matchId;

    @Schema(description = "Ruta de la imagen QR subida por el administrador", example = "/images/qr123.png")
    private String qrPath;

    @Schema(description = "Lista de jugadores con su estado de pago")
    private List<PlayerPaymentDTO> jugadores;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    @Schema(description = "Estado de pago de un jugador en el encuentro")
    public static class PlayerPaymentDTO {

        @Schema(description = "Username del jugador", example = "juan123")
        private String userName;

        @Schema(description = "Nombre completo del jugador", example = "Juan Pérez")
        private String nombreCompleto;

        @Schema(description = "Indica si el jugador pagó de inmediato", example = "true")
        private boolean pagoInmediato;

        @Schema(description = "Indica si el jugador eligió pagar después", example = "false")
        private boolean pagaraDespues;

        @Schema(description = "Indica si el pago fue confirmado por el administrador", example = "true")
        private boolean confirmadoPorAdmin;

        private ParticipationPlayerDTO participacion;
    }
}
