package com.lugo.teams_fc.application.dto;

import lombok.Builder;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Builder
public class DeudaAdminDTO {
    private String jugadorUsername;
    private String encuentroJornada;
    private LocalDateTime encuentroFecha;  // o LocalDate
    private Long encuentroId;
    private boolean hasPaymentProof;
    private String paymentProofPath;
    private LocalDateTime paymentProofUploadedAt;
}