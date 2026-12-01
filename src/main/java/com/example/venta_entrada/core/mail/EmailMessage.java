package com.example.venta_entrada.core.mail;

import lombok.Builder;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * Modelo unificado de correo electrónico, agnóstico al proveedor de envío (SMTP o Brevo HTTP API).
 */
@Data
@Builder
public class EmailMessage {
    private String toEmail;
    private String toName;
    private String subject;
    private String htmlContent;
    private String textContent;

    @Builder.Default
    private List<EmailAttachment> attachments = new ArrayList<>();
}
