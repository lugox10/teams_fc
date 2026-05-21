package com.lugo.teams_fc.application.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ConvocatoriaRequestDTO {
    @NotNull
    private Long jugadorId;

    private Long encuentroId; // opcional, si no se especifica se usa el encuentro actual de la liga

    private String equipoAsignado; // "A" o "B" (opcional)

    private String mensajePersonalizado;
}