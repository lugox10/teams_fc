package com.lugo.teams_fc.application.service.serviceImpl;

import com.twilio.Twilio;
import com.twilio.rest.api.v2010.account.Message;
import com.twilio.type.PhoneNumber;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class WhatsAppService {

    @Value("${twilio.account.sid}")
    private String accountSid;

    @Value("${twilio.auth.token}")
    private String authToken;

    @Value("${twilio.whatsapp.number}")
    private String fromWhatsAppNumber;

    @PostConstruct
    public void init() {
        Twilio.init(accountSid, authToken);
        log.info("✅ Twilio inicializado correctamente");
    }

    public void enviarMensajeWhatsApp(String telefonoDestino, String mensaje) {
        try {
            if (telefonoDestino == null || telefonoDestino.isBlank()) {
                log.warn("⚠️ No se puede enviar WhatsApp: número de teléfono vacío");
                return;
            }

            // Formatear número para WhatsApp
            String numeroFormateado = telefonoDestino.trim();
            if (!numeroFormateado.startsWith("+")) {
                if (numeroFormateado.startsWith("57")) {
                    numeroFormateado = "+" + numeroFormateado;
                } else {
                    numeroFormateado = "+57" + numeroFormateado;
                }
            }

            Message.creator(
                    new PhoneNumber("whatsapp:" + numeroFormateado),
                    new PhoneNumber(fromWhatsAppNumber),
                    mensaje
            ).create();

            log.info("✅ WhatsApp enviado a {}", telefonoDestino);
        } catch (Exception e) {
            log.error("❌ Error enviando WhatsApp a {}: {}", telefonoDestino, e.getMessage());
            // No lanzamos excepción para no romper el flujo principal
        }
    }
}