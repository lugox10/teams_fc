package com.lugo.teams_fc.application.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeudaInfoDTO {
    private Long matchId;
    private String jornada;
    private LocalDateTime fecha;
    private Double monto;
    private boolean tieneComprobante;
}