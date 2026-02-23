package com.lugo.teams_fc.application.dto.DTOsTeamsFC;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Contadores agregados para la vista de pagos (estadísticas rápidas).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentStatsDTO {
    private long totalRegistrados;
    private long confirmadosPorAsistencia;
    private long confirmadosPorPago;
    private long pagosMarcados;
    private long pagoInmediato;
    private long pagaraDespues;
    private long pendientesConfirmacion;
    private long sinMarcar;
}
