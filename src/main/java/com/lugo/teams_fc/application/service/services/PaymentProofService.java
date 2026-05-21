package com.lugo.teams_fc.application.service.services;

import org.springframework.web.multipart.MultipartFile;

public interface PaymentProofService {

    void uploadImmediatePayment(
            String username,
            Long matchId,
            MultipartFile file
    );
}
