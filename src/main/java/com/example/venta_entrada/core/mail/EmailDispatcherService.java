package com.example.venta_entrada.core.mail;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Despachador central de correos electrónicos.
 *
 * Permite convivir en paralelo con SMTP (local/servidores tradicionales) y Brevo HTTP API (Render Free / Cloud):
 * - MAIL_PROVIDER=auto  (por defecto): usa Brevo si BREVO_API_KEY está configurada; si no, usa SMTP.
 * - MAIL_PROVIDER=brevo : fuerza el envío por Brevo HTTP API (puerto 443).
 * - MAIL_PROVIDER=smtp  : fuerza el envío tradicional por SMTP (JavaMailSender).
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class EmailDispatcherService {

    private final SmtpEmailSender smtpEmailSender;
    private final BrevoEmailSender brevoEmailSender;

    @Value("${mail.provider:auto}")
    private String mailProvider;

    @Value("${spring.mail.username:}")
    private String smtpUsername;

    @PostConstruct
    public void logConfiguration() {
        EmailSender active = resolveSender();
        String senderAddr = "BREVO_API".equals(active.getProviderName())
                ? brevoEmailSender.getSenderEmail()
                : smtpUsername;
        log.info("Servicio de Email configurado -> Proveedor activo: {} | Modo: {} | Remitente: {}",
                active.getProviderName(),
                mailProvider,
                (senderAddr != null && !senderAddr.isBlank()) ? senderAddr : "(sin configurar)");
    }

    public EmailSender resolveSender() {
        String mode = (mailProvider != null) ? mailProvider.trim().toLowerCase() : "auto";
        return switch (mode) {
            case "brevo" -> brevoEmailSender;
            case "smtp" -> smtpEmailSender;
            default -> brevoEmailSender.isConfigured() ? brevoEmailSender : smtpEmailSender;
        };
    }

    public void send(EmailMessage message) {
        EmailSender sender = resolveSender();
        sender.send(message);
    }
}
