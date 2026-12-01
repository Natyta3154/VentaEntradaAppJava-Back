package com.example.venta_entrada.core.mail;

/**
 * Puerto común para los distintos proveedores de envío de correo (SMTP, Brevo HTTP API, etc.).
 */
public interface EmailSender {
    String getProviderName();
    void send(EmailMessage message);
}
