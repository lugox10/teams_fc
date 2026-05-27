package com.lugo.teams_fc.application.service.services;

import com.lugo.teams_fc.domain.model.Match;

public interface EmailService {
    void sendPasswordResetEmail(String toEmail, String resetToken);
    void enviarCredenciales(String destinatario, String usuario, String password);
    void sendTestEmail(String toEmail);
    void sendMatchCreatedEmail(String to, String userName, Match match);
    void sendMatchUpdatedEmail(String to, String userName, Match match, String cambios);
    void sendMatchCancelledEmail(String to, String userName, Match match);
    void sendMatchFinishedEmail(String to, String userName, Match match, String resultado);
    void sendRawSmtpEmail(String to, String subject, String htmlContent);

}