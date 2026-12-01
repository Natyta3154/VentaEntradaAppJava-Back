package com.example.venta_entrada.core.mail;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Implementación de envío de correos vía Brevo Transactional Email API (HTTPS puerto 443).
 * Funciona en entornos cloud donde los puertos SMTP (25/465/587) están bloqueados, como Render Free.
 */
@Component("brevoEmailSender")
@Slf4j
public class BrevoEmailSender implements EmailSender {

    private static final String BREVO_API_URL = "https://api.brevo.com/v3/smtp/email";

    @Value("${mail.brevo.api-key:}")
    private String apiKey;

    @Value("${mail.brevo.sender-email:${spring.mail.username:}}")
    private String senderEmail;

    @Value("${mail.sender-name:NochePass}")
    private String senderName;

    private final RestTemplate restTemplate;

    public BrevoEmailSender() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(10_000);
        factory.setReadTimeout(15_000);
        this.restTemplate = new RestTemplate(factory);
    }

    @Override
    public String getProviderName() {
        return "BREVO_API";
    }

    public boolean isConfigured() {
        return apiKey != null && !apiKey.isBlank();
    }

    public String getSenderEmail() {
        return senderEmail;
    }

    @Override
    public void send(EmailMessage emailMessage) {
        if (!isConfigured()) {
            throw new IllegalStateException("BREVO_API_KEY no está configurada.");
        }
        if (senderEmail == null || senderEmail.isBlank()) {
            throw new IllegalStateException("BREVO_SENDER_EMAIL (o MAIL_USERNAME) no está configurado.");
        }

        Map<String, Object> payload = buildPayload(emailMessage);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setAccept(List.of(MediaType.APPLICATION_JSON));
        headers.set("api-key", apiKey.trim());

        HttpEntity<Map<String, Object>> requestEntity = new HttpEntity<>(payload, headers);

        try {
            ResponseEntity<String> response = restTemplate.exchange(
                    BREVO_API_URL,
                    HttpMethod.POST,
                    requestEntity,
                    String.class
            );

            if (response.getStatusCode().is2xxSuccessful()) {
                log.info("[BREVO API] Email enviado exitosamente a: {}", emailMessage.getToEmail());
            } else {
                throw new RuntimeException("Brevo API respondió con status inesperado: " + response.getStatusCode());
            }
        } catch (HttpStatusCodeException e) {
            log.error("[BREVO API] Error HTTP {} al enviar email a {}: {}",
                    e.getStatusCode(), emailMessage.getToEmail(), e.getResponseBodyAsString());
            throw new RuntimeException("Error en Brevo API (" + e.getStatusCode() + "): " + e.getResponseBodyAsString(), e);
        } catch (Exception e) {
            throw new RuntimeException("Error al enviar correo por Brevo API a " + emailMessage.getToEmail() + ": " + e.getMessage(), e);
        }
    }

    /**
     * Construye el JSON esperado por POST /v3/smtp/email de Brevo (soporta HTML, texto y adjuntos Base64).
     */
    public Map<String, Object> buildPayload(EmailMessage emailMessage) {
        Map<String, Object> sender = new HashMap<>();
        sender.put("name", (senderName != null && !senderName.isBlank()) ? senderName.trim() : "NochePass");
        sender.put("email", senderEmail.trim());

        Map<String, Object> recipient = new HashMap<>();
        recipient.put("email", emailMessage.getToEmail().trim());
        if (emailMessage.getToName() != null && !emailMessage.getToName().isBlank()) {
            recipient.put("name", emailMessage.getToName().trim());
        }

        Map<String, Object> payload = new HashMap<>();
        payload.put("sender", sender);
        payload.put("to", List.of(recipient));
        payload.put("subject", emailMessage.getSubject());

        if (emailMessage.getHtmlContent() != null && !emailMessage.getHtmlContent().isBlank()) {
            payload.put("htmlContent", emailMessage.getHtmlContent());
        }
        if (emailMessage.getTextContent() != null && !emailMessage.getTextContent().isBlank()) {
            payload.put("textContent", emailMessage.getTextContent());
        }

        if (emailMessage.getAttachments() != null && !emailMessage.getAttachments().isEmpty()) {
            List<Map<String, String>> attachments = new ArrayList<>();
            for (EmailAttachment att : emailMessage.getAttachments()) {
                Map<String, String> item = new HashMap<>();
                item.put("name", att.filename());
                item.put("content", Base64.getEncoder().encodeToString(att.content()));
                attachments.add(item);
            }
            payload.put("attachment", attachments);
        }

        return payload;
    }
}
