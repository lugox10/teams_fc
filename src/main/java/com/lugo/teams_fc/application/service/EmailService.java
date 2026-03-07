package com.lugo.teams_fc.application.service;

public interface EmailService {
    void sendPasswordResetEmail(String toEmail, String resetToken);
    void enviarCredenciales(String destinatario, String usuario, String password);
    void sendTestEmail(String toEmail);
}